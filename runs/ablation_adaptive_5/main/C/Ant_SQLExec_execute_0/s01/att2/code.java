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

        executeTransactions();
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

private void executeTransactions() {
    try {
        PrintStream out = createPrintStream();
        try {
            runTransactions(out);
        } finally {
            FileUtils.close(out);
        }
    } catch (IOException exception) {
        handleExecutionError(exception);
    } catch (SQLException exception) {
        handleExecutionError(exception);
    } finally {
        closeDatabaseResources();
    }
}

private PrintStream createPrintStream() throws IOException {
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

    OutputStream stream = getAppendOutputStream();
    if (stream != null) {
        return stream;
    }

    stream = output.getOutputStream();
    if (append) {
        log("Ignoring append=true for non-appendable resource " + output,
                Project.MSG_WARN);
    }
    return stream;
}

private OutputStream getAppendOutputStream() throws IOException {
    if (!append) {
        return null;
    }

    Appendable appendable = (Appendable) output.as(Appendable.class);
    if (appendable == null) {
        return null;
    }

    return appendable.getAppendOutputStream();
}

private void runTransactions(PrintStream out)
        throws SQLException, IOException {
    Enumeration elements = transactions.elements();

    while (elements.hasMoreElements()) {
        Transaction transaction = (Transaction) elements.nextElement();
        transaction.runTransaction(out);
        commitTransaction();
    }
}

private void commitTransaction() throws SQLException {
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

private void closeDatabaseResources() {
    closeStatement();
    closeConnection();
}

private void closeStatement() {
    try {
        Statement currentStatement = getStatement();
        if (currentStatement != null) {
            currentStatement.close();
        }
    } catch (SQLException exception) {
        // Ignore errors while closing the statement.
    }
}

private void closeConnection() {
    try {
        Connection currentConnection = getConnection();
        if (currentConnection != null) {
            currentConnection.close();
        }
    } catch (SQLException exception) {
        // Ignore errors while closing the connection.
    }
}