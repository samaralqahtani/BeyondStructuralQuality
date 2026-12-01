public void execute() throws BuildException {
    validateInput();
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    try {
        sqlCommand = sqlCommand.trim();
        prepareTransactions();

        if (getConnection() == null) {
            return; // Not a valid RDBMS
        }

        executeTransactions();
        log(goodSql + " of " + totalSql + " SQL statements executed successfully");
    } finally {
        transactions = savedTransaction;
        sqlCommand = savedSqlCommand;
    }
}

private void validateInput() throws BuildException {
    if (srcFile == null && (sqlCommand == null || sqlCommand.trim().isEmpty()) && resources == null) {
        if (transactions.isEmpty()) {
            throw new BuildException("Source file, resource collection, transactions, or SQL statement must be set!", getLocation());
        }
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile + " is not a file!", getLocation());
    }
}

private void prepareTransactions() {
    if (resources != null) {
        Iterator iter = resources.iterator();
        while (iter.hasNext()) {
            Resource resource = (Resource) iter.next();
            Transaction transaction = createTransaction();
            transaction.setSrcResource(resource);
        }
    }

    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
}

private void executeTransactions() throws BuildException {
    PrintStream out = null;
    try {
        out = initializeOutputStream();
        processTransactions(out);
    } catch (IOException | SQLException e) {
        handleExecutionException(e);
    } finally {
        FileUtils.close(out);
        closeResources();
    }
}

private PrintStream initializeOutputStream() throws IOException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    if (output != null) {
        log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
        OutputStream os = createOutputStream();
        out = new PrintStream(new BufferedOutputStream(os));
    }
    return out;
}

private OutputStream createOutputStream() throws IOException {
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

private void processTransactions(PrintStream out) throws SQLException {
    for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
        Transaction transaction = (Transaction) e.nextElement();
        transaction.runTransaction(out);

        if (!isAutocommit()) {
            log("Committing transaction", Project.MSG_VERBOSE);
            getConnection().commit();
        }
    }
}

private void handleExecutionException(Exception e) throws BuildException {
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
        // Ignore
    }

    try {
        if (getConnection() != null) {
            getConnection().close();
        }
    } catch (SQLException ignored) {
        // Ignore
    }
}