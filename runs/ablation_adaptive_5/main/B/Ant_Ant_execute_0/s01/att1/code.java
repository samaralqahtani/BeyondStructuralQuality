public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector localTargets = new VectorSet(targets);

    try {
        File buildFile = prepareProject(savedDir, localTargets);
        configureProject(buildFile);
        addDefaultTarget(localTargets);
        validateTargetInvocation(localTargets);
        addReferences();
        executeTargets(localTargets);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private File prepareProject(File savedDir, Vector localTargets)
    throws BuildException {
    getNewProject();
    setProjectBaseDirectory(savedDir);
    initializeProject();
    configureNewProjectBaseDirectory(savedDir);
    overrideProperties();

    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }

    File buildFile = FILE_UTILS.resolveFile(dir, antFile);
    antFile = buildFile.getAbsolutePath();

    logInvocation(localTargets);
    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
    validateBuildFileInvocation(buildFile);

    return buildFile;
}

private void setProjectBaseDirectory(File savedDir) {
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }
}

private void configureNewProjectBaseDirectory(File savedDir) {
    if (dir == null) {
        dir = getProject().getBaseDir();
        return;
    }

    if (!useNativeBasedir) {
        newProject.setBaseDir(dir);
        if (savedDir != null) {
            newProject.setInheritedProperty(
                MagicNames.PROJECT_BASEDIR, dir.getAbsolutePath());
        }
    }
}

private void logInvocation(Vector localTargets) {
    String targetDescription = localTargets.size() > 0
        ? localTargets.toString() : "[default]";

    log("calling target(s) " + targetDescription
        + " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateBuildFileInvocation(File buildFile) {
    String currentAntFile =
        getProject().getProperty(MagicNames.ANT_FILE);

    if (currentAntFile == null
        || !buildFile.equals(getProject().resolveFile(currentAntFile))
        || getOwningTarget() == null
        || !getOwningTarget().getName().equals("")) {
        return;
    }

    if (getTaskName().equals("antcall")) {
        throw new BuildException(
            "antcall must not be used at the top level.");
    }

    throw new BuildException(
        getTaskName() + " task at the top level must not invoke"
        + " its own build file.");
}

private void configureProject(File buildFile) {
    try {
        ProjectHelper.configureProject(newProject, buildFile);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTarget(Vector localTargets) {
    if (localTargets.size() != 0) {
        return;
    }

    String defaultTarget = newProject.getDefaultTarget();
    if (defaultTarget != null) {
        localTargets.add(defaultTarget);
    }
}

private void validateTargetInvocation(Vector localTargets) {
    if (!isCurrentBuildFile() || getOwningTarget() == null) {
        return;
    }

    String owningTargetName = getOwningTarget().getName();

    if (localTargets.contains(owningTargetName)) {
        throw new BuildException(
            getTaskName() + " task calling its own parent target.");
    }

    if (containsTargetDependingOn(localTargets, owningTargetName)) {
        throw new BuildException(
            getTaskName() + " task calling a target that depends on"
            + " its parent target \'" + owningTargetName + "\'.");
    }
}

private boolean isCurrentBuildFile() {
    return newProject.getProperty(MagicNames.ANT_FILE).equals(
        getProject().getProperty(MagicNames.ANT_FILE));
}

private boolean containsTargetDependingOn(Vector localTargets,
                                          String owningTargetName) {
    for (Iterator iterator = localTargets.iterator(); iterator.hasNext();) {
        Object targetName = iterator.next();
        Target other =
            (Target) getProject().getTargets().get(targetName);

        if (other != null && other.dependsOn(owningTargetName)) {
            return true;
        }
    }
    return false;
}

private void executeTargets(Vector localTargets) {
    if (!hasExecutableTargets(localTargets)) {
        return;
    }

    BuildException failure = null;
    try {
        log("Entering " + antFile + "...", Project.MSG_VERBOSE);
        newProject.fireSubBuildStarted();
        newProject.executeTargets(localTargets);
    } catch (BuildException ex) {
        failure = ProjectHelper.addLocationToBuildException(
            ex, getLocation());
        throw failure;
    } finally {
        log("Exiting " + antFile + ".", Project.MSG_VERBOSE);
        newProject.fireSubBuildFinished(failure);
    }
}

private boolean hasExecutableTargets(Vector localTargets) {
    return localTargets.size() > 0
        && (localTargets.size() != 1
            || !"".equals(localTargets.get(0)));
}

private void cleanup(File savedDir, String savedAntFile) {
    newProject = null;
    clearPropertyProjects();
    closeOutput();
    dir = savedDir;
    antFile = savedAntFile;
}

private void clearPropertyProjects() {
    Enumeration enumeration = properties.elements();
    while (enumeration.hasMoreElements()) {
        Property property = (Property) enumeration.nextElement();
        property.setProject(null);
    }
}

private void closeOutput() {
    if (output == null || out == null) {
        return;
    }

    try {
        out.close();
    } catch (Exception ex) {
        // Ignore cleanup failures.
    }
}