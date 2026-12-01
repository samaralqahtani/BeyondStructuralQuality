public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;

    try {
        setupSystemProperties();
        Class target = loadTargetClass(project, classname);
        validateMainMethod(target, classname);

        if (timeout == null) {
            run();
        } else {
            executeWithTimeout(project);
        }

        if (caught != null) {
            throw caught;
        }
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

private Class loadTargetClass(Project project, String classname) throws BuildException {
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
    return loader;
}

private void validateMainMethod(Class target, String classname) throws BuildException {
    try {
        main = target.getMethod("main", new Class[] { String[].class });
        if (main == null || (main.getModifiers() & Modifier.STATIC) == 0) {
            throw new BuildException("main() method in " + classname + " is not declared static or does not exist");
        }
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname, e);
    }
}

private void executeWithTimeout(Project project) throws InterruptedException {
    thread = new Thread(this, "ExecuteJava");
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);

    thread.setDaemon(true);
    Watchdog watchdog = new Watchdog(timeout.longValue());
    watchdog.addTimeoutObserver(this);

    synchronized (this) {
        thread.start();
        watchdog.start();
        waitForCompletion(project, watchdog);
    }
}

private void waitForCompletion(Project project, Watchdog watchdog) throws InterruptedException {
    try {
        wait();
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt(); // Restore interrupted status
        throw e;
    }

    if (timedOut) {
        project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
    } else {
        thread = null;
        watchdog.stop();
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