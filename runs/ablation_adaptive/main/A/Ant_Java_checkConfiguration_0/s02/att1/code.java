protected void checkConfiguration() throws BuildException {
    CommandLine commandLine = getCommandLine();
    String classname = commandLine.getClassname();
    String jar = commandLine.getJar();
    String classpath = commandLine.getClasspath();
    String assertions = commandLine.getAssertions();
    String bootclasspath = commandLine.getBootclasspath();
    int vmCommandSize = commandLine.getVmCommand().size();
    String describeCommand = commandLine.describeCommand();
    String describeJavaCommand = commandLine.describeJavaCommand();

    checkClassnameAndJar(classname, jar);
    checkForkAndJar(jar);
    checkSpawnAndFork();
    checkClasspathAndJar(classpath, jar);
    checkSpawnAndIncompatibility();
    checkAssertionsAndFork(assertions);
    checkForkAndPerm(perm, describeCommand);
    checkNonForkedMode(vmCommandSize, dir, env, bootclasspath, perm, classname, describeJavaCommand);
    setupRedirector();
}

private void checkClassnameAndJar(String classname, String jar) throws BuildException {
    if (classname == null && jar == null) {
        throw new BuildException("Classname must not be null.");
    }
}

private void checkForkAndJar(String jar) throws BuildException {
    if (!fork && jar != null) {
        throw new BuildException("Cannot execute a jar in non-forked mode. Please set fork='true'. ");
    }
}

private void checkSpawnAndFork() throws BuildException {
    if (spawn && !fork) {
        throw new BuildException("Cannot spawn a java process in non-forked mode. Please set fork='true'. ");
    }
}

private void checkClasspathAndJar(String classpath, String jar) {
    if (classpath != null && jar != null) {
        log("When using 'jar' attribute classpath-settings are ignored. See the manual for more information.", Project.MSG_VERBOSE);
    }
}

private void checkSpawnAndIncompatibility() throws BuildException {
    if (spawn && incompatibleWithSpawn) {
        logIncompatibilityWithSpawn();
        throw new BuildException("You have used an attribute or nested element which is not compatible with spawn");
    }
}

private void logIncompatibilityWithSpawn() {
    getProject().log("spawn does not allow attributes related to input, output, error, result", Project.MSG_ERR);
    getProject().log("spawn also does not allow timeout", Project.MSG_ERR);
    getProject().log("finally, spawn is not compatible with a nested I/O <redirector>", Project.MSG_ERR);
}

private void checkAssertionsAndFork(String assertions) {
    if (assertions != null && !fork) {
        log("Assertion statements are currently ignored in non-forked mode");
    }
}

private void checkForkAndPerm(Permissions perm, String describeCommand) {
    if (fork) {
        if (perm != null) {
            log("Permissions can not be set this way in forked mode.", Project.MSG_WARN);
        }
        log(describeCommand, Project.MSG_VERBOSE);
    }
}

private void checkNonForkedMode(int vmCommandSize, File dir, Environment env, String bootclasspath, Permissions perm, String classname, String describeJavaCommand) {
    if (!fork) {
        checkVmCommandSize(vmCommandSize);
        checkWorkingDirectory(dir);
        checkEnvironment(env);
        checkBootclasspath(bootclasspath);
        checkPermissions(perm, classname);
        log("Running in same VM " + describeJavaCommand, Project.MSG_VERBOSE);
    }
}

private void checkVmCommandSize(int vmCommandSize) {
    if (vmCommandSize > 1) {
        log("JVM args ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void checkWorkingDirectory(File dir) {
    if (dir != null) {
        log("Working directory ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void checkEnvironment(Environment env) {
    if (newEnvironment || null != env.getVariables()) {
        log("Changes to environment variables are ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void checkBootclasspath(String bootclasspath) {
    if (bootclasspath != null) {
        log("bootclasspath ignored when same JVM is used.", Project.MSG_WARN);
    }
}

private void checkPermissions(Permissions perm, String classname) {
    if (perm == null) {
        perm = new Permissions(true);
        log("running " + classname + " with default permissions (exit forbidden)", Project.MSG_VERBOSE);
    }
}