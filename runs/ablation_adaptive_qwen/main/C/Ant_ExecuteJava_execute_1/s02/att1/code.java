public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;
    
    try {
        setupSystemProperties();
        
        Class target = loadTargetClass(project, classname, loader);
        
        validateMainMethod(target, classname);
        
        executeWithTimeout(project);
        
        handleExecutionResult();
        
    } catch (BuildException e) {
        throw e;
    } catch (SecurityException e) {
        throw e;
    } catch (ThreadDeath e) {
        throw e;
    } catch (Throwable e) {
        throw new BuildException(e);
    } finally {
        cleanupResources(loader);
    }
}

private void setupSystemProperties() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class loadTargetClass(Project project, String classname, AntClassLoader loader) 
        throws BuildException, ClassNotFoundException {
    if (classpath == null) {
        return Class.forName(classname);
    } else {
        loader = project.createClassLoader(classpath);
        loader.setParent(project.getCoreLoader());
        loader.setParentFirst(false);
        loader.addJavaLibraries();
        loader.setIsolated(true);
        loader.setThreadContextLoader();
        loader.forceLoadClass(classname);
        return Class.forName(classname, true, loader);
    }
}

private void validateMainMethod(Class target, String classname) throws BuildException {
    try {
        main = target.getMethod("main", new Class[] {String[].class});
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname);
    }
    
    if (main == null) {
        throw new BuildException("Could not find main() method in " + classname);
    }
    
    if ((main.getModifiers() & Modifier.STATIC) == 0) {
        throw new BuildException("main() method in " + classname + " is not declared static");
    }
}

private void executeWithTimeout(Project project) {
    if (timeout == null) {
        run();
    } else {
        executeWithTimeoutHandling(project);
    }
}

private void executeWithTimeoutHandling(Project project) {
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

private void handleExecutionResult() throws Throwable {
    if (caught != null) {
        throw caught;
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