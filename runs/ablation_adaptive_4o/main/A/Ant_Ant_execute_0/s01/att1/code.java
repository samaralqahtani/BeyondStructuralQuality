public void execute() throws BuildException {
    File savedDir = dir;
    String savedAntFile = antFile;
    Vector<String> localTargets = new Vector<>(targets);

    try {
        setupNewProject();
        configureBaseDir(savedDir);
        overrideProperties();
        resolveAntFile();

        validateTargetCall(localTargets);

        configureProjectFile();

        if (localTargets.isEmpty()) {
            addDefaultTarget(localTargets);
        }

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
    log("Calling target(s) " + (targets.isEmpty() ? "[default]" : targets.toString()) + " in build file " + antFile, Project.MSG_VERBOSE);
    newProject.setUserProperty(MagicNames.ANT_FILE, antFile);
}

private void validateTargetCall(Vector<String> localTargets) throws BuildException {
    String thisAntFile = getProject().getProperty(MagicNames.ANT_FILE);
    File file = new File(antFile);

    if (thisAntFile != null && file.equals(getProject().resolveFile(thisAntFile)) && getOwningTarget() != null) {
        if (getOwningTarget().getName().isEmpty()) {
            if (getTaskName().equals("antcall")) {
                throw new BuildException("antcall must not be used at the top level.");
            }
            throw new BuildException(getTaskName() + " task at the top level must not invoke its own build file.");
        }
    }
}

private void configureProjectFile() throws BuildException {
    try {
        ProjectHelper.configureProject(newProject, new File(antFile));
    } catch (BuildException ex) {
        throw ProjectHelper.addLocationToBuildException(ex, getLocation());
    }
}

private void addDefaultTarget(Vector<String> localTargets) {
    String defaultTarget = newProject.getDefaultTarget();
    if (defaultTarget != null) {
        localTargets.add(defaultTarget);
    }
}

private void validateCircularDependencies(Vector<String> localTargets) throws BuildException {
    if (newProject.getProperty(MagicNames.ANT_FILE).equals(getProject().getProperty(MagicNames.ANT_FILE)) && getOwningTarget() != null) {
        String owningTargetName = getOwningTarget().getName();

        if (localTargets.contains(owningTargetName)) {
            throw new BuildException(getTaskName() + " task calling its own parent target.");
        }

        boolean circular = localTargets.stream().anyMatch(targetName -> {
            Target other = (Target) getProject().getTargets().get(targetName);
            return other != null && other.dependsOn(owningTargetName);
        });

        if (circular) {
            throw new BuildException(getTaskName() + " task calling a target that depends on its parent target '" + owningTargetName + "'.");
        }
    }
}

private void executeTargets(Vector<String> localTargets) throws BuildException {
    if (!localTargets.isEmpty() && !(localTargets.size() == 1 && localTargets.get(0).isEmpty())) {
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

    for (Property property : properties) {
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