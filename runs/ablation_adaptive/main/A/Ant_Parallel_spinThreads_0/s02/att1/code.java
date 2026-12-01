private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createTaskRunnables(numTasks);
    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    TaskRunnable[] daemons = createDaemonRunnables();
    ThreadGroup group = new ThreadGroup("parallel");

    synchronized (semaphore) {
        startDaemonThreads(daemons, group);
        startInitialBatchOfThreads(runnables, running, group, maxRunning);
        startTimeoutThreadIfNeeded();
        runRemainingThreads(runnables, running, numTasks, maxRunning, group);
        waitForAllThreadsToFinish(running, maxRunning);
    }

    handleExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables(int numTasks) {
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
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

private void startInitialBatchOfThreads(TaskRunnable[] runnables, TaskRunnable[] running, ThreadGroup group, int maxRunning) {
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
}

private void startTimeoutThreadIfNeeded() {
    if (timeout != 0) {
        Thread timeoutThread = new Thread() {
            public synchronized void run() {
                try {
                    wait(timeout);
                    synchronized (semaphore) {
                        stillRunning = false;
                        timedOut = true;
                        semaphore.notifyAll();
                    }
                } catch (InterruptedException e) {
                    // ignore
                }
            }
        };
        timeoutThread.start();
    }
}

private void runRemainingThreads(TaskRunnable[] runnables, TaskRunnable[] running, int numTasks, int maxRunning, ThreadGroup group) {
    int threadNumber = maxRunning;
    while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(group, running[i]);
                thread.start();
                break;
            }
        }
    }
}

private void waitForAllThreadsToFinish(TaskRunnable[] running, int maxRunning) {
    while (stillRunning) {
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                continue;
            }
            stillRunning = false;
        }
    }
}

private void handleExceptions(TaskRunnable[] daemons, TaskRunnable[] runnables) {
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