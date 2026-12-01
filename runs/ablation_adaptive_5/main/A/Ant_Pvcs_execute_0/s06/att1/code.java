public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = createListVersionedFilesCommand();
    File listOutput = createTemporaryFile();
    File getInput = createTemporaryFile();

    try {
        executeListVersionedFiles(commandLine, listOutput);
        prepareGetInput(listOutput, getInput);

        commandLine = createGetCommand(getInput);
        executeGet(commandLine);
    } catch (IOException e) {
        throw createExecutionException(commandLine, e);
    } catch (ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        delete(listOutput);
        delete(getInput);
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
    addOptionalPrefixedArgument(commandLine, "-sp", getWorkspace());
    addArgument(commandLine, "-pr" + getRepository());
    addOptionalPrefixedArgument(commandLine, "-id", getUserId());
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

        if (projectName == null || projectName.trim().length() == 0) {
            throw new BuildException(
                "name is a required attribute of pvcsproject");
        }

        addArgument(commandLine, projectName);
    }
}

private void executeListVersionedFiles(Commandline commandLine, File output)
        throws IOException {
    FileOutputStream outputStream = new FileOutputStream(output);

    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    try {
        int result = runCmd(
            commandLine,
            new PumpStreamHandler(
                outputStream,
                new LogOutputStream(this, Project.MSG_WARN)));

        if (Execute.isFailure(result) && !ignorerc) {
            throw new BuildException(
                "Failed executing: " + commandLine.toString(),
                getLocation());
        }
    } finally {
        FileUtils.close(outputStream);
    }

    if (!output.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
                + "No output generated from executing PVCS commandline "
                + "interface \"pcli\" and \"get\"");
    }
}

private void prepareGetInput(File listOutput, File getInput)
        throws IOException, ParseException {
    log("Creating folders", Project.MSG_INFO);
    createFolders(listOutput);
    massagePCLI(listOutput, getInput);
}

private Commandline createGetCommand(File getInput) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addOptionalPrefixedArgument(commandLine, "-c", getConfig());
    addArgument(commandLine, "yes".equals(getForce()) ? "-Y" : "-N");
    addVersionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + getInput.getAbsolutePath());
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

private void addOptionalPrefixedArgument(
        Commandline commandLine, String prefix, String value) {
    if (value != null && value.length() > 0) {
        addArgument(commandLine, prefix + value);
    }
}

private void addArgument(Commandline commandLine, String value) {
    commandLine.createArgument().setValue(value);
}

private File createTemporaryFile() {
    Random random = new Random(System.currentTimeMillis());
    return new File("pvcs_ant_" + random.nextLong() + ".log");
}

private BuildException createExecutionException(
        Commandline commandLine, Exception exception) {
    return new BuildException(
        "Failed executing: " + commandLine.toString()
            + ". Exception: " + exception.getMessage(),
        getLocation());
}

private void delete(File file) {
    if (file != null) {
        file.delete();
    }
}