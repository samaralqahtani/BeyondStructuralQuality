public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector locals = new VectorSet(targets);

    try {
        setupNewProject();

        if (dir == null && inheritAll) {
            dir = getProject().getBaseDir();
        }

        initializeProject();

        configureBaseDir(savedDir);

        overrideProperties();

        resolveAntFile();

        logTargetInvocation(locals);

        validateSelfInvocation();

        configureProjectFile();

        addDefaultTargetIfNeeded(locals);

        validateCircularDependencies(locals);

        addReferences();

        executeTargets(locals);

    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void setupNewProject() {
    getNewProject();
}

private void configureBaseDir(File savedDir) {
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

private void resolveAntFile() {
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }

    File file = FILE_UTILS.resolveFile(dir, antFile);
    antFile = file.getAbsolutePath();
    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
}

private void logTargetInvocation(Vector locals) {
    log("calling target(s) " + (locals.size() > 0 ? locals.toString() : "[default]") +
        " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateSelfInvocation() throws BuildException {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
    if (thisAntFile != null && FILE_UTILS.resolveFile(dir, antFile).equals(getProject().resolveFile(thisAntFile))
        && getOwningTarget() != null) {

        if (getOwningTarget().getName().equals("")) {
            if (getTaskName().equals("antcall")) {
                throw new BuildException("antcall must not be used at the top level.");
            }
            throw new BuildException(getTaskName() + " task at the top level must not invoke its own build file.");
        }
    }
}

private void configureProjectFile() throws BuildException {
    try {
        ProjectHelper.configureProject(newProject, FILE_UTILS.resolveFile(dir, antFile));
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTargetIfNeeded(Vector locals) {
    if (locals.isEmpty()) {
        String defaultTarget = newProject.getDefaultTarget();
        if (defaultTarget != null) {
            locals.add(defaultTarget);
        }
    }
}

private void validateCircularDependencies(Vector locals) throws BuildException {
    if (newProject.getProperty(MagicNames.ANT_FILE).equals(getProject().getProperty(MagicNames.ANT_FILE))
        && getOwningTarget() != null) {

        String owningTargetName = getOwningTarget().getName();

        if (locals.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling its own parent target.");
        }

        checkCircularDependencies(locals, owningTargetName);
    }
}

private void checkCircularDependencies(Vector locals, String owningTargetName) throws BuildException {
    boolean circular = false;
    for (Iterator it = locals.iterator(); !circular && it.hasNext(); ) {
        Target other = (Target) getProject().getTargets().get(it.next());
        circular |= (other != null && other.dependsOn(owningTargetName));
    }
    if (circular) {
        throw new BuildException(getTaskName() + " task calling a target that depends on its parent target '" +
                                 owningTargetName + "'.");
    }
}

private void executeTargets(Vector locals) throws BuildException {
    if (!locals.isEmpty() && !(locals.size() == 1 && "".equals(locals.get(0)))) {
        BuildException buildException = null;
        try {
            log("Entering " + antFile + "...", Project.MSG_VERBOSE);
            newProject.fireSubBuildStarted();
            newProject.executeTargets(locals);
        } catch (BuildException ex) {
            buildException = ProjectHelper.addLocationToBuildException(ex, getLocation());
            throw buildException;
        } finally {
            log("Exiting " + antFile + ".", Project.MSG_VERBOSE);
            newProject.fireSubBuildFinished(buildException);
        }
    }
}

private void cleanup(File savedDir, String savedAntFile) {
    newProject = null;
    clearProperties();
    closeOutput();
    dir = savedDir;
    antFile = savedAntFile;
}

private void clearProperties() {
    Enumeration e = properties.elements();
    while (e.hasMoreElements()) {
        Property p = (Property) e.nextElement();
        p.setProject(null);
    }
}

private void closeOutput() {
    if (output != null && out != null) {
        try {
            out.close();
        } catch (Exception ex) {
            // ignore
        }
    }
}