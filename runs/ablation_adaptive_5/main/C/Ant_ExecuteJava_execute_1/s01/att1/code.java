public void execute(Project project) throws BuildException {
    final String classname = javaCommand.getExecutable();
    AntClassLoader loader = null;

    try {
        setSystemProperties();

        if (classpath != null) {
            loader = createClassLoader(project);
        }

        Class target = loadTargetClass(classname, loader);
        main = findMainMethod(target, classname);
        invokeMain(project);
        rethrowCaughtException();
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
    AntClassLoader loader = project.createClassLoader(classpath);
    loader.setParent(project.getCoreLoader());
    loader.setParentFirst(false);
    loader.addJavaLibraries();
    loader.setIsolated(true);
    loader.setThreadContextLoader();
    return loader;
}

private Class loadTargetClass(String classname, AntClassLoader loader) {
    try {
        if (loader == null) {
            return Class.forName(classname);
        }

        loader.forceLoadClass(classname);
        return Class.forName(classname, true, loader);
    } catch (ClassNotFoundException e) {
        throw new BuildException("Could not find " + classname + "."
            + " Make sure you have it in your classpath");
    }
}

private Method findMainMethod(Class target, String classname)
        throws NoSuchMethodException {
    Method mainMethod =
        target.getMethod("main", new Class[] {String[].class});

    if (mainMethod == null) {
        throw new BuildException("Could not find main() method in "
            + classname);
    }

    if ((mainMethod.getModifiers() & Modifier.STATIC) == 0) {
        throw new BuildException("main() method in " + classname
            + " is not declared static");
    }

    return mainMethod;
}

private void invokeMain(Project project) {
    if (timeout == null) {
        run();
        return;
    }

    executeWithTimeout(project);
}

private void executeWithTimeout(Project project) {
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
        waitForExecution();

        if (timedOut) {
            project.log("Timeout: sub-process interrupted",
                        Project.MSG_WARN);
        } else {
            thread = null;
            watchdog.stop();
        }
    }
}

private void waitForExecution() {
    try {
        wait();
    } catch (InterruptedException e) {
        // Ignore interruption to preserve the original execution behavior.
    }
}

private void rethrowCaughtException() throws Throwable {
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