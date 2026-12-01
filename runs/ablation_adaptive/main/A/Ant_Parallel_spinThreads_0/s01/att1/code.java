private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createRunnables(numTasks);
    TaskRunnable[] daemons = createDaemons();

    ThreadGroup group = new ThreadGroup("parallel");
    startDaemonThreads(daemons, group);
    startMainThreads(runnables, group);

    checkForExceptions(daemons, runnables);
}

private TaskRunnable[] createRunnables(int numTasks) {
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] createDaemons() {
    TaskRunnable[] daemons = null;
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        daemons = new TaskRunnable[daemonTasks.tasks.size()];
    }
    return daemons;
}

private void startDaemonThreads(TaskRunnable[] daemons, ThreadGroup group) {
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void startMainThreads(TaskRunnable[] runnables, ThreadGroup group) {
    final int maxRunning = runnables.length < numThreads ? runnables.length : numThreads;
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    int threadNumber = 0;
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[threadNumber++];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }

    manageThreads(runnables, running, threadNumber, maxRunning);
}

private void manageThreads(TaskRunnable[] runnables, TaskRunnable[] running, int threadNumber, int maxRunning) {
    boolean interrupted = false;
    try {
        threadNumber = startRemainingThreads(runnables, running, threadNumber, maxRunning);
        waitForThreadsToFinish(running, maxRunning);
    } catch (InterruptedException ie) {
        interrupted = true;
    }

    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }

    if (!timedOut && !failOnAny) {
        killAll(running);
    }
}

private int startRemainingThreads(TaskRunnable[] runnables, TaskRunnable[] running, int threadNumber, int maxRunning) throws InterruptedException {
    while (threadNumber < runnables.length && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(group, running[i]);
                thread.start();
                break;
            }
        }
        semaphore.wait();
    }
    return threadNumber;
}

private void waitForThreadsToFinish(TaskRunnable[] running, int maxRunning) throws InterruptedException {
    while (stillRunning) {
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                semaphore.wait();
                break;
            }
        }
        stillRunning = false;
    }
}

private void checkForExceptions(TaskRunnable[] daemons, TaskRunnable[] runnables) {
    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;
    processExceptions(daemons);
    processExceptions(runnables);

    if (numExceptions == 1) {
        if (firstException instanceof BuildException) {
            throw (BuildException) firstException;
        } else {
            throw new BuildException(firstException);
        }
    } else if (numExceptions > 1) {
        throw new BuildException(exceptionMessage.toString(), firstLocation);
    }
}