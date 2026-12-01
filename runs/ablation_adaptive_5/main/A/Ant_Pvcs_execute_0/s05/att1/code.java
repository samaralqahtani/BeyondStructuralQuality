public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = createListVersionedFilesCommand();
    File listOutput = null;
    File getInput = null;

    try {
        File[] temporaryFiles = createTemporaryFiles();
        listOutput = temporaryFiles[0];
        getInput = temporaryFiles[1];

        executeListVersionedFiles(commandLine, listOutput);

        log("Creating folders", Project.MSG_INFO);
        createFolders(listOutput);
        massagePCLI(listOutput, getInput);

        commandLine = createGetCommand(getInput);
        executeGet(commandLine);
    } catch (IOException e) {
        throw createExecutionException(commandLine, e);
    } catch (ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        deleteQuietly(listOutput);
        deleteQuietly(getInput);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().length() == 0) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline createListVersionedFilesCommand() {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(PCLI_EXE));

    addArgument(commandLine, "lvf");
    addArgument(commandLine, "-z");
    addArgument(commandLine, "-aw");

    if (getWorkspace() != null) {
        addArgument(commandLine, "-sp" + getWorkspace());
    }

    addArgument(commandLine, "-pr" + getRepository());

    if (getUserId() != null) {
        addArgument(commandLine, "-id" + getUserId());
    }

    addPvcsProjects(commandLine);
    return commandLine;
}

private void addPvcsProjects(Commandline commandLine) {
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

        if (projectName == null || projectName.trim().length() == 0) {
            throw new BuildException(
                "name is a required attribute of pvcsproject");
        }

        addArgument(commandLine, projectName);
    }
}

private File[] createTemporaryFiles() {
    Random random = new Random(System.currentTimeMillis());
    return new File[] {
        new File("pvcs_ant_" + random.nextLong() + ".log"),
        new File("pvcs_ant_" + random.nextLong() + ".log")
    };
}

private void executeListVersionedFiles(
        Commandline commandLine, File outputFile) throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);

    FileOutputStream output = new FileOutputStream(outputFile);
    int result;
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

    if (!outputFile.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
                + "No output generated from executing PVCS commandline "
                + "interface \"pcli\" and \"get\"");
    }
}

private Commandline createGetCommand(File inputFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (hasText(getConfig())) {
        addArgument(commandLine, "-c" + getConfig());
    }

    addArgument(commandLine, "yes".equals(getForce()) ? "-Y" : "-N");
    addVersionSelector(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + inputFile.getAbsolutePath());
    return commandLine;
}

private void addVersionSelector(Commandline commandLine) {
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

private boolean hasText(String value) {
    return value != null && value.length() > 0;
}

private BuildException createExecutionException(
        Commandline commandLine, Exception exception) {
    return new BuildException(
        "Failed executing: " + commandLine.toString()
            + ". Exception: " + exception.getMessage(),
        getLocation());
}

private void deleteQuietly(File file) {
    if (file != null) {
        file.delete();
    }
}