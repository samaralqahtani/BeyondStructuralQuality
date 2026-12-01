public void execute() throws BuildException {
    Vector savedTransactions = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    try {
        sqlCommand = sqlCommand.trim();
        validateConfiguration();
        addResourceTransactions();
        addCommandTransaction();

        if (getConnection() == null) {
            return;
        }

        try {
            executeTransactions();
        } catch (IOException e) {
            handleExecutionFailure(e);
        } catch (SQLException e) {
            handleExecutionFailure(e);
        } finally {
            closeDatabaseResources();
        }

        log(goodSql + " of " + totalSql
                + " SQL statements executed successfully");
    } finally {
        transactions = savedTransactions;
        sqlCommand = savedSqlCommand;
    }
}

private void validateConfiguration() {
    boolean noSource = srcFile == null
            && sqlCommand.length() == 0
            && resources == null;

    if (noSource && transactions.size() == 0) {
        throw new BuildException(
                "Source file or resource collection, transactions "
                + "or sql statement must be set!",
                getLocation());
    }

    if (srcFile != null && !srcFile.isFile()) {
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
        if (output != null) {
            out = createOutputPrintStream();
        }

        for (Enumeration elements = transactions.elements();
             elements.hasMoreElements();) {
            Transaction transaction = (Transaction) elements.nextElement();
            transaction.runTransaction(out);
            commitTransaction();
        }
    } finally {
        FileUtils.close(out);
    }
}

private PrintStream createOutputPrintStream() throws IOException {
    log("Opening PrintStream to output Resource " + output,
            Project.MSG_VERBOSE);

    OutputStream stream = getOutputStream();
    return new PrintStream(new BufferedOutputStream(stream));
}

private OutputStream getOutputStream() throws IOException {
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

        log("Ignoring append=true for non-appendable resource " + output,
                Project.MSG_WARN);
    }

    return output.getOutputStream();
}

private void commitTransaction() throws SQLException {
    if (!isAutocommit()) {
        log("Committing transaction", Project.MSG_VERBOSE);
        getConnection().commit();
    }
}

private void handleExecutionFailure(Exception exception) {
    closeQuietly();
    setErrorProperty();

    if ("abort".equals(onError)) {
        throw new BuildException(exception, getLocation());
    }
}

private void closeDatabaseResources() {
    closeStatement();
    closeConnection();
}

private void closeStatement() {
    if (statement == null) {
        return;
    }

    try {
        statement.close();
    } catch (SQLException ignored) {
        // Ignore errors while closing.
    }
}

private void closeConnection() {
    if (conn == null) {
        return;
    }

    try {
        conn.close();
    } catch (SQLException ignored) {
        // Ignore errors while closing.
    }
}