public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = createPcliCommand();
    File outputFile = null;
    File getFile = null;

    try {
        Random random = new Random(System.currentTimeMillis());
        outputFile = createTemporaryFileReference(random);
        getFile = createTemporaryFileReference(random);

        executePcli(commandLine, outputFile);
        processPcliOutput(outputFile, getFile);

        commandLine = createGetCommand(getFile);
        executeGet(commandLine);
    } catch (FileNotFoundException e) {
        throw createExecutionException(commandLine, e);
    } catch (IOException e) {
        throw createExecutionException(commandLine, e);
    } catch (ParseException e) {
        throw createExecutionException(commandLine, e);
    } finally {
        delete(outputFile);
        delete(getFile);
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().length() == 0) {
        throw new BuildException("Required argument repository not specified");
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

    addProjectArguments(commandLine);
    return commandLine;
}

private void addProjectArguments(Commandline commandLine) {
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

private void executePcli(Commandline commandLine, File outputFile)
        throws IOException {
    FileOutputStream output = new FileOutputStream(outputFile);

    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    try {
        int result = runCmd(
            commandLine,
            new PumpStreamHandler(
                output,
                new LogOutputStream(this, Project.MSG_WARN)));

        if (Execute.isFailure(result) && !ignorerc) {
            throw new BuildException(
                "Failed executing: " + commandLine.toString(),
                getLocation());
        }
    } finally {
        FileUtils.close(output);
    }

    if (!outputFile.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
            + "No output generated from executing PVCS commandline "
            + "interface \"pcli\" and \"get\"");
    }
}

private void processPcliOutput(File outputFile, File getFile)
        throws IOException, ParseException {
    log("Creating folders", Project.MSG_INFO);
    createFolders(outputFile);
    massagePCLI(outputFile, getFile);
}

private Commandline createGetCommand(File getFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addConfigArgument(commandLine);
    addOverwriteArgument(commandLine);
    addVersionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + getFile.getAbsolutePath());
    return commandLine;
}

private void addConfigArgument(Commandline commandLine) {
    String configFile = getConfig();
    if (configFile != null && configFile.length() > 0) {
        addArgument(commandLine, "-c" + configFile);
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

private BuildException createExecutionException(
        Commandline commandLine, Exception exception) {
    String message = "Failed executing: " + commandLine.toString()
        + ". Exception: " + exception.getMessage();
    return new BuildException(message, getLocation());
}

private void delete(File file) {
    if (file != null) {
        file.delete();
    }
}