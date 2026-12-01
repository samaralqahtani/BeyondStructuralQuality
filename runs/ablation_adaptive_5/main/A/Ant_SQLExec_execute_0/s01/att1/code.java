public void execute() throws BuildException {
    Vector savedTransactions = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    sqlCommand = sqlCommand.trim();

    try {
        validateConfiguration();
        addResourceTransactions();
        addCommandTransaction();

        if (getConnection() == null) {
            return;
        }

        try {
            executeTransactions();
        } catch (IOException e) {
            handleExecutionError(e);
        } catch (SQLException e) {
            handleExecutionError(e);
        } finally {
            closeJdbcResources();
        }

        log(goodSql + " of " + totalSql
                + " SQL statements executed successfully");
    } finally {
        transactions = savedTransactions;
        sqlCommand = savedSqlCommand;
    }
}

private void validateConfiguration() {
    boolean hasSource = srcFile != null;
    boolean hasSql = sqlCommand.length() > 0;
    boolean hasResources = resources != null;
    boolean hasTransactions = transactions.size() > 0;

    if (!hasSource && !hasSql && !hasResources && !hasTransactions) {
        throw new BuildException(
                "Source file or resource collection, transactions "
                        + "or sql statement must be set!",
                getLocation());
    }

    if (hasSource && !srcFile.isFile()) {
        throw new BuildException(
                "Source file " + srcFile + " is not a file!",
                getLocation());
    }
}

private void addResourceTransactions() {
    if (resources == null) {
        return;
    }

    Iterator iterator = resources.iterator();
    while (iterator.hasNext()) {
        Resource resource = (Resource) iterator.next();
        Transaction transaction = createTransaction();
        transaction.setSrcResource(resource);
    }
}

private void addCommandTransaction() {
    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
}

private void executeTransactions() throws IOException, SQLException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();

    try {
        out = createOutputStream(out);

        for (Enumeration elements = transactions.elements();
             elements.hasMoreElements();) {
            Transaction transaction = (Transaction) elements.nextElement();
            transaction.runTransaction(out);
            commitIfRequired();
        }
    } finally {
        FileUtils.close(out);
    }
}

private PrintStream createOutputStream(PrintStream defaultOutput)
        throws IOException {
    if (output == null) {
        return defaultOutput;
    }

    log("Opening PrintStream to output Resource " + output,
            Project.MSG_VERBOSE);

    OutputStream outputStream = getResourceOutputStream();
    return new PrintStream(new BufferedOutputStream(outputStream));
}

private OutputStream getResourceOutputStream() throws IOException {
    FileProvider fileProvider =
            (FileProvider) output.as(FileProvider.class);

    if (fileProvider != null) {
        return new FileOutputStream(fileProvider.getFile(), append);
    }

    if (append) {
        Appendable appendable = (Appendable) output.as(Appendable.class);
        if (appendable != null) {
            return appendable.getAppendOutputStream();
        }
    }

    OutputStream outputStream = output.getOutputStream();
    if (append) {
        log("Ignoring append=true for non-appendable resource " + output,
                Project.MSG_WARN);
    }
    return outputStream;
}

private void commitIfRequired() throws SQLException {
    if (isAutocommit()) {
        return;
    }

    log("Committing transaction", Project.MSG_VERBOSE);
    getConnection().commit();
}

private void handleExecutionError(Exception exception) {
    closeQuietly();
    setErrorProperty();

    if ("abort".equals(onError)) {
        throw new BuildException(exception, getLocation());
    }
}

private void closeJdbcResources() {
    try {
        if (getStatement() != null) {
            getStatement().close();
        }
    } catch (SQLException ignored) {
        // Ignore errors while closing the statement.
    }

    try {
        if (getConnection() != null) {
            getConnection().close();
        }
    } catch (SQLException ignored) {
        // Ignore errors while closing the connection.
    }
}