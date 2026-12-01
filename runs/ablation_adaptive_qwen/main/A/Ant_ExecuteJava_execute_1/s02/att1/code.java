public void execute(Project project) throws BuildException {
    AntClassLoader loader = null;
    try {
        setupSystemProperties();
        Class<?> target = loadTargetClass(project, classname);
        validateMainMethod(target);
        
        if (timeout == null) {
            run();
        } else {
            executeWithTimeout(project);
        }
        
        handleCaughtException();
    } catch (BuildException | SecurityException | ThreadDeath e) {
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

private Class<?> loadTargetClass(Project project, String classname) throws BuildException {
    try {
        if (classpath == null) {
            return Class.forName(classname);
        } else {
            return loadClassWithCustomLoader(project, classname);
        }
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + "."
                                + " Make sure you have it in your"
                                + " classpath");
    }
}

private Class<?> loadClassWithCustomLoader(Project project, String classname) throws ClassNotFoundException {
    AntClassLoader loader = project.createClassLoader(classpath);
    loader.setParent(project.getCoreLoader());
    loader.setParentFirst(false);
    loader.addJavaLibraries();
    loader.setIsolated(true);
    loader.setThreadContextLoader();
    loader.forceLoadClass(classname);
    return Class.forName(classname, true, loader);
}

private void validateMainMethod(Class<?> target) throws BuildException {
    try {
        main = target.getMethod("main", new Class[]{String[].class});
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname);
    }
    
    if ((main.getModifiers() & Modifier.STATIC) == 0) {
        throw new BuildException("main() method in " + classname
                + " is not declared static");
    }
}

private void executeWithTimeout(Project project) {
    thread = new Thread(this, "ExecuteJava");
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);
    thread.setDaemon(true);
    
    Watchdog w = new Watchdog(timeout.longValue());
    w.addTimeoutObserver(this);
    
    synchronized (this) {
        thread.start();
        w.start();
        try {
            wait();
        } catch (InterruptedException e) {
            // ignore
        }
        
        if (timedOut) {
            project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
        } else {
            thread = null;
            w.stop();
        }
    }
}

private void handleCaughtException() throws BuildException {
    if (caught != null) {
        throw caught;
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