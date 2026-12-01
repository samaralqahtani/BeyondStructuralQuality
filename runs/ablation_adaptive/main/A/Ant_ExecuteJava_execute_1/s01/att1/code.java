public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;
    try {
        setSystemProperties();
        Class target = loadTargetClass(project, classname);
        validateMainMethod(target, classname);
        executeWithTimeout(project);
        handleExceptions();
    } finally {
        cleanup(loader);
    }
}

private void setSystemProperties() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class loadTargetClass(Project project, String classname) throws BuildException {
    Class target;
    try {
        if (classpath == null) {
            target = Class.forName(classname);
        } else {
            target = loadClassWithClassLoader(project, classname);
        }
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + ". Make sure you have it in your classpath");
    }
    return target;
}

private Class loadClassWithClassLoader(Project project, String classname) throws ClassNotFoundException {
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
    main = target.getMethod("main", new Class[]{String[].class});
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
        executeInThread(project);
    }
}

private void executeInThread(Project project) {
    thread = new Thread(this, "ExecuteJava");
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);
    thread.setDaemon(true);
    Watchdog w = new Watchdog(timeout.longValue());
    w.addTimeoutObserver(this);
    synchronized (this) {
        thread.start();
        w.start();
        waitForThread(w);
    }
}

private void waitForThread(Watchdog w) {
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

private void handleExceptions() throws BuildException {
    if (caught != null) {
        throw caught;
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