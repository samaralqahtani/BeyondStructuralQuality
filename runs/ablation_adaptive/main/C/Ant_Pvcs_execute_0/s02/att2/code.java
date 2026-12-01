public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = createCommandLine();

    File tmp = null;
    File tmp2 = null;
    FileOutputStream fos = null;
    try {
        tmp = createTempFile();
        fos = new FileOutputStream(tmp);
        tmp2 = createTempFile();
        executeCommand(commandLine, fos, tmp);

        createFolders(tmp);
        massagePCLI(tmp, tmp2);
        executeGetCommand(commandLine, tmp2);

    } catch (FileNotFoundException e) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage(), getLocation());
    } catch (IOException e) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage(), getLocation());
    } catch (ParseException e) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Exception: " + e.getMessage(), getLocation());
    } finally {
        FileUtils.close(fos);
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

private Commandline createCommandLine() {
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

    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }

    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }
    addPvcsProjectsToCommandLine(commandLine);

    return commandLine;
}

private void addPvcsProjectsToCommandLine(Commandline commandLine) {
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

private void executeCommand(Commandline commandLine, FileOutputStream fos, File tmp) throws IOException {
    int result;
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    result = runCmd(commandLine, new PumpStreamHandler(fos, new LogOutputStream(this, Project.MSG_WARN)));

    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString(), getLocation());
    }

    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private void executeGetCommand(Commandline commandLine, File tmp2) {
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

    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }

    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    int result = runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + ". Return code was " + result, getLocation());
    }
}