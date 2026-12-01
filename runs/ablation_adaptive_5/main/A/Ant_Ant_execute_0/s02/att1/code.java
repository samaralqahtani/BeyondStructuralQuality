public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector localTargets = new VectorSet(targets);

    try {
        prepareProject();
        File buildFile = resolveBuildFile();

        logInvocation(localTargets);
        newProject.setUserProperty(
            MagicNames.ANT_FILE, buildFile.getAbsolutePath());

        validateBuildFileInvocation(buildFile);
        configureProject(buildFile);
        addDefaultTargetIfRequired(localTargets);
        validateTargetInvocation(localTargets);

        addReferences();
        executeTargets(localTargets);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void prepareProject() {
    getNewProject();

    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }

    initializeProject();
    configureBaseDirectory();
    overrideProperties();
}

private void configureBaseDirectory() {
    if (dir == null) {
        dir = getProject().getBaseDir();
        return;
    }

    if (useNativeBasedir) {
        return;
    }

    newProject.setBaseDir(dir);
    if (dirWasExplicitlySet()) {
        newProject.setInheritedProperty(
            MagicNames.PROJECT_BASEDIR, dir.getAbsolutePath());
    }
}

private boolean dirWasExplicitlySet() {
    return dir != null && dir != getProject().getBaseDir();
}

private File resolveBuildFile() {
    if (antFile == null) {
        antFile = getDefaultBuildFile();
    }

    File buildFile = FILE_UTILS.resolveFile(dir, antFile);
    antFile = buildFile.getAbsolutePath();
    return buildFile;
}

private void logInvocation(Vector localTargets) {
    String targetDescription = localTargets.size() > 0
        ? localTargets.toString()
        : "[default]";

    log("calling target(s) " + targetDescription
        + " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateBuildFileInvocation(File buildFile) {
    String currentBuildFile =
        getProject().getProperty(MagicNames.ANT_FILE);

    if (currentBuildFile == null
        || getOwningTarget() == null
        || !buildFile.equals(getProject().resolveFile(currentBuildFile))) {
        return;
    }

    if (!"".equals(getOwningTarget().getName())) {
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

private void configureProject(File buildFile) {
    try {
        ProjectHelper.configureProject(newProject, buildFile);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTargetIfRequired(Vector localTargets) {
    if (localTargets.size() > 0) {
        return;
    }

    String defaultTarget = newProject.getDefaultTarget();
    if (defaultTarget != null) {
        localTargets.add(defaultTarget);
    }
}

private void validateTargetInvocation(Vector localTargets) {
    if (!invokesCurrentBuildFile() || getOwningTarget() == null) {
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

private boolean invokesCurrentBuildFile() {
    return newProject.getProperty(MagicNames.ANT_FILE).equals(
        getProject().getProperty(MagicNames.ANT_FILE));
}

private boolean dependsOnOwningTarget(Vector localTargets,
                                      String owningTargetName) {
    for (Iterator it = localTargets.iterator(); it.hasNext();) {
        Target target =
            (Target) getProject().getTargets().get(it.next());

        if (target != null && target.dependsOn(owningTargetName)) {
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
    Enumeration propertyElements = properties.elements();
    while (propertyElements.hasMoreElements()) {
        Property property = (Property) propertyElements.nextElement();
        property.setProject(null);
    }
}

private void closeOutput() {
    if (output == null || out == null) {
        return;
    }

    try {
        out.close();
    } catch (Exception ignored) {
        // Ignore cleanup failures.
    }
}