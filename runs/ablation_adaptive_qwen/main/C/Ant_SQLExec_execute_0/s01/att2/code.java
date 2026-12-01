public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;
    sqlCommand = sqlCommand.trim();

    try {
        validateConfiguration();
        setupResources();
        
        if (getConnection() == null) {
            return; // not a valid rdbms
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

private void setupResources() {
    if (resources != null) {
        Iterator iter = resources.iterator();
        while (iter.hasNext()) {
            Resource r = (Resource) iter.next();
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
    PrintStream out = null;
    try {
        out = createPrintStream();
        processAllTransactions(out);
    } catch (IOException e) {
        handleExecutionError(e);
    } catch (SQLException e) {
        handleExecutionError(e);
    } finally {
        FileUtils.close(out);
        closeDatabaseResources();
    }
}

private PrintStream createPrintStream() throws BuildException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    
    if (output != null) {
        try {
            log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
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
        os = getAppendableOutputStream();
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

private OutputStream getAppendableOutputStream() {
    if (append) {
        Appendable a = (Appendable) output.as(Appendable.class);
        if (a != null) {
            try {
                return a.getAppendOutputStream();
            } catch (IOException e) {
                // Handle the IOException by returning null
                // The calling code will fall back to output.getOutputStream()
                return null;
            }
        }
    }
    return null;
}

private void processAllTransactions(PrintStream out) throws SQLException {
    for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
        try {
            ((Transaction) e.nextElement()).runTransaction(out);
        } catch (IOException e1) {
            // Wrap IOException in SQLException since we're in a SQLException-throwing context
            throw new SQLException("IO Error during transaction processing: " + e1.getMessage());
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

private void cleanup(Vector savedTransaction, String savedSqlCommand) {
    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}