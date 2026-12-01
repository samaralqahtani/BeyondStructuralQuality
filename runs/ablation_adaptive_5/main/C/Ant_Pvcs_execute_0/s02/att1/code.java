public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = createPcliCommandLine();
    File outputFile = null;
    File getFile = null;

    try {
        Random random = new Random(System.currentTimeMillis());
        outputFile = createTemporaryFile(random);
        FileOutputStream output = new FileOutputStream(outputFile);
        getFile = createTemporaryFile(random);

        int result = runPcli(commandLine, output);
        checkPcliResult(commandLine, result);
        checkPcliOutput(outputFile);

        log("Creating folders", Project.MSG_INFO);
        createFolders(outputFile);
        massagePCLI(outputFile, getFile);

        commandLine = createGetCommandLine(getFile);
        runGet(commandLine);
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

private Commandline createPcliCommandLine() {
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

private File createTemporaryFile(Random random) {
    return new File("pvcs_ant_" + random.nextLong() + ".log");
}

private int runPcli(Commandline commandLine, FileOutputStream output)
        throws IOException {
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);

    try {
        return runCmd(
            commandLine,
            new PumpStreamHandler(
                output,
                new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(output);
    }
}

private void checkPcliResult(Commandline commandLine, int result) {
    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException(
            "Failed executing: " + commandLine.toString(),
            getLocation());
    }
}

private void checkPcliOutput(File outputFile) {
    if (!outputFile.exists()) {
        throw new BuildException(
            "Communication between ant and pvcs failed. "
            + "No output generated from executing PVCS commandline "
            + "interface \"pcli\" and \"get\"");
    }
}

private Commandline createGetCommandLine(File getFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));

    addConfigArgument(commandLine);
    addForceArgument(commandLine);
    addVersionArgument(commandLine);

    if (updateOnly) {
        addArgument(commandLine, "-U");
    }

    addArgument(commandLine, "@" + getFile.getAbsolutePath());
    return commandLine;
}

private void addConfigArgument(Commandline commandLine) {
    if (getConfig() != null && getConfig().length() > 0) {
        addArgument(commandLine, "-c" + getConfig());
    }
}

private void addForceArgument(Commandline commandLine) {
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

private void runGet(Commandline commandLine) {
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