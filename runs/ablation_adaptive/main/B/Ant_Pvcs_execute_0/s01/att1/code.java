public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();
    Commandline commandLine = setupCommandLine();
    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();
        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        int result = executeCommand(commandLine, tmp);
        validateResult(result, commandLine);
        validateTempFile(tmp, commandLine);
        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);
        massagePCLI(tmp, tmp2);
        commandLine = setupGetCommandLine(tmp2);
        log("Getting files", Project.MSG_INFO);
        result = runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
        validateResult(result, commandLine);
    } catch (FileNotFoundException | IOException | ParseException e) {
        handleException(e, commandLine);
    } finally {
        deleteTempFiles(tmp, tmp2);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline setupCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));
    commandLine.createArgument().setValue("lvf");
    commandLine.createArgument().setValue("-z");
    commandLine.createArgument().setValue("-aw");
    addWorkspaceToCommandLine(commandLine);
    commandLine.createArgument().setValue("-pr" + getRepository());
    addUserIdToCommandLine(commandLine);
    addPvcsProjectsToCommandLine(commandLine);
    return commandLine;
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

private void addPvcsProjectsToCommandLine(Commandline commandLine) {
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }
    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }
    if (!getPvcsprojects().isEmpty()) {
        Enumeration e = getPvcsprojects().elements();
        while (e.hasMoreElements()) {
            String projectName = ((PvcsProject) e.nextElement()).getName();
            if (projectName == null || (projectName.trim()).equals("")) {
                throw new BuildException("name is a required attribute of pvcsproject");
            }
            commandLine.createArgument().setValue(projectName);
        }
    }
}

private File createTempFile() throws FileNotFoundException {
    Random rand = new Random(System.currentTimeMillis());
    return new File("pvcs_ant_" + rand.nextLong() + ".log");
}

private int executeCommand(Commandline commandLine, File tmp) throws FileNotFoundException {
    int result;
    try (FileOutputStream fos = new FileOutputStream(tmp)) {
        result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
    } catch (IOException e) {
        throw new FileNotFoundException(e.getMessage());
    }
    return result;
}

private void validateResult(int result, Commandline commandLine) {
    if (Execute.isFailure(result) && !ignorerc) {
        String msg = "Failed executing: " + commandLine.toString();
        throw new BuildException(msg, getLocation());
    }
}

private void validateTempFile(File tmp, Commandline commandLine) {
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private Commandline setupGetCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.clearArgs();
    commandLine.setExecutable(getExecutable(GET_EXE));
    addConfigToCommandLine(commandLine);
    addForceToCommandLine(commandLine);
    addPromotionGroupToCommandLine(commandLine);
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    return commandLine;
}

private void addConfigToCommandLine(Commandline commandLine) {
    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }
}

private void addForceToCommandLine(Commandline commandLine) {
    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }
}

private void addPromotionGroupToCommandLine(Commandline commandLine) {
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

private void handleException(Exception e, Commandline commandLine) {
    String msg = "Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void deleteTempFiles(File tmp, File tmp2) {
    if (tmp != null) {
        tmp.delete();
    }
    if (tmp2 != null) {
        tmp2.delete();
    }
}