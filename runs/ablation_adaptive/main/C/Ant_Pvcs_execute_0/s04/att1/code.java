public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = buildCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();

        int result = executeCommand(commandLine, tmp);

        validateExecution(result, commandLine, tmp);

        createFolders(tmp);

        massagePCLI(tmp, tmp2);

        commandLine = buildGetCommandLine(tmp2);

        result = executeGetCommand(commandLine);

        validateGetExecution(result, commandLine);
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

private Commandline buildCommandLine() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));

    commandLine.createArgument().setValue("lvf");
    commandLine.createArgument().setValue("-z");
    commandLine.createArgument().setValue("-aw");
    if (getWorkspace() != null) {
        commandLine.createArgument().setValue("-sp" + getWorkspace());
    }
    commandLine.createArgument().setValue("-pr" + getRepository());

    String uid = getUserId();
    if (uid != null) {
        commandLine.createArgument().setValue("-id" + uid);
    }

    setPvcsProject(commandLine);

    return commandLine;
}

private void setPvcsProject(Commandline commandLine) {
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
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    FileOutputStream fos = new FileOutputStream(tmp);
    try {
        return runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(fos);
    }
}

private void validateExecution(int result, Commandline commandLine, File tmp) {
    if (Execute.isFailure(result) && !ignorerc) {
        String msg = "Failed executing: " + commandLine.toString();
        throw new BuildException(msg, getLocation());
    }

    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private Commandline buildGetCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }

    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }

    setPromotionGroupOrLabelOrRevision(commandLine);

    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }

    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());

    return commandLine;
}

private void setPromotionGroupOrLabelOrRevision(Commandline commandLine) {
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

private int executeGetCommand(Commandline commandLine) {
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    return runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
}

private void validateGetExecution(int result, Commandline commandLine) {
    if (result != 0 && !ignorerc) {
        String msg = "Failed executing: " + commandLine.toString() + ". Return code was " + result;
        throw new BuildException(msg, getLocation());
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