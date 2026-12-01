public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector locals = new VectorSet(targets);
    
    try {
        prepareNewProject();
        configureBaseDirectory();
        processPropertiesAndReferences(file, locals);
        executeTargets(file, locals);
    } finally {
        cleanup();
        dir = savedDir;
        antFile = savedAntFile;
    }
}

private void prepareNewProject() {
    getNewProject();
    initializeProject();
}

private void configureBaseDirectory() {
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }

    if (dir != null) {
        if (!useNativeBasedir) {
            newProject.setBaseDir(dir);
            if (savedDir != null) {
                newProject.setInheritedProperty(MagicNames.PROJECT_BASEDIR,
                                                dir.getAbsolutePath());
            }
        }
    } else {
        dir = getProject().getBaseDir();
    }
}

private void processPropertiesAndReferences(File file, Vector locals) throws BuildException {
    overrideProperties();
    
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }

    file = FILE_UTILS.resolveFile(dir, antFile);
    antFile = file.getAbsolutePath();

    log("calling target(s) "
        + ((locals.size() > 0) ? locals.toString() : "[default]")
        + " in build file " + antFile, Project.MSG_VERBOSE);
    newProject.setUserProperty(MagicNames.ANT_FILE , antFile);

    validateNoSelfInvocation(file);
    loadProjectConfiguration(file);
    
    if (locals.size() == 0) {
        String defaultTarget = newProject.getDefaultTarget();
        if (defaultTarget != null) {
            locals.add(defaultTarget);
        }
    }

    validateNoCircularDependencies(locals);
    addReferences();
}

private void validateNoSelfInvocation(File file) {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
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

private void loadProjectConfiguration(File file) {
    try {
        ProjectHelper.configureProject(newProject, file);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(
            ex, getLocation());
    }
}

private void validateNoCircularDependencies(Vector locals) {
    if (newProject.getProperty(MagicNames.ANT_FILE)
        .equals(getProject().getProperty(MagicNames.ANT_FILE))
        && getOwningTarget() != null) {

        String owningTargetName = getOwningTarget().getName();

        if (locals.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling "
                                     + "its own parent target.");
        }
        
        boolean circular = checkForCircularDependencies(locals, owningTargetName);
        if (circular) {
            throw new BuildException(getTaskName()
                                     + " task calling a target"
                                     + " that depends on"
                                     + " its parent target \'"
                                     + owningTargetName
                                     + "\'.");
        }
    }
}

private boolean checkForCircularDependencies(Vector locals, String owningTargetName) {
    for (Iterator it = locals.iterator(); it.hasNext();) {
        Target other = (Target) (getProject().getTargets().get(it.next()));
        if (other != null && other.dependsOn(owningTargetName)) {
            return true;
        }
    }
    return false;
}

private void executeTargets(File file, Vector locals) {
    if (locals.size() > 0 && !(locals.size() == 1
                               && "".equals(locals.get(0)))) {
        BuildException be = null;
        try {
            log("Entering " + antFile + "...", Project.MSG_VERBOSE);
            newProject.fireSubBuildStarted();
            newProject.executeTargets(locals);
        } catch (BuildException ex) {
            be = ProjectHelper
                .addLocationToBuildException(ex, getLocation());
            throw be;
        } finally {
            log("Exiting " + antFile + ".", Project.MSG_VERBOSE);
            newProject.fireSubBuildFinished(be);
        }
    }
}

private void cleanup() {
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
}