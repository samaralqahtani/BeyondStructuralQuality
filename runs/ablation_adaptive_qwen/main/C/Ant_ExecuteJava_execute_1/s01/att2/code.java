public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;
    
    try {
        setupSystemProperties();
        Class target = loadTargetClass(project, classname, loader);
        validateMainMethod(target, classname);
        
        if (timeout == null) {
            run();
        } else {
            executeWithTimeout(project);
        }
        
        handleCaughtException();
    } finally {
        cleanupResources(loader);
    }
}

private void setupSystemProperties() throws BuildException {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class loadTargetClass(Project project, String classname, AntClassLoader loader) 
        throws BuildException {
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

private Class loadClassWithCustomLoader(Project project, String classname) 
        throws BuildException, ClassNotFoundException {
    AntClassLoader loader = project.createClassLoader(classpath);
    loader.setParent(project.getCoreLoader());
    loader.setParentFirst(false);
    loader.addJavaLibraries();
    loader.setIsolated(true);
    loader.setThreadContextLoader();
    loader.forceLoadClass(classname);
    return Class.forName(classname, true, loader);
}

private void validateMainMethod(Class target, String classname) throws BuildException {
    try {
        main = target.getMethod("main", new Class[] {String[].class});
        if (main == null) {
            throw new BuildException("Could not find main() method in " + classname);
        }
        if ((main.getModifiers() & Modifier.STATIC) == 0) {
            throw new BuildException("main() method in " + classname
                + " is not declared static");
        }
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname);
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
        if (caught instanceof BuildException) {
            throw (BuildException) caught;
        } else if (caught instanceof SecurityException) {
            throw (SecurityException) caught;
        } else if (caught instanceof ThreadDeath) {
            throw (ThreadDeath) caught;
        } else {
            throw new BuildException(caught);
        }
    }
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