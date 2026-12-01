public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;
    sqlCommand = sqlCommand.trim();

    try {
        validateConfiguration();
        processResources();
        
        // Make a transaction group for the outer command
        Transaction t = createTransaction();
        t.setSrc(srcFile);
        t.addText(sqlCommand);

        if (getConnection() == null) {
            // not a valid rdbms
            return;
        }

        executeTransactions();
        log(goodSql + " of " + totalSql + " SQL statements executed successfully");
    } finally {
        transactions = savedTransaction;
        sqlCommand = savedSqlCommand;
    }
}

private void validateConfiguration() throws BuildException {
    if (srcFile == null && sqlCommand.length() == 0 && resources == null) {
        if (transactions.size() == 0) {
            throw new BuildException("Source file or resource collection, "
                                     + "transactions or sql statement "
                                     + "must be set!", getLocation());
        }
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile
                + " is not a file!", getLocation());
    }
}

private void processResources() {
    if (resources != null) {
        Iterator iter = resources.iterator();
        while (iter.hasNext()) {
            Resource r = (Resource) iter.next();
            // Make a transaction for each resource
            Transaction t = createTransaction();
            t.setSrcResource(r);
        }
    }
}

private void executeTransactions() {
    try {
        PrintStream out = createPrintStream();
        try {
            processAllTransactions(out);
        } finally {
            FileUtils.close(out);
        }
    } catch (IOException e) {
        handleExecutionException(e);
    } catch (SQLException e) {
        handleExecutionException(e);
    } finally {
        cleanupDatabaseResources();
    }
}

private PrintStream createPrintStream() throws IOException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    if (output != null) {
        log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
        out = new PrintStream(new BufferedOutputStream(createOutputStream()));
    }
    return out;
}

private OutputStream createOutputStream() throws IOException {
    FileProvider fp = (FileProvider) output.as(FileProvider.class);
    if (fp != null) {
        return new FileOutputStream(fp.getFile(), append);
    } else {
        if (append) {
            Appendable a = (Appendable) output.as(Appendable.class);
            if (a != null) {
                return a.getAppendOutputStream();
            }
        }
        OutputStream os = output.getOutputStream();
        if (append) {
            log("Ignoring append=true for non-appendable"
                + " resource " + output,
                Project.MSG_WARN);
        }
        return os;
    }
}

private void processAllTransactions(PrintStream out) throws SQLException {
    for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
        ((Transaction) e.nextElement()).runTransaction(out);
        if (!isAutocommit()) {
            log("Committing transaction", Project.MSG_VERBOSE);
            getConnection().commit();
        }
    }
}

private void handleExecutionException(Exception e) {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}

private void cleanupDatabaseResources() {
    try {
        if (getStatement() != null) {
            getStatement().close();
        }
    } catch (SQLException ex) {
        // ignore
    }
    try {
        if (getConnection() != null) {
            getConnection().close();
        }
    } catch (SQLException ex) {
        // ignore
    }
}