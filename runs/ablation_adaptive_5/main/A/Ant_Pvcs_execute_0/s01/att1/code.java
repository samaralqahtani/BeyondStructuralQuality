public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = createListVersionedFilesCommand();
    File outputFile = null;
    File commandFile = null;

    try {
        Random random = new Random(System.currentTimeMillis());
        outputFile = createTemporaryLogFile(random);
        commandFile = createTemporaryLogFile(random);

        executeListVersionedFiles(commandLine, outputFile);
        verifyOutputExists(outputFile);

        log("Creating folders", Project.MSG_INFO);
        createFolders(outputFile);
        massagePCLI(outputFile, commandFile);

        commandLine = createGetCommand(commandFile);
        executeGet(commandLine);
    } catch (IOException e) {
        throw createExecutionException(commandLine, e);
    } catch (ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        delete(outputFile);
        delete(commandFile);
    }
}

private void validateRepository() {
    if (isBlank(repository)) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline createListVersionedFilesCommand() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));

    addArgument(commandLine, "lvf");
    addArgument(commandLine, "-z");
    addArgument(commandLine, "-aw");
    addOptionalArgument(commandLine, "-sp", getWorkspace());
    addArgument(commandLine, "-pr" + getRepository());
    addOptionalArgument(commandLine, "-id", getUserId());
    addProjects(commandLine);

    return commandLine;
}

private void addProjects(Commandline commandLine) {
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    if (getPvcsproject() != null) {
        addArgument(commandLine, getPvcsproject());
    }

    Enumeration projects = getPvcsprojects().elements();
    while (projects.hasMoreElements()) {
        PvcsProject project = (PvcsProject) projects.nextElement();
        String projectName = project.getName();

        if (isBlank(projectName)) {
            throw new BuildException(
                "name is a required attribute of pvcsproject");
        }

        addArgument(commandLine, projectName);
    }
}

private void executeListVersionedFiles(Commandline commandLine, File outputFile)
        throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);

    int result;
    FileOutputStream output = new FileOutputStream(outputFile);
    try {
        result = runCmd(
            commandLine,
            new PumpStreamHandler(
                output,
                new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(output);
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine.toString(),
            getLocation());
    }
}

private void verifyOutputExists(File outputFile) {
    if (!outputFile.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
                + "No output generated from executing PVCS commandline "
                + "interface \"pcli\" and \"get\"");
    }
}

private Commandline createGetCommand(File commandFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addOptionalNonEmptyArgument(commandLine, "-c", getConfig());
    addArgument(commandLine, "yes".equals(getForce()) ? "-Y" : "-N");
    addVersionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + commandFile.getAbsolutePath());
    return commandLine;
}

private void addVersionArgument(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        addArgument(commandLine, "-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        addArgument(commandLine, "-v" + getLabel());
    } else if (getRevision() != null) {
        addArgument(commandLine, "-r" + getRevision());
    }
}

private void executeGet(Commandline commandLine) throws IOException {
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);

    int result = runCmd(
        commandLine,
        new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));

    if (result != 0 && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine.toString()
                + ". Return code was " + result,
            getLocation());
    }
}

private void addArgument(Commandline commandLine, String value) {
    commandLine.createArgument().setValue(value);
}

private void addOptionalArgument(
        Commandline commandLine, String prefix, String value) {
    if (value != null) {
        addArgument(commandLine, prefix + value);
    }
}

private void addOptionalNonEmptyArgument(
        Commandline commandLine, String prefix, String value) {
    if (value != null && value.length() > 0) {
        addArgument(commandLine, prefix + value);
    }
}

private boolean isBlank(String value) {
    return value == null || value.trim().length() == 0;
}

private File createTemporaryLogFile(Random random) {
    return new File("pvcs_ant_" + random.nextLong() + ".log");
}

private BuildException createExecutionException(
        Commandline commandLine, Exception cause) {
    String message = "Failed executing: " + commandLine.toString()
        + ". Exception: " + cause.getMessage();
    return new BuildException(message, getLocation());
}

private void delete(File file) {
    if (file != null) {
        file.delete();
    }
}