public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;
    sqlCommand = sqlCommand.trim();

    try {
        validateInput();
        processResources();
        createOuterTransaction();
        if (getConnection() != null) {
            executeTransactions();
        }
        logExecutionSummary();
    } finally {
        transactions = savedTransaction;
        sqlCommand = savedSqlCommand;
    }
}

private void validateInput() throws BuildException {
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
            Transaction t = createTransaction();
            t.setSrcResource(r);
        }
    }
}

private void createOuterTransaction() {
    Transaction t = createTransaction();
    t.setSrc(srcFile);
    t.addText(sqlCommand);
}

private void executeTransactions() throws BuildException {
    PrintStream out = null;
    try {
        out = createPrintStream();
        for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
            ((Transaction) e.nextElement()).runTransaction(out);
            if (!isAutocommit()) {
                log("Committing transaction", Project.MSG_VERBOSE);
                getConnection().commit();
            }
        }
    } catch (IOException e) {
        handleException(e);
    } catch (SQLException e) {
        handleException(e);
    } finally {
        FileUtils.close(out);
        closeResources();
    }
}

private PrintStream createPrintStream() throws IOException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    if (output != null) {
        log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
        OutputStream os = createOutputStream();
        out = new PrintStream(new BufferedOutputStream(os));
    }
    return out;
}

private OutputStream createOutputStream() throws IOException {
    FileProvider fp = (FileProvider) output.as(FileProvider.class);
    if (fp != null) {
        return new FileOutputStream(fp.getFile(), append);
    } else {
        return createOutputStreamForNonFileProvider();
    }
}

private OutputStream createOutputStreamForNonFileProvider() throws IOException {
    OutputStream os = null;
    if (append) {
        Appendable a = (Appendable) output.as(Appendable.class);
        if (a != null) {
            os = a.getAppendOutputStream();
        }
    }
    if (os == null) {
        os = output.getOutputStream();
        if (append) {
            log("Ignoring append=true for non-appendable resource " + output, Project.MSG_WARN);
        }
    }
    return os;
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

private void logExecutionSummary() {
    log(goodSql + " of " + totalSql + " SQL statements executed successfully");
}

private void handleException(Exception e) throws BuildException {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}