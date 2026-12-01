public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector localTargets = new VectorSet(targets);

    try {
        getNewProject();
        configureBaseDirectory(savedDir);
        overrideProperties();

        File buildFile = resolveBuildFile();
        logInvocation(localTargets);
        newProject.setUserProperty(MagicNames.ANT_FILE, antFile);

        validateBuildFileInvocation(buildFile);
        configureBuildProject(buildFile);
        addDefaultTargetIfNecessary(localTargets);
        validateTargetInvocation(localTargets);

        addReferences();
        executeSubBuild(localTargets);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void configureBaseDirectory(File savedDir) {
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }

    initializeProject();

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
        ? localTargets.toString() : "[default]";

    log("calling target(s) " + targetDescription
        + " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateBuildFileInvocation(File buildFile) {
    String currentAntFile =
        getProject().getProperty(MagicNames.ANT_FILE);
    Target owningTarget = getOwningTarget();

    if (currentAntFile == null || owningTarget == null
        || !buildFile.equals(getProject().resolveFile(currentAntFile))) {
        return;
    }

    if (!"".equals(owningTarget.getName())) {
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

private void configureBuildProject(File buildFile) {
    try {
        ProjectHelper.configureProject(newProject, buildFile);
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTargetIfNecessary(Vector localTargets) {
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
            + " its parent target '" + owningTargetName + "'.");
    }
}

private boolean isCurrentBuildFile() {
    String invokedAntFile =
        newProject.getProperty(MagicNames.ANT_FILE);
    String currentAntFile =
        getProject().getProperty(MagicNames.ANT_FILE);

    return invokedAntFile.equals(currentAntFile);
}

private boolean containsTargetDependingOn(Vector localTargets,
                                          String owningTargetName) {
    for (Iterator iterator = localTargets.iterator();
         iterator.hasNext();) {
        Object targetName = iterator.next();
        Target other =
            (Target) getProject().getTargets().get(targetName);

        if (other != null && other.dependsOn(owningTargetName)) {
            return true;
        }
    }
    return false;
}

private void executeSubBuild(Vector localTargets) {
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
        && !(localTargets.size() == 1
             && "".equals(localTargets.get(0)));
}

private void cleanup(File savedDir, String savedAntFile) {
    newProject = null;

    Enumeration enumeration = properties.elements();
    while (enumeration.hasMoreElements()) {
        Property property = (Property) enumeration.nextElement();
        property.setProject(null);
    }

    closeOutput();
    dir = savedDir;
    antFile = savedAntFile;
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