// Refactored ExecuteJava class
public class ExecuteJava {
    private Commandline javaCommand;
    private Path classpath;
    private CommandlineJava.SysProperties sysProperties;
    private Permissions perm;
    private Method main;
    private Long timeout;
    private Throwable caught;
    private boolean timedOut;
    private Thread thread;
    private AntClassLoader loader; // Moved loader to a class-level field

    public void execute(Project project) throws BuildException {
        final String classname = javaCommand.getExecutable();

        try {
            setupSystemProperties();
            Class target = loadTargetClass(project, classname);
            validateMainMethod(target, classname);

            if (timeout == null) {
                run();
            } else {
                executeWithTimeout(project);
            }

            handleExecutionExceptions();
        } catch (Throwable e) {
            handleThrowable(e);
        } finally {
            cleanupResources();
        }
    }

    private void setupSystemProperties() {
        if (sysProperties != null) {
            sysProperties.setSystem();
        }
    }

    private Class loadTargetClass(Project project, String classname) throws ClassNotFoundException {
        if (classpath == null) {
            return Class.forName(classname);
        } else {
            loader = createClassLoader(project); // Assign loader to the class-level field
            return Class.forName(classname, true, loader);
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
        } catch (NoSuchMethodException e) {
            throw new BuildException("Could not find main() method in " + classname);
        }

        if ((main.getModifiers() & Modifier.STATIC) == 0) {
            throw new BuildException("main() method in " + classname + " is not declared static");
        }
    }

    private void executeWithTimeout(Project project) throws InterruptedException {
        thread = new Thread(this, "ExecuteJava");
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
    }

    private void waitForCompletion(Project project, Watchdog watchdog) throws InterruptedException {
        try {
            wait();
        } catch (InterruptedException e) {
            // Ignore
        }

        if (timedOut) {
            project.log("Timeout: sub-process interrupted", Project.MSG_WARN);
        } else {
            thread = null;
            watchdog.stop();
        }
    }

    private void handleExecutionExceptions() throws BuildException {
        if (caught != null) {
            if (caught instanceof BuildException) {
                throw (BuildException) caught;
            } else {
                throw new BuildException(caught);
            }
        }
    }

    private void handleThrowable(Throwable e) throws BuildException {
        if (e instanceof BuildException) {
            throw (BuildException) e;
        } else if (e instanceof SecurityException) {
            throw (SecurityException) e;
        } else if (e instanceof ThreadDeath) {
            throw (ThreadDeath) e;
        } else {
            throw new BuildException(e);
        }
    }

    private void cleanupResources() {
        if (loader != null) {
            loader.resetThreadContextLoader();
            loader.cleanup();
            loader = null; // Clear the reference to avoid memory leaks
        }
        if (sysProperties != null) {
            sysProperties.restoreSystem();
        }
    }
}