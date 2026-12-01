public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    sqlCommand = sqlCommand.trim();

    try {
        validateInput();

        if (resources != null) {
            processResources();
        }

        Transaction mainTransaction = createMainTransaction();

        if (getConnection() == null) {
            return; // Not a valid RDBMS
        }

        executeTransactions(mainTransaction);
    } finally {
        restoreState(savedTransaction, savedSqlCommand);
    }
}

private void validateInput() throws BuildException {
    if (srcFile == null && sqlCommand.length() == 0 && resources == null && transactions.isEmpty()) {
        throw new BuildException("Source file, resource collection, transactions, or SQL statement must be set!", getLocation());
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile + " is not a file!", getLocation());
    }
}

private void processResources() {
    Iterator iter = resources.iterator();
    while (iter.hasNext()) {
        Resource resource = (Resource) iter.next();
        Transaction transaction = createTransaction();
        transaction.setSrcResource(resource);
    }
}

private Transaction createMainTransaction() {
    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
    return transaction;
}

private void executeTransactions(Transaction mainTransaction) throws BuildException {
    PrintStream out = null;
    try {
        out = createOutputStream();

        for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
            Transaction transaction = (Transaction) e.nextElement();
            transaction.runTransaction(out);

            if (!isAutocommit()) {
                log("Committing transaction", Project.MSG_VERBOSE);
                getConnection().commit();
            }
        }
    } catch (IOException e) {
        handleExecutionException(e);
    } catch (SQLException e) {
        handleExecutionException(e);
    } finally {
        FileUtils.close(out);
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

private void restoreState(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}