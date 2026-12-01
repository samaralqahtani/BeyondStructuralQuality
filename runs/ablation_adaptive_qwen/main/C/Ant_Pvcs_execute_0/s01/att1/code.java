public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();
    
    File tmp = null;
    File tmp2 = null;
    
    try {
        // Execute PCLI command to list versioned files
        Object[] pcliResult = executePCLICommand();
        tmp = (File) pcliResult[0];
        tmp2 = (File) pcliResult[1];
        
        // Process the output and create folders
        processPCLIOutput(tmp, tmp2);
        
        // Execute GET command to retrieve files
        executeGETCommand(tmp2);
        
    } catch (FileNotFoundException e) {
        handleException(e, "FileNotFoundException");
    } catch (IOException e) {
        handleException(e, "IOException");
    } catch (ParseException e) {
        handleException(e, "ParseException");
    } finally {
        cleanupTempFiles(tmp, tmp2);
    }
}

private void validateRepository() throws BuildException {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Object[] executePCLICommand() throws IOException, BuildException {
    Commandline commandLine = buildPCLICommandLine();
    File[] tempFiles = createTempFiles();
    File tmp = tempFiles[0];
    File tmp2 = tempFiles[1];
    
    executePCLI(commandLine, tmp);
    
    return new Object[]{tmp, tmp2};
}

private Commandline buildPCLICommandLine() throws BuildException {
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
    
    // Set default pvcs project if needed
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }
    
    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }
    
    if (!getPvcsprojects().isEmpty()) {
        addProjectArguments(commandLine);
    }
    
    return commandLine;
}

private void addProjectArguments(Commandline commandLine) throws BuildException {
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

private File[] createTempFiles() {
    Random rand = new Random(System.currentTimeMillis());
    File tmp = new File("pvcs_ant_" + rand.nextLong() + ".log");
    File tmp2 = new File("pvcs_ant_" + rand.nextLong() + ".log");
    return new File[]{tmp, tmp2};
}

private void executePCLI(Commandline commandLine, File tmp) throws IOException, BuildException {
    FileOutputStream fos = new FileOutputStream(tmp);
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    
    try {
        int result = runCmd(commandLine,
                          new PumpStreamHandler(fos,
                              new LogOutputStream(this,
                                                  Project.MSG_WARN)));
                                                  
        if (Execute.isFailure(result) && !ignorerc) {
            String msg = "Failed executing: " + commandLine.toString();
            throw new BuildException(msg, getLocation());
        }
        
        if (!tmp.exists()) {
            throw new BuildException("Communication between ant and pvcs "
                + "failed. No output generated from executing PVCS "
                + "commandline interface \"pcli\" and \"get\"");
        }
    } finally {
        FileUtils.close(fos);
    }
}

private void processPCLIOutput(File tmp, File tmp2) throws IOException, ParseException, BuildException {
    log("Creating folders", Project.MSG_INFO);
    createFolders(tmp);
    
    // Massage PCLI lvf output transforming '\' to '/' so get command works appropriately
    massagePCLI(tmp, tmp2);
}

private void executeGETCommand(File tmp2) throws BuildException {
    Commandline commandLine = buildGETCommandLine(tmp2);
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    
    int result = runCmd(commandLine,
        new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
        
    if (result != 0 && !ignorerc) {
        String msg = "Failed executing: " + commandLine.toString()
            + ". Return code was " + result;
        throw new BuildException(msg, getLocation());
    }
}

private Commandline buildGETCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));
    
    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }
    
    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }
    
    addVersionArguments(commandLine);
    
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
    
    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    
    return commandLine;
}

private void addVersionArguments(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        commandLine.createArgument().setValue("-v" + getLabel());
    } else if (getRevision() != null) {
        commandLine.createArgument().setValue("-r" + getRevision());
    }
}

private void handleException(Exception e, String exceptionType) throws BuildException {
    Commandline dummyCommand = new Commandline();
    String msg = "Failed executing: " + dummyCommand.toString()
        + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void cleanupTempFiles(File tmp, File tmp2) {
    if (tmp != null) {
        tmp.delete();
    }
    if (tmp2 != null) {
        tmp2.delete();
    }
}