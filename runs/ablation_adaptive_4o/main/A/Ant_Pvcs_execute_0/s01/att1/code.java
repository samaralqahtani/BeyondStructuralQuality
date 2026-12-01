public void execute() throws org.apache.tools.ant.BuildException {
    validateInputs();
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

        massagePCLIOutput(tmp, tmp2);

        Commandline getCommandLine = buildGetCommandLine(tmp2);
        executeGetCommand(getCommandLine);

    } catch (IOException | ParseException e) {
        handleExecutionException(e, commandLine);
    } finally {
        cleanupTempFiles(tmp, tmp2);
    }
}

private void validateInputs() {
    if (repository == null || repository.trim().isEmpty()) {
        throw new BuildException("Required argument repository not specified");
    }

    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    if (!getPvcsprojects().isEmpty()) {
        for (PvcsProject project : getPvcsprojects()) {
            if (project.getName() == null || project.getName().trim().isEmpty()) {
                throw new BuildException("name is a required attribute of pvcsproject");
            }
        }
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

    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }

    for (PvcsProject project : getPvcsprojects()) {
        commandLine.createArgument().setValue(project.getName());
    }

    return commandLine;
}

private File createTempFile() throws IOException {
    return File.createTempFile("pvcs_ant_", ".log");
}

private void executeCommand(Commandline commandLine, File outputFile) throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    try (FileOutputStream fos = new FileOutputStream(outputFile)) {
        int result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));
        if (Execute.isFailure(result) && !ignorerc) {
            throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
        }
    }
}

private void validateCommandOutput(File tmp) {
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private void massagePCLIOutput(File inputFile, File outputFile) throws IOException {
    massagePCLI(inputFile, outputFile);
}

private Commandline buildGetCommandLine(File inputFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (getConfig() != null && !getConfig().isEmpty()) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }

    commandLine.createArgument().setValue(getForce() != null && getForce().equalsIgnoreCase("yes") ? "-Y" : "-N");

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

    commandLine.createArgument().setValue("@" + inputFile.getAbsolutePath());
    return commandLine;
}

private void executeGetCommand(Commandline commandLine) throws IOException {
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);

    int result = runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Return code was " + result, getLocation());
    }
}

private void handleExecutionException(Exception e, Commandline commandLine) {
    String msg = "Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void cleanupTempFiles(File... files) {
    for (File file : files) {
        if (file != null && file.exists()) {
            file.delete();
        }
    }
}