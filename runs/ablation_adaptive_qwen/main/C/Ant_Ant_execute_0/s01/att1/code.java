public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector locals = new VectorSet(targets);
    
    try {
        prepareExecution();
        
        File file = resolveBuildFile();
        validateNoSelfInvocation(file);
        
        configureNewProject(file);
        
        if (locals.isEmpty()) {
            addDefaultTarget(locals);
        }
        
        validateNoCircularDependencies(locals);
        addReferences();
        
        executeTargets(locals, file);
    } finally {
        cleanupExecution(savedDir, savedAntFile);
    }
}

private void prepareExecution() {
    getNewProject();
    
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }
    
    initializeProject();
    setupBaseDirectory();
    overrideProperties();
}

private void setupBaseDirectory() {
    if (dir != null) {
        if (!useNativeBasedir) {
            newProject.setBaseDir(dir);
            if (dir != null) {
                newProject.setInheritedProperty(MagicNames.PROJECT_BASEDIR,
                                              dir.getAbsolutePath());
            }
        }
    } else {
        dir = getProject().getBaseDir();
    }
}

private File resolveBuildFile() {
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }
    
    File file = FILE_UTILS.resolveFile(dir, antFile);
    antFile = file.getAbsolutePath();
    return file;
}

private void validateNoSelfInvocation(File file) {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
    
    if (thisAntFile != null 
        && file.equals(getProject().resolveFile(thisAntFile)) 
        && getOwningTarget() != null) {
        
        if (getOwningTarget().getName().equals("")) {
            if (getTaskName().equals("antcall")) {
                throw new BuildException("antcall must not be used at the top level.");
            }
            throw new BuildException(getTaskName() + " task at the top level must not invoke its own build file.");
        }
    }
}

private void configureNewProject(File file) {
    log("calling target(s) "
        + (targets.size() > 0 ? targets.toString() : "[default]")
        + " in build file " + antFile, Project.MSG_VERBOSE);
    
    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
    
    try {
        ProjectHelper.configureProject(newProject, file);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTarget(Vector locals) {
    String defaultTarget = newProject.getDefaultTarget();
    if (defaultTarget != null) {
        locals.add(defaultTarget);
    }
}

private void validateNoCircularDependencies(Vector locals) {
    if (isSameBuildFile() && getOwningTarget() != null) {
        String owningTargetName = getOwningTarget().getName();
        
        if (locals.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling its own parent target.");
        }
        
        checkForDependencyOnParent(locals, owningTargetName);
    }
}

private boolean isSameBuildFile() {
    return newProject.getProperty(MagicNames.ANT_FILE)
           .equals(getProject().getProperty(MagicNames.ANT_FILE));
}

private void checkForDependencyOnParent(Vector locals, String owningTargetName) {
    for (Iterator it = locals.iterator(); it.hasNext();) {
        Target other = (Target) (getProject().getTargets().get(it.next()));
        if (other != null && other.dependsOn(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling a target that depends on its parent target '" + owningTargetName + "'.");
        }
    }
}

private void executeTargets(Vector locals, File file) {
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

private void cleanupExecution(File savedDir, String savedAntFile) {
    newProject = null;
    
    for (Enumeration e = properties.elements(); e.hasMoreElements();) {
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