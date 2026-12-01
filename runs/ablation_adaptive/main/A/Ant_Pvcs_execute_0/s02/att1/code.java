public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();
    Commandline commandLine = buildCommandLine();
    File[] tempFiles = createTempFiles();
    executeCommand(commandLine, tempFiles[0]);
    createFolders(tempFiles[0]);
    massagePCLI(tempFiles[0], tempFiles[1]);
    executeGetCommand(commandLine, tempFiles[1]);
    deleteTempFiles(tempFiles);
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
    addWorkspaceToCommandLine(commandLine);
    commandLine.createArgument().setValue("-pr" + getRepository());
    addUserIdToCommandLine(commandLine);
    addPvcsProjectToCommandLine(commandLine);
}

private void addWorkspaceToCommandLine(Commandline commandLine) {
    if (getWorkspace() != null) {
        commandLine.createArgument().setValue("-sp" + getWorkspace());
    }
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
    addPvcsProjectsToCommandLine(commandLine);
}

private void addPvcsProjectsToCommandLine(Commandline commandLine) {
    if (!getPvcsprojects().isEmpty()) {
        Enumeration e = getPvcsprojects().elements();
        while (e.hasMoreElements()) {
            String projectName = ((PvcsProject) e.nextElement()).getName();
            validateProjectName(projectName);
            commandLine.createArgument().setValue(projectName);
        }
    }
}

private void validateProjectName(String projectName) {
    if (projectName == null || projectName.trim().isEmpty()) {
        throw new BuildException("name is a required attribute of pvcsproject");
    }
}

private File[] createTempFiles() throws FileNotFoundException {
    Random rand = new Random(System.currentTimeMillis());
    File tmp = new File("pvcs_ant_" + rand.nextLong() + ".log");
    File tmp2 = new File("pvcs_ant_" + rand.nextLong() + ".log");
    return new File[]{tmp, tmp2};
}

private void executeCommand(Commandline commandLine, File tmp) throws FileNotFoundException {
    int result;
    try (FileOutputStream fos = new FileOutputStream(tmp)) {
        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
        validateCommandExecution(result, commandLine, tmp);
    } catch (IOException e) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage(), getLocation());
    }
}

private void validateCommandExecution(int result, Commandline commandLine, File tmp) {
    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private void executeGetCommand(Commandline commandLine, File tmp2) {
    commandLine.clearArgs();
    commandLine.setExecutable(getExecutable(GET_EXE));
    addGetArgumentsToCommandLine(commandLine);
    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    int result = runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Return code was " + result, getLocation());
    }
}

private void addGetArgumentsToCommandLine(Commandline commandLine) {
    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }
    addForceToCommandLine(commandLine);
    addPromotionGroupOrLabelOrRevisionToCommandLine(commandLine);
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
}

private void addForceToCommandLine(Commandline commandLine) {
    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }
}

private void addPromotionGroupOrLabelOrRevisionToCommandLine(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else {
        addLabelOrRevisionToCommandLine(commandLine);
    }
}

private void addLabelOrRevisionToCommandLine(Commandline commandLine) {
    if (getLabel() != null) {
        commandLine.createArgument().setValue("-v" + getLabel());
    } else {
        if (getRevision() != null) {
            commandLine.createArgument().setValue("-r" + getRevision());
        }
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