public void execute() throws BuildException {
    Vector savedTransactions = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    sqlCommand = sqlCommand.trim();

    try {
        validateConfiguration();
        createResourceTransactions();
        createOuterTransaction();

        if (getConnection() == null) {
            return;
        }

        executeTransactions();
        log(goodSql + " of " + totalSql
                + " SQL statements executed successfully");
    } finally {
        transactions = savedTransactions;
        sqlCommand = savedSqlCommand;
    }
}

private void validateConfiguration() {
    boolean hasSource = srcFile != null
            || sqlCommand.length() > 0
            || resources != null
            || transactions.size() > 0;

    if (!hasSource) {
        throw new BuildException(
                "Source file or resource collection, transactions or "
                + "sql statement must be set!",
                getLocation());
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException(
                "Source file " + srcFile + " is not a file!",
                getLocation());
    }
}

private void createResourceTransactions() {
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

private void createOuterTransaction() {
    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
}

private void executeTransactions() {
    try {
        PrintStream out = createOutputStream();
        try {
            runTransactions(out);
        } finally {
            FileUtils.close(out);
        }
    } catch (IOException e) {
        handleExecutionError(e);
    } catch (SQLException e) {
        handleExecutionError(e);
    } finally {
        closeDatabaseResources();
    }
}

private PrintStream createOutputStream() throws IOException {
    if (output == null) {
        return KeepAliveOutputStream.wrapSystemOut();
    }

    log("Opening PrintStream to output Resource " + output,
            Project.MSG_VERBOSE);

    OutputStream stream = createResourceOutputStream();
    return new PrintStream(new BufferedOutputStream(stream));
}

private OutputStream createResourceOutputStream() throws IOException {
    FileProvider fileProvider =
            (FileProvider) output.as(FileProvider.class);

    if (fileProvider != null) {
        return new FileOutputStream(fileProvider.getFile(), append);
    }

    if (append) {
        Appendable appendable =
                (Appendable) output.as(Appendable.class);
        if (appendable != null) {
            return appendable.getAppendOutputStream();
        }
    }

    OutputStream stream = output.getOutputStream();
    if (append) {
        log("Ignoring append=true for non-appendable resource " + output,
                Project.MSG_WARN);
    }
    return stream;
}

private void runTransactions(PrintStream out) throws SQLException {
    for (Enumeration elements = transactions.elements();
            elements.hasMoreElements();) {
        Transaction transaction =
                (Transaction) elements.nextElement();
        transaction.runTransaction(out);
        commitTransaction();
    }
}

private void commitTransaction() throws SQLException {
    if (!isAutocommit()) {
        log("Committing transaction", Project.MSG_VERBOSE);
        getConnection().commit();
    }
}

private void handleExecutionError(Exception exception) {
    closeQuietly();
    setErrorProperty();

    if (onError.equals("abort")) {
        throw new BuildException(exception, getLocation());
    }
}

private void closeDatabaseResources() {
    try {
        if (getStatement() != null) {
            getStatement().close();
        }
    } catch (SQLException exception) {
        // Ignore errors while closing the statement.
    }

    try {
        if (getConnection() != null) {
            getConnection().close();
        }
    } catch (SQLException exception) {
        // Ignore errors while closing the connection.
    }
}