private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = initializeRunnables(numTasks);
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    ThreadGroup group = new ThreadGroup("parallel");

    TaskRunnable[] daemons = initializeDaemonRunnables(group);

    synchronized (semaphore) {
        startDaemonThreads(daemons, group);
        startInitialThreads(runnables, running, maxRunning, group);

        if (timeout != 0) {
            startTimeoutThread();
        }

        try {
            manageThreads(runnables, running, maxRunning, numTasks);
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    handlePostExecution(interrupted, daemons, runnables);
}

private TaskRunnable[] initializeRunnables(int numTasks) {
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] initializeDaemonRunnables(ThreadGroup group) {
    if (daemonTasks == null || daemonTasks.tasks.isEmpty()) {
        return null;
    }
    TaskRunnable[] daemons = new TaskRunnable[daemonTasks.tasks.size()];
    for (int i = 0; i < daemons.length; ++i) {
        daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
    }
    return daemons;
}

private void startDaemonThreads(TaskRunnable[] daemons, ThreadGroup group) {
    if (daemons == null) {
        return;
    }
    for (TaskRunnable daemon : daemons) {
        Thread daemonThread = new Thread(group, daemon);
        daemonThread.setDaemon(true);
        daemonThread.start();
    }
}

private void startInitialThreads(TaskRunnable[] runnables, TaskRunnable[] running, int maxRunning, ThreadGroup group) {
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
}

private void startTimeoutThread() {
    Thread timeoutThread = new Thread(() -> {
        try {
            synchronized (this) {
                wait(timeout);
            }
            synchronized (semaphore) {
                stillRunning = false;
                timedOut = true;
                semaphore.notifyAll();
            }
        } catch (InterruptedException e) {
            // ignore
        }
    });
    timeoutThread.start();
}

private void manageThreads(TaskRunnable[] runnables, TaskRunnable[] running, int maxRunning, int numTasks) throws InterruptedException {
    int threadNumber = maxRunning;

    while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(new ThreadGroup("parallel"), running[i]);
                thread.start();
                break;
            }
        }
        semaphore.wait();
    }

    waitForThreadsToFinish(running, maxRunning);
}

private void waitForThreadsToFinish(TaskRunnable[] running, int maxRunning) throws InterruptedException {
    while (stillRunning) {
        boolean allFinished = true;
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                allFinished = false;
                semaphore.wait();
                break;
            }
        }
        if (allFinished) {
            stillRunning = false;
        }
    }
}

private void handlePostExecution(boolean interrupted, TaskRunnable[] daemons, TaskRunnable[] runnables) throws BuildException {
    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }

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