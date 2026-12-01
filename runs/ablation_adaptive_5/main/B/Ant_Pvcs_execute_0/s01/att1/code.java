public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = createListCommandLine();
    File tmp = null;
    File tmp2 = null;

    try {
        Random random = new Random(System.currentTimeMillis());
        tmp = createTemporaryLogFile(random);
        tmp2 = createTemporaryLogFile(random);

        executeListCommand(commandLine, tmp);
        verifyListOutput(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);
        massagePCLI(tmp, tmp2);

        commandLine = createGetCommandLine(tmp2);
        executeGetCommand(commandLine);
    } catch (IOException e) {
        throw createExecutionException(commandLine, e);
    } catch (ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        deleteFile(tmp);
        deleteFile(tmp2);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline createListCommandLine() {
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
        validateProjectName(projectName);
        addArgument(commandLine, projectName);
    }
}

private void validateProjectName(String projectName) {
    if (projectName == null || projectName.trim().equals("")) {
        throw new BuildException(
            "name is a required attribute of pvcsproject");
    }
}

private File createTemporaryLogFile(Random random) {
    return new File("pvcs_ant_" + random.nextLong() + ".log");
}

private void executeListCommand(Commandline commandLine, File output)
        throws IOException {
    FileOutputStream stream = new FileOutputStream(output);
    int result;

    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    try {
        result = runCmd(
            commandLine,
            new PumpStreamHandler(
                stream,
                new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(stream);
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine.toString(),
            getLocation());
    }
}

private void verifyListOutput(File output) {
    if (!output.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
            + "No output generated from executing PVCS commandline "
            + "interface \"pcli\" and \"get\"");
    }
}

private Commandline createGetCommandLine(File input) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addConfigArgument(commandLine);
    addForceArgument(commandLine);
    addVersionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + input.getAbsolutePath());
    return commandLine;
}

private void addConfigArgument(Commandline commandLine) {
    String currentConfig = getConfig();
    if (currentConfig != null && currentConfig.length() > 0) {
        addArgument(commandLine, "-c" + currentConfig);
    }
}

private void addForceArgument(Commandline commandLine) {
    addArgument(commandLine, "yes".equals(getForce()) ? "-Y" : "-N");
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

private void executeGetCommand(Commandline commandLine) {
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

private void addOptionalPrefixedArgument(Commandline commandLine,
                                         String prefix,
                                         String value) {
    if (value != null) {
        addArgument(commandLine, prefix + value);
    }
}

private void addArgument(Commandline commandLine, String value) {
    commandLine.createArgument().setValue(value);
}

private BuildException createExecutionException(Commandline commandLine,
                                                Exception exception) {
    String message = "Failed executing: " + commandLine.toString()
        + ". Exception: " + exception.getMessage();
    return new BuildException(message, getLocation());
}

private void deleteFile(File file) {
    if (file != null) {
        file.delete();
    }
}