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
    } catch (BuildException e) {
        throw e;
    } catch (SecurityException e) {
        throw e;
    } catch (ThreadDeath e) {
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
            AntClassLoader loader = createClassLoader(project);
            return Class.forName(classname, true, loader);
        }
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + ". Make sure you have it in your classpath");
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
        main = target.getMethod("main", new Class[]{String[].class});
        if (main == null) {
            throw new BuildException("Could not find main() method in " + classname);
        }
        if ((main.getModifiers() & Modifier.STATIC) == 0) {
            throw new BuildException("main() method in " + classname + " is not declared static");
        }
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname, e);
    }
}

private void executeWithTimeout(Project project) {
    thread = new Thread(this, "ExecuteJava");
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);

    thread.setDaemon(true);
    Watchdog watchdog = new Watchdog(timeout.longValue());
    watchdog.addTimeoutObserver(this);

    synchronized (this) {
        thread.start();
        watchdog.start();
        try {
            wait();
        } catch (InterruptedException e) {
            // Ignore
        }
        handleTimeout(project, watchdog);
    }
}

private void handleTimeout(Project project, Watchdog watchdog) {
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