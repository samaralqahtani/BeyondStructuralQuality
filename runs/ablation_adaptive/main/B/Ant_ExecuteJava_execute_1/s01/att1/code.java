public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;
    try {
        setSystemPropertiesIfNotNull();
        Class target = loadClass(project, classname);
        validateMainMethod(classname, target);
        executeThread(project);
        if (caught != null) {
            throw caught;
        }
    } catch (BuildException | SecurityException | ThreadDeath e) {
        throw e;
    } catch (Throwable e) {
        throw new BuildException(e);
    } finally {
        cleanup(loader);
    }
}

private void setSystemPropertiesIfNotNull() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private Class loadClass(Project project, String classname) throws ClassNotFoundException {
    Class target;
    if (classpath == null) {
        target = Class.forName(classname);
    } else {
        AntClassLoader loader = createClassLoader(project);
        loader.forceLoadClass(classname);
        target = Class.forName(classname, true, loader);
    }
    return target;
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

private void validateMainMethod(String classname, Class target) throws NoSuchMethodException {
    main = target.getMethod("main", new Class[]{String[].class});
    if (main == null) {
        throw new BuildException("Could not find main() method in " + classname);
    }
    if ((main.getModifiers() & Modifier.STATIC) == 0) {
        throw new BuildException("main() method in " + classname + " is not declared static");
    }
}

private void executeThread(Project project) {
    if (timeout == null) {
        run();
    } else {
        startThread(project);
    }
}

private void startThread(Project project) {
    thread = new Thread(this, "ExecuteJava");
    Task currentThreadTask = project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);
    thread.setDaemon(true);
    Watchdog w = new Watchdog(timeout.longValue());
    w.addTimeoutObserver(this);
    synchronized (this) {
        thread.start();
        w.start();
        waitForThread(project, w);
    }
}

private void waitForThread(Project project, Watchdog w) {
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