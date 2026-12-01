public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();
    Commandline commandLine = buildCommandLine();
    File[] tempFiles = createTempFiles();
    try {
        executeCommand(commandLine, tempFiles[0]);
        createFolders(tempFiles[0]);
        massagePCLI(tempFiles[0], tempFiles[1]);
        executeGetCommand(commandLine, tempFiles[1]);
    } catch (FileNotFoundException | IOException | ParseException e) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage(), getLocation());
    } finally {
        deleteTempFiles(tempFiles);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().isEmpty()) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline buildCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));
    addArgumentsToCommandLine(commandLine);
    return commandLine;
}

private void addArgumentsToCommandLine(Commandline commandLine) {
    commandLine.createArgument().setValue("lvf");
    commandLine.createArgument().setValue("-z");
    commandLine.createArgument().setValue("-aw");
    if (getWorkspace() != null) {
        commandLine.createArgument().setValue("-sp" + getWorkspace());
    }
    commandLine.createArgument().setValue("-pr" + getRepository());
    addUserIdToCommandLine(commandLine);
    addPvcsProjectToCommandLine(commandLine);
}

private void addUserIdToCommandLine(Commandline commandLine) {
    String uid = getUserId();
    if (uid != null) {
        commandLine.createArgument().setValue("-id" + uid);
    }
}

private void addPvcsProjectToCommandLine(Commandline commandLine) {
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }
    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }
    if (!getPvcsprojects().isEmpty()) {
        addPvcsProjectsToCommandLine(commandLine);
    }
}

private void addPvcsProjectsToCommandLine(Commandline commandLine) {
    Enumeration e = getPvcsprojects().elements();
    while (e.hasMoreElements()) {
        String projectName = ((PvcsProject) e.nextElement()).getName();
        if (projectName == null || projectName.trim().isEmpty()) {
            throw new BuildException("name is a required attribute of pvcsproject");
        }
        commandLine.createArgument().setValue(projectName);
    }
}

private File[] createTempFiles() throws FileNotFoundException {
    Random rand = new Random(System.currentTimeMillis());
    return new File[]{new File("pvcs_ant_" + rand.nextLong() + ".log"), new File("pvcs_ant_" + rand.nextLong() + ".log")};
}

private void executeCommand(Commandline commandLine, File tempFile) throws FileNotFoundException {
    int result;
    try (FileOutputStream fos = new FileOutputStream(tempFile)) {
        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
        handleCommandExecutionFailure(result, commandLine);
        validateTempFileExistence(tempFile, commandLine);
    }
}

private void handleCommandExecutionFailure(int result, Commandline commandLine) {
    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }
}

private void validateTempFileExistence(File tempFile, Commandline commandLine) {
    if (!tempFile.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private void executeGetCommand(Commandline commandLine, File tempFile) {
    commandLine.clearArgs();
    commandLine.setExecutable(getExecutable(GET_EXE));
    addGetCommandArgumentsToCommandLine(commandLine);
    commandLine.createArgument().setValue("@" + tempFile.getAbsolutePath());
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    int result = runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
    handleGetCommandExecutionFailure(result, commandLine);
}

private void addGetCommandArgumentsToCommandLine(Commandline commandLine) {
    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }
    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }
    addPromotionGroupOrLabelOrRevisionToCommandLine(commandLine);
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
}

private void addPromotionGroupOrLabelOrRevisionToCommandLine(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else {
        if (getLabel() != null) {
            commandLine.createArgument().setValue("-v" + getLabel());
        } else {
            if (getRevision() != null) {
                commandLine.createArgument().setValue("-r" + getRevision());
            }
        }
    }
}

private void handleGetCommandExecutionFailure(int result, Commandline commandLine) {
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Return code was " + result, getLocation());
    }
}

private void deleteTempFiles(File[] tempFiles) {
    if (tempFiles[0] != null) {
        tempFiles[0].delete();
    }
    if (tempFiles[1] != null) {
        tempFiles[1].delete();
    }
}