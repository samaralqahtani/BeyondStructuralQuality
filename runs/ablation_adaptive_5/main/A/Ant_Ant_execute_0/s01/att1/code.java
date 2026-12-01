public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector locals = new VectorSet(targets);

    try {
        getNewProject();
        configureBaseDirectory(savedDir);
        initializeProject();
        applyBaseDirectory(savedDir);
        overrideProperties();

        File buildFile = resolveBuildFile();
        logInvocation(locals);
        newProject.setUserProperty(MagicNames.ANT_FILE, antFile);

        validateBuildFileInvocation(buildFile);
        configureNewProject(buildFile);
        addDefaultTargetIfNecessary(locals);
        validateTargetInvocation(locals);

        addReferences();
        executeTargets(locals);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void configureBaseDirectory(File savedDir) {
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }
}

private void applyBaseDirectory(File savedDir) {
    if (dir == null) {
        dir = getProject().getBaseDir();
        return;
    }

    if (useNativeBasedir) {
        return;
    }

    newProject.setBaseDir(dir);
    if (savedDir != null) {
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
    return buildFile;
}

private void logInvocation(Vector locals) {
    String targetDescription =
        locals.isEmpty() ? "[default]" : locals.toString();

    log("calling target(s) " + targetDescription
        + " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateBuildFileInvocation(File buildFile) {
    String currentAntFile =
        getProject().getProperty(MagicNames.ANT_FILE);

    if (currentAntFile == null
        || getOwningTarget() == null
        || !buildFile.equals(getProject().resolveFile(currentAntFile))) {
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
        getTaskName()
        + " task at the top level must not invoke its own build file.");
}

private void configureNewProject(File buildFile) {
    try {
        ProjectHelper.configureProject(newProject, buildFile);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTargetIfNecessary(Vector locals) {
    if (!locals.isEmpty()) {
        return;
    }

    String defaultTarget = newProject.getDefaultTarget();
    if (defaultTarget != null) {
        locals.add(defaultTarget);
    }
}

private void validateTargetInvocation(Vector locals) {
    if (!isInvokingSameBuildFile() || getOwningTarget() == null) {
        return;
    }

    String owningTargetName = getOwningTarget().getName();

    if (locals.contains(owningTargetName)) {
        throw new BuildException(
            getTaskName() + " task calling its own parent target.");
    }

    if (containsTargetDependingOn(locals, owningTargetName)) {
        throw new BuildException(
            getTaskName()
            + " task calling a target that depends on its parent target '"
            + owningTargetName + "'.");
    }
}

private boolean isInvokingSameBuildFile() {
    String invokedAntFile =
        newProject.getProperty(MagicNames.ANT_FILE);
    String currentAntFile =
        getProject().getProperty(MagicNames.ANT_FILE);

    return invokedAntFile != null && invokedAntFile.equals(currentAntFile);
}

private boolean containsTargetDependingOn(Vector locals,
                                          String owningTargetName) {
    for (Iterator iterator = locals.iterator(); iterator.hasNext();) {
        Object targetName = iterator.next();
        Target target =
            (Target) getProject().getTargets().get(targetName);

        if (target != null && target.dependsOn(owningTargetName)) {
            return true;
        }
    }
    return false;
}

private void executeTargets(Vector locals) {
    if (!hasExecutableTargets(locals)) {
        return;
    }

    BuildException failure = null;
    try {
        log("Entering " + antFile + "...", Project.MSG_VERBOSE);
        newProject.fireSubBuildStarted();
        newProject.executeTargets(locals);
    } catch (BuildException ex) {
        failure = ProjectHelper.addLocationToBuildException(
            ex, getLocation());
        throw failure;
    } finally {
        log("Exiting " + antFile + ".", Project.MSG_VERBOSE);
        newProject.fireSubBuildFinished(failure);
    }
}

private boolean hasExecutableTargets(Vector locals) {
    return !locals.isEmpty()
        && (locals.size() != 1 || !"".equals(locals.get(0)));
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
        Property property =
            (Property) propertyElements.nextElement();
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