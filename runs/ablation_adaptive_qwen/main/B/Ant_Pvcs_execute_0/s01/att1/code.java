public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();
    
    File tmp = null;
    File tmp2 = null;
    try {
        // Execute PCLI command to list versioned files
        File[] tempFiles = createTempFiles();
        tmp = tempFiles[0];
        tmp2 = tempFiles[1];
        
        int result = executePCLICommand(tmp);
        
        validatePCLIExecution(result, tmp);
        createFolders(tmp);
        massagePCLI(tmp, tmp2);
        
        // Execute GET command to retrieve files
        result = executeGETCommand(tmp2);
        validateGETExecution(result);
        
    } catch (FileNotFoundException e) {
        handleException("Failed executing PVCS command", e);
    } catch (IOException e) {
        handleException("Failed executing PVCS command", e);
    } catch (ParseException e) {
        handleException("Failed executing PVCS command", e);
    } finally {
        cleanupTempFiles(tmp, tmp2);
    }
}

private void validateRepository() throws BuildException {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private File[] createTempFiles() {
    Random rand = new Random(System.currentTimeMillis());
    File tmp = new File("pvcs_ant_" + rand.nextLong() + ".log");
    File tmp2 = new File("pvcs_ant_" + rand.nextLong() + ".log");
    return new File[]{tmp, tmp2};
}

private int executePCLICommand(File tmp) throws IOException {
    Commandline commandLine = buildPCLICommandLine();
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    
    FileOutputStream fos = new FileOutputStream(tmp);
    try {
        return runCmd(commandLine, new PumpStreamHandler(fos, 
            new LogOutputStream(this, Project.MSG_WARN)));
    } finally {
        FileUtils.close(fos);
    }
}

private Commandline buildPCLICommandLine() {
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
            throw new BuildException("name is a required attribute of pvcsproject");
        }
        commandLine.createArgument().setValue(projectName);
    }
}

private void validatePCLIExecution(int result, File tmp) throws BuildException {
    if (Execute.isFailure(result) && !ignorerc) {
        throw new BuildException("Failed executing: " + buildPCLICommandLine().toString(), 
            getLocation());
    }
    
    if (!tmp.exists()) {
        throw new BuildException("Communication between ant and pvcs failed. " +
            "No output generated from executing PVCS commandline interface \"pcli\" and \"get\"");
    }
}

private int executeGETCommand(File tmp2) throws BuildException {
    Commandline commandLine = buildGETCommandLine();
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    
    return runCmd(commandLine, new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
}

private Commandline buildGETCommandLine() {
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
    
    addVersionControlArguments(commandLine);
    
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
    
    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
    return commandLine;
}

private void addVersionControlArguments(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        commandLine.createArgument().setValue("-v" + getLabel());
    } else if (getRevision() != null) {
        commandLine.createArgument().setValue("-r" + getRevision());
    }
}

private void validateGETExecution(int result) throws BuildException {
    if (result != 0 && !ignorerc) {
        String msg = "Failed executing GET command. Return code was " + result;
        throw new BuildException(msg, getLocation());
    }
}

private void handleException(String message, Exception e) throws BuildException {
    throw new BuildException(message + ". Exception: " + e.getMessage(), getLocation());
}

private void cleanupTempFiles(File tmp, File tmp2) {
    if (tmp != null) {
        tmp.delete();
    }
    if (tmp2 != null) {
        tmp2.delete();
    }
}