public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector locals = new VectorSet(targets);
    
    try {
        executeInternal(locals);
    } finally {
        cleanupResources(savedDir, savedAntFile);
    }
}

private void executeInternal(Vector locals) throws BuildException {
    getNewProject();
    setupBaseDirectory();
    initializeProject();
    overrideProperties();
    resolveAntFile();
    
    logExecutionDetails(locals);
    validateSelfInvocation(locals);
    configureNewProject();
    setupDefaultTargets(locals);
    validateCircularDependencies(locals);
    addReferences();
    executeTargets(locals);
}

private void setupBaseDirectory() {
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }

    if (dir != null) {
        if (!useNativeBasedir) {
            newProject.setBaseDir(dir);
            if (savedDir != null) {
                // has been set explicitly
                newProject.setInheritedProperty(MagicNames.PROJECT_BASEDIR,
                                                dir.getAbsolutePath());
            }
        }
    } else {
        dir = getProject().getBaseDir();
    }
}

private void resolveAntFile() {
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }

    File file = FILE_UTILS.resolveFile(dir, antFile);
    antFile = file.getAbsolutePath();
    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
}

private void logExecutionDetails(Vector locals) {
    log("calling target(s) "
        + ((locals.size() > 0) ? locals.toString() : "[default]")
        + " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateSelfInvocation(Vector locals) throws BuildException {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
    File file = new File(antFile);
    
    // Are we trying to call the target in which we are defined (or
    // the build file if this is a top level task)?
    if (thisAntFile != null
        && file.equals(getProject().resolveFile(thisAntFile))
        && getOwningTarget() != null) {

        if (getOwningTarget().getName().equals("")) {
            if (getTaskName().equals("antcall")) {
                throw new BuildException("antcall must not be used at"
                                         + " the top level.");
            }
            throw new BuildException(getTaskName() + " task at the"
                        + " top level must not invoke"
                        + " its own build file.");
        }
    }
}

private void configureNewProject() throws BuildException {
    try {
        ProjectHelper.configureProject(newProject, new File(antFile));
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(
            ex, getLocation());
    }
}

private void setupDefaultTargets(Vector locals) {
    if (locals.size() == 0) {
        String defaultTarget = newProject.getDefaultTarget();
        if (defaultTarget != null) {
            locals.add(defaultTarget);
        }
    }
}

private void validateCircularDependencies(Vector locals) throws BuildException {
    if (newProject.getProperty(MagicNames.ANT_FILE)
        .equals(getProject().getProperty(MagicNames.ANT_FILE))
        && getOwningTarget() != null) {

        String owningTargetName = getOwningTarget().getName();

        if (locals.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling "
                                     + "its own parent target.");
        }
        
        validateTargetDependencies(locals, owningTargetName);
    }
}

private void validateTargetDependencies(Vector locals, String owningTargetName) throws BuildException {
    boolean circular = false;
    for (Iterator it = locals.iterator(); !circular && it.hasNext();) {
        Target other = (Target) (getProject().getTargets().get(it.next()));
        circular |= (other != null && other.dependsOn(owningTargetName));
    }
    
    if (circular) {
        throw new BuildException(getTaskName()
                                 + " task calling a target"
                                 + " that depends on"
                                 + " its parent target \'"
                                 + owningTargetName
                                 + "\'.");
    }
}

private void executeTargets(Vector locals) throws BuildException {
    if (locals.size() > 0 && !(locals.size() == 1 && "".equals(locals.get(0)))) {
        BuildException be = null;
        try {
            log("Entering " + antFile + "...", Project.MSG_VERBOSE);
            newProject.fireSubBuildStarted();
            newProject.executeTargets(locals);
        } catch (BuildException ex) {
            be = ProjectHelper.addLocationToBuildException(ex, getLocation());
            throw be;
        } finally {
            log("Exiting " + antFile + ".", Project.MSG_VERBOSE);
            newProject.fireSubBuildFinished(be);
        }
    }
}

private void cleanupResources(File savedDir, String savedAntFile) {
    // help the gc
    newProject = null;
    Enumeration e = properties.elements();
    while (e.hasMoreElements()) {
        Property p = (Property) e.nextElement();
        p.setProject(null);
    }

    if (output != null && out != null) {
        try {
            out.close();
        } catch (final Exception ex) {
            //ignore
        }
    }
    
    dir = savedDir;
    antFile = savedAntFile;
}