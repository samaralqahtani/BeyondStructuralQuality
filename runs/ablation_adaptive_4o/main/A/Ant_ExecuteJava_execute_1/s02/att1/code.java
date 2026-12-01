public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;

    try {
        setSystemProperties();

        Class<?> targetClass = loadTargetClass(project, classname);
        Method mainMethod = validateMainMethod(targetClass, classname);

        if (timeout == null) {
            runMainMethod();
        } else {
            executeWithTimeout(project);
        }

        handleCaughtException();
    } catch (Throwable e) {
        handleExecutionException(e);
    } finally {
        cleanupResources(loader);
    }
}

private void setSystemProperties() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class<?> loadTargetClass(Project project, String classname) throws BuildException {
    try {
        if (classpath == null) {
            return Class.forName(classname);
        } else {
            AntClassLoader loader = createClassLoader(project);
            return Class.forName(classname, true, loader);
        }
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + ". Make sure you have it in your classpath", e);
    }
}

private AntClassLoader createClassLoader(Project project) {
    AntClassLoader loader = project.createClassLoader(classpath);
    loader.setParent(project.getCoreLoader());
    loader.setParentFirst(false);
    loader.addJavaLibraries();
    loader.setIsolated(true);
    loader.setThreadContextLoader();
    loader.forceLoadClass(javaCommand.getExecutable());
    return loader;
}

private Method validateMainMethod(Class<?> targetClass, String classname) throws BuildException {
    try {
        Method mainMethod = targetClass.getMethod("main", String[].class);
        if (mainMethod == null || (mainMethod.getModifiers() & Modifier.STATIC) == 0) {
            throw new BuildException("main() method in " + classname + " is not declared static or not found");
        }
        return mainMethod;
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname, e);
    }
}

private void runMainMethod() {
    run();
}

private void executeWithTimeout(Project project) throws InterruptedException {
    thread = new Thread(this, "ExecuteJava");
    registerThreadTask(project);

    thread.setDaemon(true);
    Watchdog watchdog = new Watchdog(timeout.longValue());
    watchdog.addTimeoutObserver(this);

    synchronized (this) {
        thread.start();
        watchdog.start();
        waitForCompletion(watchdog, project);
    }
}

private void registerThreadTask(Project project) {
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);
}

private void waitForCompletion(Watchdog watchdog, Project project) throws InterruptedException {
    try {
        wait();
    } catch (InterruptedException e) {
        // Ignore
    }

    if (timedOut) {
        project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
    } else {
        thread = null;
        watchdog.stop();
    }
}

private void handleCaughtException() throws BuildException {
    if (caught != null) {
        throw caught;
    }
}

private void handleExecutionException(Throwable e) throws BuildException {
    if (e instanceof BuildException || e instanceof SecurityException || e instanceof ThreadDeath) {
        throw (RuntimeException) e;
    }
    throw new BuildException(e);
}

private void cleanupResources(AntClassLoader loader) {
    if (loader != null) {
        loader.resetThreadContextLoader();
        loader.cleanup();
    }
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}