public void execute() throws BuildException {
    Vector savedTransactions = (Vector) transactions.clone();
    String savedSqlCommand = sqlCommand;

    try {
        sqlCommand = sqlCommand.trim();
        validateConfiguration();
        addResourceTransactions();
        addCommandTransaction();

        Connection connection = getConnection();
        if (connection == null) {
            return;
        }

        try {
            executeTransactions(connection);
        } catch (IOException e) {
            handleExecutionError(e);
        } catch (SQLException e) {
            handleExecutionError(e);
        } finally {
            closeDatabaseResources(connection);
        }

        log(goodSql + " of " + totalSql
                + " SQL statements executed successfully");
    } finally {
        transactions = savedTransactions;
        sqlCommand = savedSqlCommand;
    }
}

private void validateConfiguration() {
    boolean hasSource = srcFile != null;
    boolean hasSql = sqlCommand.length() > 0;
    boolean hasResources = resources != null;
    boolean hasTransactions = transactions.size() > 0;

    if (!hasSource && !hasSql && !hasResources && !hasTransactions) {
        throw new BuildException("Source file or resource collection, "
                + "transactions or sql statement must be set!", getLocation());
    }

    if (hasSource && !srcFile.isFile()) {
        throw new BuildException("Source file " + srcFile
                + " is not a file!", getLocation());
    }
}

private void addResourceTransactions() {
    if (resources == null) {
        return;
    }

    Iterator iterator = resources.iterator();
    while (iterator.hasNext()) {
        Transaction transaction = createTransaction();
        transaction.setSrcResource((Resource) iterator.next());
    }
}

private void addCommandTransaction() {
    Transaction transaction = createTransaction();
    transaction.setSrc(srcFile);
    transaction.addText(sqlCommand);
}

private void executeTransactions(Connection connection)
        throws IOException, SQLException {
    PrintStream out = KeepAliveOutputStream.wrapSystemOut();

    try {
        if (output != null) {
            out = createOutputPrintStream();
        }

        for (Enumeration entries = transactions.elements();
                entries.hasMoreElements();) {
            Transaction transaction = (Transaction) entries.nextElement();
            transaction.runTransaction(out);
            commitIfRequired(connection);
        }
    } finally {
        FileUtils.close(out);
    }
}

private PrintStream createOutputPrintStream() throws IOException {
    log("Opening PrintStream to output Resource " + output,
            Project.MSG_VERBOSE);

    OutputStream stream = getOutputStream();
    return new PrintStream(new BufferedOutputStream(stream));
}

private OutputStream getOutputStream() throws IOException {
    FileProvider fileProvider =
            (FileProvider) output.as(FileProvider.class);

    if (fileProvider != null) {
        return new FileOutputStream(fileProvider.getFile(), append);
    }

    if (append) {
        Appendable appendable = (Appendable) output.as(Appendable.class);
        if (appendable != null) {
            return appendable.getAppendOutputStream();
        }
    }

    OutputStream stream = output.getOutputStream();
    if (append) {
        log("Ignoring append=true for non-appendable resource " + output,
                Project.MSG_WARN);
    }
    return stream;
}

private void commitIfRequired(Connection connection) throws SQLException {
    if (!isAutocommit()) {
        log("Committing transaction", Project.MSG_VERBOSE);
        connection.commit();
    }
}

private void handleExecutionError(Exception exception)
        throws BuildException {
    closeQuietly();
    setErrorProperty();

    if ("abort".equals(onError)) {
        throw new BuildException(exception, getLocation());
    }
}

private void closeDatabaseResources(Connection connection) {
    closeStatement();
    closeConnection(connection);
}

private void closeStatement() {
    if (statement == null) {
        return;
    }

    try {
        statement.close();
    } catch (SQLException ignored) {
        // Ignore cleanup failures.
    }
}

private void closeConnection(Connection connection) {
    if (connection == null) {
        return;
    }

    try {
        connection.close();
    } catch (SQLException ignored) {
        // Ignore cleanup failures.
    }
}