public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    sqlCommand = sqlCommand.trim();

    try {
        validateInputs();

        if (resources != null) {
            processResources();
        }

        createTransactionForCommand();

        if (getConnection() == null) {
            return; // Not a valid RDBMS
        }

        executeTransactions();
        log(goodSql + " of " + totalSql + " SQL statements executed successfully");
    } finally {
        restoreOriginalState(savedTransaction, savedSqlCommand);
    }
}

private void validateInputs() throws BuildException {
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

private void createTransactionForCommand() {
    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
}

private void executeTransactions() throws BuildException {
    PrintStream out = null;
    try {
        out = setupOutputStream();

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
        cleanupResources(out);
    }
}

private PrintStream setupOutputStream() throws IOException {
    if (output == null) {
        return KeepAliveOutputStream.wrapSystemOut();
    }

    log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
    OutputStream os = getOutputStreamForResource();
    return new PrintStream(new BufferedOutputStream(os));
}

private OutputStream getOutputStreamForResource() throws IOException {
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

private void cleanupResources(PrintStream out) {
    FileUtils.close(out);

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

private void restoreOriginalState(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}