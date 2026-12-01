public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;
    sqlCommand = sqlCommand.trim();

    try {
        validateConfiguration();
        setupResources();
        
        if (getConnection() == null) {
            // not a valid rdbms
            return;
        }

        executeTransactions();
        logResults();
    } finally {
        cleanup(savedTransaction, savedSqlCommand);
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

private void setupResources() throws BuildException {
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

private void executeTransactions() throws BuildException {
    try {
        PrintStream out = createPrintStream();
        try {
            processAllTransactions(out);
        } finally {
            FileUtils.close(out);
        }
    } catch (IOException e) {
        handleExecutionError(e);
    } catch (SQLException e) {
        handleExecutionError(e);
    } catch (BuildException e) {
        handleExecutionError(e);
    } finally {
        closeConnection();
    }
}

private PrintStream createPrintStream() throws BuildException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    
    if (output != null) {
        try {
            log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
            OutputStream os = createOutputStream();
            out = new PrintStream(new BufferedOutputStream(os));
        } catch (IOException e) {
            throw new BuildException("Failed to create output stream", e);
        }
    }
    
    return out;
}

private OutputStream createOutputStream() throws BuildException, IOException {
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
        try {
            ((Transaction) e.nextElement()).runTransaction(out);
        } catch (IOException ex) {
            throw new BuildException("IO Error processing transaction", ex);
        }
        if (!isAutocommit()) {
            log("Committing transaction", Project.MSG_VERBOSE);
            getConnection().commit();
        }
    }
}

private void handleExecutionError(Exception e) throws BuildException {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}

private void closeConnection() {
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

private void cleanup(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}