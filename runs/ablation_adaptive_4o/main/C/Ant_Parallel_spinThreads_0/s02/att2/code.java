private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createTaskRunnables(numTasks);
    TaskRunnable[] daemons = createDaemonRunnables();
    ThreadGroup group = new ThreadGroup("parallel");

    synchronized (semaphore) {
        startDaemonThreads(group, daemons);
        TaskRunnable[] running = startInitialThreads(group, runnables, numTasks);
        if (timeout > 0) {
            startTimeoutThread();
        }
        manageThreads(group, runnables, running, numTasks);
    }

    handleExecutionResults(daemons, runnables);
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
    if (daemonTasks == null || daemonTasks.tasks.isEmpty()) {
        return null;
    }
    TaskRunnable[] daemons = new TaskRunnable[daemonTasks.tasks.size()];
    for (int i = 0; i < daemons.length; i++) {
        daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
    }
    return daemons;
}

private void startDaemonThreads(ThreadGroup group, TaskRunnable[] daemons) {
    if (daemons == null) return;
    for (int i = 0; i < daemons.length; i++) {
        Thread daemonThread = new Thread(group, daemons[i]);
        daemonThread.setDaemon(true);
        daemonThread.start();
    }
}

private TaskRunnable[] startInitialThreads(ThreadGroup group, TaskRunnable[] runnables, int numTasks) {
    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    for (int i = 0; i < maxRunning; i++) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
    return running;
}

private void startTimeoutThread() {
    Thread timeoutThread = new Thread(new Runnable() {
        public void run() {
            try {
                synchronized (this) {
                    wait(timeout);
                }
                synchronized (semaphore) {
                    stillRunning = false;
                    timedOut = true;
                    semaphore.notifyAll();
                }
            } catch (InterruptedException ignored) {
            }
        }
    });
    timeoutThread.start();
}

private void manageThreads(ThreadGroup group, TaskRunnable[] runnables, TaskRunnable[] running, int numTasks) throws BuildException {
    int threadNumber = running.length;
    boolean interrupted = false;

    try {
        while (threadNumber < numTasks && stillRunning) {
            assignAvailableSlots(group, runnables, running, threadNumber);
            threadNumber++;
        }
        waitForThreadsToFinish(running);
    } catch (InterruptedException e) {
        interrupted = true;
    }

    if (!timedOut && !failOnAny) {
        killAll(running);
    }

    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }
}

private void assignAvailableSlots(ThreadGroup group, TaskRunnable[] runnables, TaskRunnable[] running, int threadNumber) throws InterruptedException {
    for (int i = 0; i < running.length; i++) {
        if (running[i] == null || running[i].isFinished()) {
            running[i] = runnables[threadNumber];
            Thread thread = new Thread(group, running[i]);
            thread.start();
            return;
        }
    }
    semaphore.wait();
}

private void waitForThreadsToFinish(TaskRunnable[] running) throws InterruptedException {
    while (stillRunning) {
        boolean allFinished = true;
        for (int i = 0; i < running.length; i++) {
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

private void handleExecutionResults(TaskRunnable[] daemons, TaskRunnable[] runnables) throws BuildException {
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