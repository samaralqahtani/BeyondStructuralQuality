public void execute(Project project) throws BuildException {
    final String className = javaCommand.getExecutable();
    AntClassLoader loader = null;

    try {
        setSystemProperties();

        loader = createClassLoader(project);
        Class target = loadTargetClass(className, loader);
        main = findMainMethod(target, className);

        executeTarget(project);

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

private void setSystemProperties() {
    if (sysProperties != null) {
        sysProperties.setSystem();
    }
}

private AntClassLoader createClassLoader(Project project) {
    if (classpath == null) {
        return null;
    }

    AntClassLoader loader = project.createClassLoader(classpath);
    loader.setParent(project.getCoreLoader());
    loader.setParentFirst(false);
    loader.addJavaLibraries();
    loader.setIsolated(true);
    loader.setThreadContextLoader();
    return loader;
}

private Class loadTargetClass(String className, AntClassLoader loader) {
    try {
        if (loader == null) {
            return Class.forName(className);
        }

        loader.forceLoadClass(className);
        return Class.forName(className, true, loader);
    } catch (ClassNotFoundException e) {
        throw new BuildException(
            "Could not find " + className
                + ". Make sure you have it in your classpath"
        );
    }
}

private java.lang.reflect.Method findMainMethod(
        Class target, String className) throws NoSuchMethodException {
    java.lang.reflect.Method method =
        target.getMethod("main", new Class[] {String[].class});

    if ((method.getModifiers() & Modifier.STATIC) == 0) {
        throw new BuildException(
            "main() method in " + className + " is not declared static"
        );
    }

    return method;
}

private void executeTarget(Project project) {
    if (timeout == null) {
        run();
        return;
    }

    executeTargetWithTimeout(project);
}

private void executeTargetWithTimeout(Project project) {
    thread = new Thread(this, "ExecuteJava");

    Task currentThreadTask =
        project.getThreadTask(Thread.currentThread());
    project.registerThreadTask(thread, currentThreadTask);

    thread.setDaemon(true);

    Watchdog watchdog = new Watchdog(timeout.longValue());
    watchdog.addTimeoutObserver(this);

    synchronized (this) {
        thread.start();
        watchdog.start();
        waitForTarget();

        if (timedOut) {
            project.log(
                "Timeout: sub-process interrupted",
                Project.MSG_WARN
            );
        } else {
            thread = null;
            watchdog.stop();
        }
    }
}

private void waitForTarget() {
    try {
        wait();
    } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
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