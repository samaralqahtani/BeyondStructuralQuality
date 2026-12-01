public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector locals = new VectorSet(targets);
    try {
        getNewProject();
        setupDirAndBaseDir(savedDir);
        overrideProperties();
        setupAntFile();
        checkForSelfCall();
        configureNewProject();
        setupDefaultTarget(locals);
        checkForCircularDependency(locals);
        addReferences();
        executeTargetsIfNotEmpty(locals);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void setupDirAndBaseDir(File savedDir) {
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }
    initializeProject();
    if (dir != null) {
        if (!useNativeBasedir) {
            newProject.setBaseDir(dir);
            if (savedDir != null) {
                newProject.setInheritedProperty(MagicNames.PROJECT_BASEDIR, dir.getAbsolutePath());
            }
        }
    } else {
        dir = getProject().getBaseDir();
    }
}

private void setupAntFile() {
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }
    File file = FILE_UTILS.resolveFile(dir, antFile);
    antFile = file.getAbsolutePath();
    log("calling target(s) " + ((locals.size() > 0) ? locals.toString() : "[default]") + " in build file " + antFile, Project.MSG_VERBOSE);
    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
}

private void checkForSelfCall() {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
    File file = FILE_UTILS.resolveFile(dir, antFile);
    if (thisAntFile != null && file.equals(getProject().resolveFile(thisAntFile)) && getOwningTarget() != null) {
        if (getOwningTarget().getName().equals("")) {
            if (getTaskName().equals("antcall")) {
                throw new BuildException("antcall must not be used at the top level.");
            }
            throw new BuildException(getTaskName() + " task at the top level must not invoke its own build file.");
        }
    }
}

private void configureNewProject() {
    try {
        ProjectHelper.configureProject(newProject, file);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void setupDefaultTarget(Vector locals) {
    if (locals.size() == 0) {
        String defaultTarget = newProject.getDefaultTarget();
        if (defaultTarget != null) {
            locals.add(defaultTarget);
        }
    }
}

private void checkForCircularDependency(Vector locals) {
    if (newProject.getProperty(MagicNames.ANT_FILE).equals(getProject().getProperty(MagicNames.ANT_FILE)) && getOwningTarget() != null) {
        String owningTargetName = getOwningTarget().getName();
        if (locals.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling its own parent target.");
        }
        boolean circular = false;
        for (Iterator it = locals.iterator(); !circular && it.hasNext();) {
            Target other = (Target) (getProject().getTargets().get(it.next()));
            circular |= (other != null && other.dependsOn(owningTargetName));
        }
        if (circular) {
            throw new BuildException(getTaskName() + " task calling a target that depends on its parent target '" + owningTargetName + "'.");
        }
    }
}

private void executeTargetsIfNotEmpty(Vector locals) {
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

private void cleanup(File savedDir, String savedAntFile) {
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