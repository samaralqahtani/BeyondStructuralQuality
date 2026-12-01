public void execute() throws BuildException {
    validateRepository();
    Commandline commandLine = buildInitialCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();

        executeCommand(commandLine, tmp);

        validateCommandOutput(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);

        log("Processing PCLI output", Project.MSG_INFO);
        massagePCLI(tmp, tmp2);

        commandLine = buildGetCommandLine(tmp2);
        executeCommand(commandLine, null);

    } catch (IOException e) {
        handleExecutionException(commandLine, e);
    } catch (ParseException e) {
        handleExecutionException(commandLine, e);
    } finally {
        cleanupTempFiles(tmp, tmp2);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline buildInitialCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));
    commandLine.createArgument().setValue("lvf");
    commandLine.createArgument().setValue("-z");
    commandLine.createArgument().setValue("-aw");

    if (getWorkspace() != null) {
        commandLine.createArgument().setValue("-sp" + getWorkspace());
    }
    commandLine.createArgument().setValue("-pr" + getRepository());

    if (getUserId() != null) {
        commandLine.createArgument().setValue("-id" + getUserId());
    }

    addProjectsToCommandLine(commandLine);
    return commandLine;
}

private void addProjectsToCommandLine(Commandline commandLine) {
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }

    Enumeration e = getPvcsprojects().elements();
    while (e.hasMoreElements()) {
        String projectName = ((PvcsProject) e.nextElement()).getName();
        if (projectName == null || projectName.trim().equals("")) {
            throw new BuildException("name is a required attribute of pvcsproject");
        }
        commandLine.createArgument().setValue(projectName);
    }
}

private File createTempFile() throws IOException {
    Random rand = new Random(System.currentTimeMillis());
    return new File("pvcs_ant_" + rand.nextLong() + ".log");
}

private void executeCommand(Commandline commandLine, File outputFile) throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    int result = 0;
    FileOutputStream fos = null;
    try {
        if (outputFile != null) {
            fos = new FileOutputStream(outputFile);
        }
        ExecuteStreamHandler streamHandler = outputFile != null
                ? new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN))
                : new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN);
        result = runCmd(commandLine, streamHandler);
    } finally {
        if (fos != null) {
            try {
                fos.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }
}

private void validateCommandOutput(File tmp) {
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated.");
    }
}

private Commandline buildGetCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }

    commandLine.createArgument().setValue(getForce() != null && getForce().equals("yes") ? "-Y" : "-N");

    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        commandLine.createArgument().setValue("-v" + getLabel());
    } else if (getRevision() != null) {
        commandLine.createArgument().setValue("-r" + getRevision());
    }

    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }

    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    return commandLine;
}

private void handleExecutionException(Commandline commandLine, Exception e) {
    String msg = "Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void cleanupTempFiles(File file1, File file2) {
    if (file1 != null && file1.exists()) {
        file1.delete();
    }
    if (file2 != null && file2.exists()) {
        file2.delete();
    }
}