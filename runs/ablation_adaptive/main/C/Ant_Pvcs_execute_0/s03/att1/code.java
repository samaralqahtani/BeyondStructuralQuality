public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = setupCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();
        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        int result = executeCommand(commandLine, tmp);
        validateExecutionResult(result, commandLine);

        validateTempFileExistence(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);

        massagePCLI(tmp, tmp2);

        commandLine = setupGetCommandLine(commandLine, tmp2);
        log("Getting files", Project.MSG_INFO);
        result = runCmd(commandLine,
            new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
        validateExecutionResult(result, commandLine);

    } catch (FileNotFoundException | IOException | ParseException e) {
        String msg = "Failed executing: " + commandLine.toString()
            + ". Exception: " + e.getMessage();
        throw new BuildException(msg, getLocation());
    } finally {
        if (tmp != null) {
            tmp.delete();
        }
        if (tmp2 != null) {
            tmp2.delete();
        }
    }
}

private void validateRepository() {
    if (repository == null || repository.trim().isEmpty()) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline setupCommandLine() {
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

    setupPvcsProject(commandLine);

    return commandLine;
}

private void setupPvcsProject(Commandline commandLine) {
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
                throw new BuildException("name is a required attribute "
                    + "of pvcsproject");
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
        result = runCmd(commandLine,
            new PumpStreamHandler(fos,
                new LogOutputStream(this,
                    Project.MSG_WARN)));
    } catch (IOException e) {
        throw new FileNotFoundException(e.getMessage());
    }
    return result;
}

private void validateExecutionResult(int result, Commandline commandLine) {
    if (Execute.isFailure(result) && !ignorerc) {
        String msg = "Failed executing: " + commandLine.toString();
        throw new BuildException(msg, getLocation());
    }
}

private void validateTempFileExistence(File tmp) {
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs "
            + "failed. No output generated from executing PVCS "
            + "commandline interface \"pcli\" and \"get\"");
    }
}

private Commandline setupGetCommandLine(Commandline commandLine, File tmp2) {
    commandLine.clearArgs();
    commandLine.setExecutable(getExecutable(GET_EXE));

    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }

    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }

    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G"
            + getPromotiongroup());
    } else {
        if (getLabel() != null) {
            commandLine.createArgument().setValue("-v" + getLabel());
        } else {
            if (getRevision() != null) {
                commandLine.createArgument().setValue("-r"
                    + getRevision());
            }
        }
    }

    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }

    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    return commandLine;
}