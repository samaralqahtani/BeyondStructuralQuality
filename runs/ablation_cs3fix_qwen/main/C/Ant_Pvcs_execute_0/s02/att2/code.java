public void execute() throws org.apache.tools.ant.BuildException {
    validateRequiredArguments();
    
    File tmp = null;
    File tmp2 = null;
    
    try {
        // Execute PCLI command to list versioned files
        Commandline pcliCommandLine = buildPcliCommandLine();
        tmp = executePcliCommand(pcliCommandLine);
        
        // Process the output and create folders
        log("Creating folders", Project.MSG_INFO);
        try {
            createFolders(tmp);
        } catch (IOException e) {
            throw new BuildException("Failed creating folders: " + e.getMessage(), getLocation());
        } catch (ParseException e) {
            throw new BuildException("Failed parsing PVCS output: " + e.getMessage(), getLocation());
        }
        
        // Transform PCLI output for GET command
        tmp2 = transformPcliOutput(tmp);
        
        // Execute GET command to retrieve files
        Commandline getCommandLine = buildGetCommandLine(tmp2);
        executeGetCommand(getCommandLine);
        
    } catch (IOException e) {
        throw new BuildException("IO error during execution: " + e.getMessage(), getLocation());
    } finally {
        cleanupTemporaryFiles(tmp, tmp2);
    }
}

private void validateRequiredArguments() throws BuildException {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline buildPcliCommandLine() {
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
    
    // default pvcs project is "/"
    if (getPvcsproject() == null && getPvcsprojects().isEmpty()) {
        pvcsProject = "/";
    }
    
    if (getPvcsproject() != null) {
        commandLine.createArgument().setValue(getPvcsproject());
    }
    
    addPvcsProjectsToCommandLine(commandLine);
    
    return commandLine;
}

private void addPvcsProjectsToCommandLine(Commandline commandLine) throws BuildException {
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

private File executePcliCommand(Commandline commandLine) throws BuildException {
    Random rand = new Random(System.currentTimeMillis());
    File tmp = new File("pvcs_ant_" + rand.nextLong() + ".log");
    
    FileOutputStream fos = null;
    try {
        fos = new FileOutputStream(tmp);
        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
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
    } catch (IOException e) {
        throw new BuildException("Failed executing PCLI command: " + e.getMessage(), getLocation());
    } finally {
        if (fos != null) {
            FileUtils.close(fos);
        }
    }
    
    return tmp;
}

private File transformPcliOutput(File tmp) throws BuildException {
    Random rand = new Random(System.currentTimeMillis());
    File tmp2 = new File("pvcs_ant_" + rand.nextLong() + ".log");
    try {
        massagePCLI(tmp, tmp2);
    } catch (IOException e) {
        throw new BuildException("Failed transforming PVCS output: " + e.getMessage(), getLocation());
    }
    return tmp2;
}

private Commandline buildGetCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));
    
    addConfigArgument(commandLine);
    addForceArgument(commandLine);
    addVersionControlArguments(commandLine);
    
    if (updateOnly) {
        commandLine.createArgument().setValue("-U");
    }
    
    commandLine.createArgument().setValue("@" + tmp2.getAbsolutePath());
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

private void executeGetCommand(Commandline commandLine) throws BuildException {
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

private void cleanupTemporaryFiles(File tmp, File tmp2) {
    if (tmp != null) {
        tmp.delete();
    }
    if (tmp2 != null) {
        tmp2.delete();
    }
}