public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;

    try {
        setupSystemProperties();
        Class<?> target = loadTargetClass(project, classname);
        validateMainMethod(target, classname);

        if (timeout == null) {
            run();
        } else {
            executeWithTimeout(project);
        }

        handleCaughtException();
    } catch (Throwable e) {
        handleExecutionException(e);
    } finally {
        cleanup(loader);
    }
}

private void setupSystemProperties() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class<?> loadTargetClass(Project project, String classname) throws BuildException {
    try {
        if (classpath == null) {
            return Class.forName(classname);
        } else {
            return loadClassWithCustomClasspath(project, classname);
        }
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + ". Make sure you have it in your classpath", e);
    }
}

private Class<?> loadClassWithCustomClasspath(Project project, String classname) throws ClassNotFoundException {
    AntClassLoader loader = project.createClassLoader(classpath);
    configureClassLoader(project, loader);
    loader.forceLoadClass(classname);
    return Class.forName(classname, true, loader);
}

private void configureClassLoader(Project project, AntClassLoader loader) {
    loader.setParent(project.getCoreLoader());
    loader.setParentFirst(false);
    loader.addJavaLibraries();
    loader.setIsolated(true);
    loader.setThreadContextLoader();
}

private void validateMainMethod(Class<?> target, String classname) throws BuildException {
    try {
        main = target.getMethod("main", String[].class);
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname, e);
    }

    if (main == null || (main.getModifiers() & Modifier.STATIC) == 0) {
        throw new BuildException("main() method in " + classname + " is not declared static");
    }
}

private void executeWithTimeout(Project project) throws InterruptedException {
    thread = new Thread(this, "ExecuteJava");
    registerThreadWithProject(project);

    Watchdog watchdog = new Watchdog(timeout);
    watchdog.addTimeoutObserver(this);

    synchronized (this) {
        thread.start();
        watchdog.start();
        waitForExecution();

        if (timedOut) {
            project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
        } else {
            cleanupAfterTimeout(watchdog);
        }
    }
}

private void registerThreadWithProject(Project project) {
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);
    thread.setDaemon(true);
}

private void waitForExecution() throws InterruptedException {
    try {
        wait();
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt(); // Restore interrupted status
        throw e;
    }
}

private void cleanupAfterTimeout(Watchdog watchdog) {
    thread = null;
    watchdog.stop();
}

private void handleCaughtException() throws BuildException {
    if (caught != null) {
        if (caught instanceof BuildException) {
            throw (BuildException) caught;
        } else {
            throw new BuildException(caught);
        }
    }
}

private void handleExecutionException(Throwable e) throws BuildException {
    if (e instanceof BuildException) {
        throw (BuildException) e;
    } else if (e instanceof SecurityException) {
        throw (SecurityException) e;
    } else if (e instanceof ThreadDeath) {
        throw (ThreadDeath) e;
    } else {
        throw new BuildException(e);
    }
}

private void cleanup(AntClassLoader loader) {
    if (loader != null) {
        loader.resetThreadContextLoader();
        loader.cleanup();
    }
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}