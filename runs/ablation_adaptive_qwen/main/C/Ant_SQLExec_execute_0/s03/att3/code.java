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

        processTransactions();
        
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

private void setupResources() {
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
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    try {
        if (output != null) {
            out = createPrintStream();
        }

        executeAllTransactions(out);
    } catch (IOException e) {
        handleTransactionError(e);
    } catch (SQLException e) {
        handleTransactionError(e);
    } finally {
        FileUtils.close(out);
        cleanupConnection();
    }
}

private PrintStream createPrintStream() throws BuildException {
    try {
        log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
        return new PrintStream(new BufferedOutputStream(createOutputStream()));
    } catch (IOException e) {
        throw new BuildException("Failed to create output stream", e, getLocation());
    }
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

private void executeAllTransactions(PrintStream out) throws SQLException {
    try {
        for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
            ((Transaction) e.nextElement()).runTransaction(out);
            if (!isAutocommit()) {
                log("Committing transaction", Project.MSG_VERBOSE);
                getConnection().commit();
            }
        }
    } catch (IOException e) {
        throw new BuildException(e, getLocation());
    }
}

private void handleTransactionError(Exception e) {
    closeQuietly();
    setErrorProperty();
    if ("abort".equals(onError)) {
        throw new BuildException(e, getLocation());
    }
}

private void cleanupConnection() {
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