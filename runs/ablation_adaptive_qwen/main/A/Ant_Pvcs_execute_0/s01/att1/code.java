public void execute() throws org.apache.tools.ant.BuildException {
    validateRequiredArguments();
    
    File tmp = null;
    File tmp2 = null;
    
    try {
        // Execute PCLI command to list versioned files
        tmp = executeListVersionedFiles();
        
        // Create folders and massage PCLI output
        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);
        
        tmp2 = massagePCLIOutput(tmp);
        
        // Execute GET command to retrieve files
        log("Getting files", Project.MSG_INFO);
        executeGetCommand(tmp2);
        
    } catch (FileNotFoundException e) {
        handleExecutionException(e, "list versioned files");
    } catch (IOException e) {
        handleExecutionException(e, "I/O operation");
    } catch (ParseException e) {
        handleExecutionException(e, "parse operation");
    } finally {
        cleanupTemporaryFiles(tmp, tmp2);
    }
}

private void validateRequiredArguments() throws BuildException {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private File executeListVersionedFiles() throws IOException {
    Commandline commandLine = buildListVersionedFilesCommandLine();
    log(commandLine.describeCommand(), Project.MSG_VERBOSE);
    
    File tmp = createTemporaryFile("pvcs_ant_lvf_");
    FileOutputStream fos = new FileOutputStream(tmp);
    
    try {
        int result = runCmd(commandLine, new PumpStreamHandler(fos, 
            new LogOutputStream(this, Project.MSG_WARN)));
            
        if (Execute.isFailure(result) && !ignorerc) {
            String msg = "Failed executing: " + commandLine.toString();
            throw new BuildException(msg, getLocation());
        }
        
        if (!tmp.exists()) {
            throw new BuildException("Communication between ant and pvcs failed. "
                + "No output generated from executing PVCS commandline interface");
        }
        
        return tmp;
    } finally {
        FileUtils.close(fos);
    }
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
    
    // Set default pvcs project if none specified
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

private File massagePCLIOutput(File sourceFile) throws IOException, ParseException {
    File targetFile = createTemporaryFile("pvcs_ant_get_");
    massagePCLI(sourceFile, targetFile);
    return targetFile;
}

private void executeGetCommand(File inputFile) throws IOException {
    Commandline commandLine = buildGetCommandLine(inputFile);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    
    int result = runCmd(commandLine, new LogStreamHandler(this, 
        Project.MSG_INFO, Project.MSG_WARN));
        
    if (result != 0 && !ignorerc) {
        String msg = "Failed executing: " + commandLine.toString() 
            + ". Return code was " + result;
        throw new BuildException(msg, getLocation());
    }
}

private Commandline buildGetCommandLine(File inputFile) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));
    
    // Add configuration argument
    if (getConfig() != null && getConfig().length() > 0) {
        commandLine.createArgument().setValue("-c" + getConfig());
    }
    
    // Add force argument
    commandLine.createArgument().setValue(getForce() != null && getForce().equals("yes") ? "-Y" : "-N");
    
    // Add version control arguments
    addVersionControlArguments(commandLine);
    
    // Add update only argument
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
    
    commandLine.createArgument().setValue("@" + inputFile.getAbsolutePath());
    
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

private File createTemporaryFile(String prefix) {
    Random rand = new Random(System.currentTimeMillis());
    return new File(prefix + rand.nextLong() + ".log");
}

private void handleExecutionException(Exception e, String operation) {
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