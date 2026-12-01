public void execute() throws BuildException {
    Vector savedTransaction = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    sqlCommand = sqlCommand.trim();

    validateInput();

    if (resources != null) {
        processResources();
    }

    Transaction t = createTransaction();
    t.setSrc(srcFile);
    t.addText(sqlCommand);

    if (getConnection() == null) {
        // not a valid rdbms
        return;
    }

    processTransactions();

    log(goodSql + " of " + totalSql + " SQL statements executed successfully");

    transactions = savedTransaction;
    sqlCommand = savedSqlCommand;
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
    Iterator iter = resources.iterator();
    while (iter.hasNext()) {
        Resource r = (Resource) iter.next();
        Transaction t = createTransaction();
        t.setSrcResource(r);
    }
}

private void processTransactions() {
    try {
        PrintStream out = getPrintStream();
        try {
            for (Enumeration e = transactions.elements(); e.hasMoreElements();) {
                ((Transaction) e.nextElement()).runTransaction(out);
                if (!isAutocommit()) {
                    log("Committing transaction", Project.MSG_VERBOSE);
                    getConnection().commit();
                }
            }
        } finally {
            FileUtils.close(out);
        }
    } catch (IOException e) {
        handleException(e);
    } catch (SQLException e) {
        handleException(e);
    } finally {
        closeStatementAndConnection();
    }
}

private void handleException(Exception e) {
    closeQuietly();
    setErrorProperty();
    if (onError.equals("abort")) {
        throw new BuildException(e, getLocation());
    }
}

private PrintStream getPrintStream() throws IOException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();
    if (output != null) {
        log("Opening PrintStream to output Resource " + output, Project.MSG_VERBOSE);
        OutputStream os = getOutputStream();
        out = new PrintStream(new BufferedOutputStream(os));
    }
    return out;
}

private OutputStream getOutputStream() throws IOException {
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
    return os;
}

private void closeStatementAndConnection() {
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