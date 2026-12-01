public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand.trim();

    validateInput();

    if (resources != null) {
        processResources();
    }

    Transaction t = createTransaction();
    t.setSrc(srcFile);
    t.addText(sqlCommand);

    if (getConnection() == null) {
        return;
    }

    processTransactions();

    log(goodSql + " of " + totalSql + " SQL statements executed successfully");

    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
}

private void validateInput() throws BuildException {
    if (srcFile == null && sqlCommand.length() == 0 && resources == null && transactions.size() == 0) {
        throw new BuildException("Source file or resource collection, transactions or sql statement must be set!", getLocation());
    }

    if (srcFile != null && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile + " is not a file!", getLocation());
    }
}

private void processResources() {
    Iterator iter = resources.iterator();
    while (iter.hasNext()) {
        Resource r = (Resource) iter.next();
        Transaction t = createTransaction();
        t.setSrcResource(r);
    }
}

private void processTransactions() throws BuildException {
    try {
        PrintStream out = KeepAliveOutputStream.wrapSystemOut();
        if (output != null) {
            out = prepareOutputStream();
        }

        for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
            processSingleTransaction(out, e);
        }

        FileUtils.close(out);
    } catch (IOException | SQLException e) {
        handleException(e);
    } finally {
        closeConnections();
    }
}

private PrintStream prepareOutputStream() throws BuildException {
    log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
    OutputStream os = null;
    FileProvider fp = (FileProvider) output.as(FileProvider.class);
    if (fp != null) {
        os = new FileOutputStream(fp.getFile(), append);
    } else {
        os = prepareAppendableOutputStream(os);
    }
    return new PrintStream(new BufferedOutputStream(os));
}

private OutputStream prepareAppendableOutputStream(OutputStream os) throws BuildException {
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

private void processSingleTransaction(PrintStream out, Enumeration e) throws SQLException {
    ((Transaction) e.nextElement()).runTransaction(out);
    if (!isAutocommit()) {
        log("Committing transaction", Project.MSG_VERBOSE);
        getConnection().commit();
    }
}

private void handleException(Exception e) throws BuildException {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}

private void closeConnections() {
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