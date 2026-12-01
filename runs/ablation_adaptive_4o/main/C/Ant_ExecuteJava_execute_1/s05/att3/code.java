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
            if (caught instanceof BuildException) {
                throw (BuildException) caught;
            } else if (caught instanceof RuntimeException) {
                throw (RuntimeException) caught;
            } else if (caught instanceof Error) {
                throw (Error) caught;
            } else {
                throw new BuildException(caught);
            }
        }
    } catch (BuildException e) {
        throw e;
    } catch (Throwable e) {
        throw new BuildException(e);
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
            return loadClassWithCustomClassLoader(project, classname);
        }
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + ". Make sure you have it in your classpath", e);
    }
}

private Class loadClassWithCustomClassLoader(Project project, String classname) throws ClassNotFoundException {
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

private void validateMainMethod(Class target, String classname) throws BuildException {
    try {
        main = target.getMethod("main", new Class[]{String[].class});
        if (main == null || !Modifier.isStatic(main.getModifiers())) {
            throw new BuildException("main() method in " + classname + " is not declared static or does not exist");
        }
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname, e);
    }
}

private void executeWithTimeout(Project project) {
    thread = new Thread(this, "ExecuteJava");
    registerThreadWithProject(project);

    Watchdog watchdog = new Watchdog(timeout.longValue());
    watchdog.addTimeoutObserver(this);

    synchronized (this) {
        thread.start();
        watchdog.start();
        waitForExecutionCompletion(project, watchdog);
    }
}

private void registerThreadWithProject(Project project) {
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);
    thread.setDaemon(true);
}

private void waitForExecutionCompletion(Project project, Watchdog watchdog) {
    try {
        wait();
    } catch (InterruptedException e) {
        // Ignore interruption
    }

    if (timedOut) {
        project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
    } else {
        thread = null;
        watchdog.stop();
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