public void execute() throws BuildException {
    validateInputs();
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand.trim();
    sqlCommand = savedSqlCommand;

    try {
        processResources();
        createOuterTransaction();

        if (getConnection() == null) {
            return; // Not a valid RDBMS
        }

        executeTransactions();
        logExecutionSummary();
    } finally {
        restoreState(savedTransaction, savedSqlCommand);
    }
}

private void validateInputs() throws BuildException {
    if (srcFile == null && sqlCommand.trim().isEmpty() && resources == null && transactions.isEmpty()) {
        throw new BuildException("Source file, resource collection, transactions, or SQL statement must be set!", getLocation());
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile + " is not a file!", getLocation());
    }
}

private void processResources() {
    if (resources != null) {
        for (Object resourceObj : resources) {
            Resource resource = (Resource) resourceObj;
            Transaction transaction = createTransaction();
            transaction.setSrcResource(resource);
        }
    }
}

private void createOuterTransaction() {
    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
}

private void executeTransactions() throws BuildException {
    try (PrintStream out = createOutputStream()) {
        for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
            Transaction transaction = (Transaction) e.nextElement();
            transaction.runTransaction(out);

            if (!isAutocommit()) {
                log("Committing transaction", Project.MSG_VERBOSE);
                getConnection().commit();
            }
        }
    } catch (IOException | SQLException e) {
        handleExecutionError(e);
    } finally {
        closeResources();
    }
}

private PrintStream createOutputStream() throws IOException {
    if (output == null) {
        return KeepAliveOutputStream.wrapSystemOut();
    }

    log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
    OutputStream os = createOutputStreamForResource();
    return new PrintStream(new BufferedOutputStream(os));
}

private OutputStream createOutputStreamForResource() throws IOException {
    FileProvider fileProvider = (FileProvider) output.as(FileProvider.class);
    if (fileProvider != null) {
        return new FileOutputStream(fileProvider.getFile(), append);
    }

    if (append) {
        Appendable appendable = (Appendable) output.as(Appendable.class);
        if (appendable != null) {
            return appendable.getAppendOutputStream();
        }
    }

    OutputStream os = output.getOutputStream();
    if (append) {
        log("Ignoring append=true for non-appendable resource " + output, Project.MSG_WARN);
    }
    return os;
}

private void handleExecutionError(Exception e) throws BuildException {
    closeQuietly();
    setErrorProperty();
    if ("abort".equals(onError)) {
        throw new BuildException(e, getLocation());
    }
}

private void closeResources() {
    try {
        if (getStatement() != null) {
            getStatement().close();
        }
    } catch (SQLException ignored) {
    }

    try {
        if (getConnection() != null) {
            getConnection().close();
        }
    } catch (SQLException ignored) {
    }
}

private void logExecutionSummary() {
    log(goodSql + " of " + totalSql + " SQL statements executed successfully");
}

private void restoreState(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}