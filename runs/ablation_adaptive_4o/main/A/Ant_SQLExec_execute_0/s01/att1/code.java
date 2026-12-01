public void execute() throws BuildException {
    validateInput();

    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;
    sqlCommand = sqlCommand.trim();

    try {
        processResources();
        createMainTransaction();

        if (getConnection() == null) {
            return; // No valid RDBMS connection
        }

        executeTransactions();
    } finally {
        restoreState(savedTransaction, savedSqlCommand);
    }
}

private void validateInput() throws BuildException {
    if (srcFile == null && sqlCommand.trim().isEmpty() && resources == null && transactions.isEmpty()) {
        throw new BuildException("Source file, resource collection, transactions, or SQL statement must be set!", getLocation());
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile + " is not a file!", getLocation());
    }
}

private void processResources() {
    if (resources != null) {
        for (Object resource : resources) {
            Resource r = (Resource) resource;
            Transaction t = createTransaction();
            t.setSrcResource(r);
        }
    }
}

private void createMainTransaction() {
    Transaction t = createTransaction();
    t.setSrc(srcFile);
    t.addText(sqlCommand);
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

    log(goodSql + " of " + totalSql + " SQL statements executed successfully");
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
    FileProvider fp = (FileProvider) output.as(FileProvider.class);
    if (fp != null) {
        return new FileOutputStream(fp.getFile(), append);
    }

    if (append) {
        Appendable a = (Appendable) output.as(Appendable.class);
        if (a != null) {
            return a.getAppendOutputStream();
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

private void restoreState(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}