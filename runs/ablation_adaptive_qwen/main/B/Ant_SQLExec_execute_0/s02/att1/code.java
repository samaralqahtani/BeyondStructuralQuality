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
        // deal with the resources
        Iterator iter = resources.iterator();
        while (iter.hasNext()) {
            Resource r = (Resource) iter.next();
            // Make a transaction for each resource
            Transaction t = createTransaction();
            t.setSrcResource(r);
        }
    }
}

private void executeTransactions() throws BuildException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    try {
        out = createOutputStreamIfNeeded(out);
        
        // Process all transactions
        for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
            ((Transaction) e.nextElement()).runTransaction(out);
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
        closeResources();
        FileUtils.close(out);
    }
}

private PrintStream createOutputStreamIfNeeded(PrintStream defaultStream) throws IOException {
    if (output == null) {
        return defaultStream;
    }
    
    log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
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

private void handleExecutionException(Exception e) throws BuildException {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}

private void closeResources() {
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