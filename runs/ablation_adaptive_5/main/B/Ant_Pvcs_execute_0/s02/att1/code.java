public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = createPcliCommand();
    File tmp = null;
    File tmp2 = null;

    try {
        Random random = new Random(System.currentTimeMillis());
        tmp = createTemporaryFileReference(random);
        tmp2 = createTemporaryFileReference(random);

        executePcli(commandLine, tmp);
        verifyPcliOutput(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);
        massagePCLI(tmp, tmp2);

        configureGetCommand(commandLine, tmp2);
        executeGet(commandLine);
    } catch (IOException e) {
        throw createExecutionException(commandLine, e);
    } catch (ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        deleteTemporaryFile(tmp);
        deleteTemporaryFile(tmp2);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().length() == 0) {
        throw new BuildException(
            "Required argument repository not specified");
    }
}

private Commandline createPcliCommand() {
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

private File createTemporaryFileReference(Random random) {
    return new File("pvcs_ant_" + random.nextLong() + ".log");
}

private void executePcli(Commandline commandLine, File output)
        throws IOException {
    FileOutputStream outputStream = new FileOutputStream(output);

    log(commandLine.describeCommand(), Project.MSG_VERBOSE);

    int result;
    try {
        result = runCmd(
            commandLine,
            new PumpStreamHandler(
                outputStream,
                new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(outputStream);
    }

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine.toString(),
            getLocation());
    }
}

private void verifyPcliOutput(File output) {
    if (!output.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
            + "No output generated from executing PVCS commandline "
            + "interface \"pcli\" and \"get\"");
    }
}

private void configureGetCommand(Commandline commandLine, File input) {
    commandLine.clearArgs();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addConfigArgument(commandLine);
    addOverwriteArgument(commandLine);
    addVersionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + input.getAbsolutePath());
}

private void addConfigArgument(Commandline commandLine) {
    String configName = getConfig();
    if (configName != null && configName.length() > 0) {
        addArgument(commandLine, "-c" + configName);
    }
}

private void addOverwriteArgument(Commandline commandLine) {
    if ("yes".equals(getForce())) {
        addArgument(commandLine, "-Y");
    } else {
        addArgument(commandLine, "-N");
    }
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

private void executeGet(Commandline commandLine) {
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);

    int result = runCmd(
        commandLine,
        new LogStreamHandler(
            this, Project.MSG_INFO, Project.MSG_WARN));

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

private BuildException createExecutionException(
        Commandline commandLine, Exception exception) {
    String message = "Failed executing: " + commandLine.toString()
        + ". Exception: " + exception.getMessage();
    return new BuildException(message, getLocation());
}

private void deleteTemporaryFile(File file) {
    if (file != null) {
        file.delete();
    }
}