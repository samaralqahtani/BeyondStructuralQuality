public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;
    sqlCommand = sqlCommand.trim();

    try {
        validateConfiguration();
        prepareTransactions();
        
        if (getConnection() == null) {
            // not a valid rdbms
            return;
        }

        processTransactions();
        logResults();
    } finally {
        cleanupResources();
        restoreState(savedTransaction, savedSqlCommand);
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

private void prepareTransactions() {
    if (resources != null) {
        // deal with the resources
        Iterator iter = resources.iterator();
        while (iter.hasNext()) {
            Resource r = (Resource) iter.next();
            // Make a transaction for each resource
            Transaction t = createTransaction();
            t.setSrcResource(r);
        }
    }

    // Make a transaction group for the outer command
    Transaction t = createTransaction();
    t.setSrc(srcFile);
    t.addText(sqlCommand);
}

private void processTransactions() throws BuildException {
    try {
        PrintStream out = createPrintStream();
        try {
            executeAllTransactions(out);
        } finally {
            FileUtils.close(out);
        }
    } catch (IOException e) {
        handleTransactionError(e);
    } catch (SQLException e) {
        handleTransactionError(e);
    } finally {
        closeDatabaseResources();
    }
}

private PrintStream createPrintStream() throws BuildException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    
    if (output != null) {
        log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
        try {
            out = createOutputStream();
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        }
    }
    
    return out;
}

private PrintStream createOutputStream() throws IOException {
    OutputStream os = null;
    FileProvider fp = (FileProvider) output.as(FileProvider.class);
    
    if (fp != null) {
        os = new FileOutputStream(fp.getFile(), append);
    } else {
        if (append) {
            Appendable a = (Appendable) output.as(Appendable.class);
            if (a != null) {
                os = a.getAppendOutputStream();
            }
        }
        
        if (os == null) {
            os = output.getOutputStream();
            if (append) {
                log("Ignoring append=true for non-appendable"
                    + " resource " + output,
                    Project.MSG_WARN);
            }
        }
    }
    
    return new PrintStream(new BufferedOutputStream(os));
}

private void executeAllTransactions(PrintStream out) throws SQLException {
    for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
        ((Transaction) e.nextElement()).runTransaction(out);
        if (!isAutocommit()) {
            log("Committing transaction", Project.MSG_VERBOSE);
            getConnection().commit();
        }
    }
}

private void handleTransactionError(Exception e) throws BuildException {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}

private void closeDatabaseResources() {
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

private void logResults() {
    log(goodSql + " of " + totalSql + " SQL statements executed successfully");
}

private void cleanupResources() {
    // Cleanup handled in finally blocks above
}

private void restoreState(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}