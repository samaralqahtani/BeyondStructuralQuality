public void execute() throws org.apache.tools.ant.BuildException {
    validateRequiredParameters();
    
    File tmpFile = null;
    File tmpFile2 = null;
    
    try {
        // Execute PCLI listversionedfiles command
        tmpFile = executeListVersionedFiles();
        
        // Process the output and create folders
        processListVersionedFilesOutput(tmpFile, tmpFile2 = createTempFile());
        
        // Execute GET command
        executeGetCommand(tmpFile2);
        
    } catch (Exception e) {
        handleExecutionException(e, "execute");
    } finally {
        cleanupTemporaryFiles(tmpFile, tmpFile2);
    }
}

private void validateRequiredParameters() throws BuildException {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private File executeListVersionedFiles() throws IOException {
    Commandline commandLine = buildListVersionedFilesCommandLine();
    File tmpFile = createTempFile();
    
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    
    try (FileOutputStream fos = new FileOutputStream(tmpFile)) {
        int result = runCmd(commandLine, new PumpStreamHandler(fos, 
            new LogOutputStream(this, Project.MSG_WARN)));
            
        if (Execute.isFailure(result) && !ignorerc) {
            throw new BuildException("Failed executing: " + commandLine.toString(), 
                getLocation());
        }
        
        if (!tmpFile.exists()) {
            throw new BuildException("Communication between ant and pvcs failed. " +
                "No output generated from executing PVCS commandline interface");
        }
    }
    
    return tmpFile;
}

private Commandline buildListVersionedFilesCommandLine() {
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
    
    addProjectArguments(commandLine);
    
    return commandLine;
}

private void addProjectArguments(Commandline commandLine) {
    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }
    
    if (!getPvcsprojects().isEmpty()) {
        Enumeration e = getPvcsprojects().elements();
        while (e.hasMoreElements()) {
            PvcsProject project = (PvcsProject) e.nextElement();
            String projectName = project.getName();
            
            if (projectName == null || projectName.trim().equals("")) {
                throw new BuildException("name is a required attribute of pvcsproject");
            }
            
            commandLine.createArgument().setValue(projectName);
        }
    }
}

private void processListVersionedFilesOutput(File inputFile, File outputFile) 
        throws IOException, ParseException {
    log("Creating folders", Project.MSG_INFO);
    createFolders(inputFile);
    
    log("Massaging PCLI output", Project.MSG_INFO);
    massagePCLI(inputFile, outputFile);
}

private void executeGetCommand(File fileList) throws IOException {
    Commandline commandLine = buildGetCommandLine(fileList);
    
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    
    int result = runCmd(commandLine, new LogStreamHandler(this, 
        Project.MSG_INFO, Project.MSG_WARN));
        
    if (result != 0 && !ignorerc) {
        throw new BuildException("Failed executing: " + commandLine.toString() + 
            ". Return code was " + result, getLocation());
    }
}

private Commandline buildGetCommandLine(File fileList) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));
    
    addConfigArgument(commandLine);
    addForceArgument(commandLine);
    addVersionControlArguments(commandLine);
    
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
    
    commandLine.createArgument().setValue("@" + fileList.getAbsolutePath());
    
    return commandLine;
}

private void addConfigArgument(Commandline commandLine) {
    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }
}

private void addForceArgument(Commandline commandLine) {
    if (getForce() != null && getForce().equals("yes")) {
        commandLine.createArgument().setValue("-Y");
    } else {
        commandLine.createArgument().setValue("-N");
    }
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

private File createTempFile() {
    Random rand = new Random(System.currentTimeMillis());
    return new File("pvcs_ant_" + rand.nextLong() + ".log");
}

private void handleExecutionException(Exception e, String operation) throws BuildException {
    String msg = "Failed executing " + operation + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

private void cleanupTemporaryFiles(File... files) {
    for (File file : files) {
        if (file != null) {
            file.delete();
        }
    }
}