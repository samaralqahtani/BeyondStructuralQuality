public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();
    
    Commandline commandLine = buildLvfCommandLine();
    File[] tempFiles = executeLvfCommand(commandLine);
    File tmp = tempFiles[0];
    File tmp2 = tempFiles[1];
    
    try {
        try {
            createFolders(tmp);
            massagePCLI(tmp, tmp2);
        } catch (IOException e) {
            String msg = "Failed processing PVCS output. Exception: " + e.getMessage();
            throw new BuildException(msg, getLocation());
        } catch (ParseException e) {
            String msg = "Failed parsing PVCS output. Exception: " + e.getMessage();
            throw new BuildException(msg, getLocation());
        }
        
        Commandline getCommandLine = buildGetCommandLine(tmp2);
        executeGetCommand(getCommandLine);
    } finally {
        cleanupTempFiles(tmp, tmp2);
    }
}

private void validateRepository() throws BuildException {
    if (repository == null || repository.trim().equals("")) {
        throw new BuildException("Required argument repository not specified");
    }
}

private Commandline buildLvfCommandLine() {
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
    
    addProjectArguments(commandLine);
    
    return commandLine;
}

private void addProjectArguments(Commandline commandLine) throws BuildException {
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

private File[] executeLvfCommand(Commandline commandLine) throws BuildException {
    File tmp = null;
    File tmp2 = null;
    
    try {
        Random rand = new Random(System.currentTimeMillis());
        tmp = new File("pvcs_ant_" + rand.nextLong() + ".log");
        FileOutputStream fos = new FileOutputStream(tmp);
        tmp2 = new File("pvcs_ant_" + rand.nextLong() + ".log");
        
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
        } finally {
            FileUtils.close(fos);
        }
        
        if (!tmp.exists()) {
            throw new BuildException("Communication between ant and pvcs "
                + "failed. No output generated from executing PVCS "
                + "commandline interface \"pcli\" and \"get\"");
        }
        
        return new File[]{tmp, tmp2};
    } catch (FileNotFoundException e) {
        String msg = "Failed executing: " + commandLine.toString()
            + ". Exception: " + e.getMessage();
        throw new BuildException(msg, getLocation());
    } catch (IOException e) {
        String msg = "Failed executing: " + commandLine.toString()
            + ". Exception: " + e.getMessage();
        throw new BuildException(msg, getLocation());
    }
}

private Commandline buildGetCommandLine(File tmp2) {
    Commandline commandLine = new Commandline();
    commandLine.setExecutable(getExecutable(GET_EXE));
    
    addConfigArgument(commandLine);
    addForceArgument(commandLine);
    addVersionArgument(commandLine);
    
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

private void addVersionArgument(Commandline commandLine) {
    if (getPromotiongroup() != null) {
        commandLine.createArgument().setValue("-G" + getPromotiongroup());
    } else if (getLabel() != null) {
        commandLine.createArgument().setValue("-v" + getLabel());
    } else if (getRevision() != null) {
        commandLine.createArgument().setValue("-r" + getRevision());
    }
}

private void executeGetCommand(Commandline commandLine) throws BuildException {
    log("Creating folders", Project.MSG_INFO);
    log("Getting files", Project.MSG_INFO);
    log("Executing " + commandLine.toString(), Project.MSG_VERBOSE);
    
    try {
        int result = runCmd(commandLine,
            new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
            
        if (result != 0 && !ignorerc) {
            String msg = "Failed executing: " + commandLine.toString()
                + ". Return code was " + result;
            throw new BuildException(msg, getLocation());
        }
    } catch (BuildException e) {
        throw e;
    } catch (Exception e) {
        String msg = "Failed executing: " + commandLine.toString()
            + ". Exception: " + e.getMessage();
        throw new BuildException(msg, getLocation());
    }
}

private void cleanupTempFiles(File tmp, File tmp2) {
    if (tmp != null) {
        tmp.delete();
    }
    if (tmp2 != null) {
        tmp2.delete();
    }
}