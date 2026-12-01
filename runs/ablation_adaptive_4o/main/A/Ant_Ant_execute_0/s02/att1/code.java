public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector<String> localTargets = new VectorSet<>(targets);

    try {
        setupNewProject();
        configureProjectBaseDir(savedDir);
        overrideProperties();
        resolveAntFile();

        logTargetInvocation(localTargets);

        validateSelfInvocation(localTargets);

        configureNewProject();

        addDefaultTargetIfNeeded(localTargets);

        validateCircularDependencies(localTargets);

        addReferences();

        executeTargets(localTargets);
    } finally {
        cleanup(savedDir, savedAntFile);
    }
}

private void setupNewProject() {
    getNewProject();
    if (dir == null && inheritAll) {
        dir = getProject().getBaseDir();
    }
    initializeProject();
}

private void configureProjectBaseDir(File savedDir) {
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

private void logTargetInvocation(Vector<String> localTargets) {
    log("calling target(s) " + (localTargets.isEmpty() ? "[default]" : localTargets.toString())
            + " in build file " + antFile, Project.MSG_VERBOSE);
}

private void validateSelfInvocation(Vector<String> localTargets) throws BuildException {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
    File resolvedAntFile = FILE_UTILS.resolveFile(dir, antFile);

    if (thisAntFile != null && resolvedAntFile.equals(getProject().resolveFile(thisAntFile)) && getOwningTarget() != null) {
        if (getOwningTarget().getName().isEmpty()) {
            throw new BuildException(getTaskName() + " task at the top level must not invoke its own build file.");
        }
    }
}

private void configureNewProject() throws BuildException {
    try {
        ProjectHelper.configureProject(newProject, new File(antFile));
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTargetIfNeeded(Vector<String> localTargets) {
    if (localTargets.isEmpty()) {
        String defaultTarget = newProject.getDefaultTarget();
        if (defaultTarget != null) {
            localTargets.add(defaultTarget);
        }
    }
}

private void validateCircularDependencies(Vector<String> localTargets) throws BuildException {
    if (newProject.getProperty(MagicNames.ANT_FILE).equals(getProject().getProperty(MagicNames.ANT_FILE))
            && getOwningTarget() != null) {
        String owningTargetName = getOwningTarget().getName();

        if (localTargets.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling its own parent target.");
        }

        for (String targetName : localTargets) {
            Target other = (Target) getProject().getTargets().get(targetName);
            if (other != null && other.dependsOn(owningTargetName)) {
                throw new BuildException(getTaskName() + " task calling a target that depends on its parent target '"
                        + owningTargetName + "'.");
            }
        }
    }
}

private void executeTargets(Vector<String> localTargets) throws BuildException {
    if (!localTargets.isEmpty() && !(localTargets.size() == 1 && "".equals(localTargets.get(0)))) {
        BuildException buildException = null;
        try {
            log("Entering " + antFile + "...", Project.MSG_VERBOSE);
            newProject.fireSubBuildStarted();
            newProject.executeTargets(localTargets);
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
    for (Enumeration<?> e = properties.elements(); e.hasMoreElements(); ) {
        Property property = (Property) e.nextElement();
        property.setProject(null);
    }

    if (output != null && out != null) {
        try {
            out.close();
        } catch (Exception ignored) {
        }
    }

    dir = savedDir;
    antFile = savedAntFile;
}