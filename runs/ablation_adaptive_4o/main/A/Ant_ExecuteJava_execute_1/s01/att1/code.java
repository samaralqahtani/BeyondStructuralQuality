public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;

    try {
        setupSystemProperties();
        Class<?> targetClass = loadTargetClass(project, classname);
        Method mainMethod = validateMainMethod(targetClass, classname);
        executeMainMethod(project, mainMethod);
    } catch (BuildException | SecurityException | ThreadDeath e) {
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

private Class<?> loadTargetClass(Project project, String classname) throws ClassNotFoundException, BuildException {
    if (classpath == null) {
        return Class.forName(classname);
    } else {
        AntClassLoader loader = createClassLoader(project);
        try {
            loader.forceLoadClass(classname);
            return Class.forName(classname, true, loader);
        } finally {
            cleanupClassLoader(loader);
        }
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

private void cleanupClassLoader(AntClassLoader loader) {
    if (loader != null) {
        loader.resetThreadContextLoader();
        loader.cleanup();
    }
}

private Method validateMainMethod(Class<?> targetClass, String classname) throws BuildException {
    try {
        Method main = targetClass.getMethod("main", String[].class);
        if (main == null || (main.getModifiers() & Modifier.STATIC) == 0) {
            throw new BuildException("main() method in " + classname + " is not declared static or not found.");
        }
        return main;
    } catch (NoSuchMethodException e) {
        throw new BuildException("Could not find main() method in " + classname, e);
    }
}

private void executeMainMethod(Project project, Method mainMethod) throws Throwable {
    if (timeout == null) {
        runMainMethod(mainMethod);
    } else {
        executeWithTimeout(project, mainMethod);
    }
}

private void runMainMethod(Method mainMethod) throws Throwable {
    try {
        mainMethod.invoke(null, (Object) new String[0]);
    } catch (InvocationTargetException e) {
        throw e.getTargetException();
    }
}

private void executeWithTimeout(Project project, Method mainMethod) throws Throwable {
    thread = new Thread(() -> {
        try {
            runMainMethod(mainMethod);
        } catch (Throwable t) {
            caught = t;
        }
    }, "ExecuteJava");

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

    if (caught != null) {
        throw caught;
    }
}

private void waitForCompletion(Project project, Watchdog watchdog) {
    try {
        wait();
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }

    if (timedOut) {
        project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
    } else {
        thread = null;
        watchdog.stop();
    }
}

private void cleanupResources(AntClassLoader loader) {
    cleanupClassLoader(loader);
    if (sysProperties != null) {
        sysProperties.restoreSystem();
    }
}