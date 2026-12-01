public void execute(Project project) throws BuildException {
    AntClassLoader loader = null;
    try {
        prepareSystemProperties();
        Class<?> target = loadTargetClass(project, classname, loader);
        validateMainMethod(target, classname);
        
        executeWithTimeout(project);
        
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

private void prepareSystemProperties() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class<?> loadTargetClass(Project project, String classname, AntClassLoader loader) 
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

private void validateMainMethod(Class<?> target, String classname) throws BuildException {
    try {
        main = target.getMethod("main", new Class[]{String[].class});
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

private void executeWithTimeout(Project project) throws InterruptedException {
    if (timeout == null) {
        run();
    } else {
        executeWithTimeoutHandling(project);
    }
}

private void executeWithTimeoutHandling(Project project) throws InterruptedException {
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
        handleTimeoutCompletion(project, w);
    }
}

private void handleTimeoutCompletion(Project project, Watchdog w) {
    if (timedOut) {
        project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
    } else {
        thread = null;
        w.stop();
    }
}

private void cleanup(AntClassLoader loader) {
    if (loader != null) {
        loader.resetThreadContextLoader();
        loader.cleanup();
        loader = null;
    }
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}