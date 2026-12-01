public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector localTargets = new VectorSet(targets);

    try {
        prepareProject(savedDir);
        File buildFile = resolveBuildFile();

        validateBuildFileInvocation(buildFile);
        configureProject(buildFile);
        addDefaultTarget(localTargets);
        validateTargetInvocation(localTargets);

        addReferences();
        executeTargets(localTargets);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void prepareProject(File explicitlyConfiguredDir)
    throws BuildException {
    getNewProject();

    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }

    initializeProject();
    configureBaseDirectory(explicitlyConfiguredDir);
    overrideProperties();
}

private void configureBaseDirectory(File explicitlyConfiguredDir) {
    if (dir == null) {
        dir = getProject().getBaseDir();
        return;
    }

    if (useNativeBasedir) {
        return;
    }

    newProject.setBaseDir(dir);
    if (explicitlyConfiguredDir != null) {
        newProject.setInheritedProperty(
            MagicNames.PROJECT_BASEDIR, dir.getAbsolutePath());
    }
}

private File resolveBuildFile() {
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }

    File buildFile = FILE_UTILS.resolveFile(dir, antFile);
    antFile = buildFile.getAbsolutePath();

    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
    return buildFile;
}

private void validateBuildFileInvocation(File buildFile)
    throws BuildException {
    String currentAntFile =
        getProject().getProperty(MagicNames.ANT_FILE);

    if (currentAntFile == null
        || !buildFile.equals(getProject().resolveFile(currentAntFile))
        || getOwningTarget() == null
        || !"".equals(getOwningTarget().getName())) {
        return;
    }

    if ("antcall".equals(getTaskName())) {
        throw new BuildException(
            "antcall must not be used at the top level.");
    }

    throw new BuildException(
        getTaskName() + " task at the top level must not invoke"
        + " its own build file.");
}

private void configureProject(File buildFile) throws BuildException {
    try {
        ProjectHelper.configureProject(newProject, buildFile);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(
            ex, getLocation());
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

private void validateTargetInvocation(Vector localTargets)
    throws BuildException {
    if (!isCurrentBuildFile() || getOwningTarget() == null) {
        return;
    }

    String owningTargetName = getOwningTarget().getName();

    if (localTargets.contains(owningTargetName)) {
        throw new BuildException(
            getTaskName() + " task calling its own parent target.");
    }

    if (dependsOnOwningTarget(localTargets, owningTargetName)) {
        throw new BuildException(
            getTaskName() + " task calling a target that depends on"
            + " its parent target '" + owningTargetName + "'.");
    }
}

private boolean isCurrentBuildFile() {
    return newProject.getProperty(MagicNames.ANT_FILE).equals(
        getProject().getProperty(MagicNames.ANT_FILE));
}

private boolean dependsOnOwningTarget(Vector localTargets,
                                      String owningTargetName) {
    Hashtable projectTargets = getProject().getTargets();

    for (Iterator iterator = localTargets.iterator();
         iterator.hasNext();) {
        Target target =
            (Target) projectTargets.get(iterator.next());

        if (target != null && target.dependsOn(owningTargetName)) {
            return true;
        }
    }

    return false;
}

private void executeTargets(Vector localTargets)
    throws BuildException {
    log("calling target(s) "
        + (localTargets.size() > 0
           ? localTargets.toString() : "[default]")
        + " in build file " + antFile, Project.MSG_VERBOSE);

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
    closeOutputStream();

    dir = savedDir;
    antFile = savedAntFile;
}

private void clearPropertyProjects() {
    Enumeration elements = properties.elements();
    while (elements.hasMoreElements()) {
        Property property = (Property) elements.nextElement();
        property.setProject(null);
    }
}

private void closeOutputStream() {
    if (output == null || out == null) {
        return;
    }

    try {
        out.close();
    } catch (Exception ex) {
        // Ignore cleanup failures.
    }
}