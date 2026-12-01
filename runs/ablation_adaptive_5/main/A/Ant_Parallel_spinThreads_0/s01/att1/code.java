private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = createTaskRunnables();
    TaskRunnable[] running =
        new TaskRunnable[Math.min(runnables.length, numThreads)];
    TaskRunnable[] daemons = createDaemonRunnables();
    ThreadGroup group = new ThreadGroup("parallel");

    stillRunning = true;
    timedOut = false;

    boolean interrupted;
    synchronized (semaphore) {
        startDaemons(group, daemons);
        startInitialTasks(group, runnables, running);
        startTimeoutThread();

        interrupted = waitForTasks(group, runnables, running);

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    validateExecutionState(interrupted);
    processTaskExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables() {
    TaskRunnable[] runnables = new TaskRunnable[nestedTasks.size()];
    int index = 0;

    for (Enumeration tasks = nestedTasks.elements(); tasks.hasMoreElements();) {
        runnables[index++] = new TaskRunnable((Task) tasks.nextElement());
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

private void startDaemons(ThreadGroup group, TaskRunnable[] daemons) {
    if (daemons == null) {
        return;
    }

    for (int i = 0; i < daemons.length; i++) {
        Thread thread = new Thread(group, daemons[i]);
        thread.setDaemon(true);
        thread.start();
    }
}

private void startInitialTasks(ThreadGroup group,
                               TaskRunnable[] runnables,
                               TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        running[i] = runnables[i];
        startThread(group, running[i]);
    }
}

private void startTimeoutThread() {
    if (timeout == 0) {
        return;
    }

    Thread timeoutThread = new Thread() {
        public synchronized void run() {
            try {
                wait(timeout);
                synchronized (semaphore) {
                    stillRunning = false;
                    timedOut = true;
                    semaphore.notifyAll();
                }
            } catch (InterruptedException ignored) {
                // Timeout was cancelled.
            }
        }
    };
    timeoutThread.start();
}

private boolean waitForTasks(ThreadGroup group,
                             TaskRunnable[] runnables,
                             TaskRunnable[] running) {
    try {
        scheduleRemainingTasks(group, runnables, running, running.length);
        waitForRunningTasks(running);
        return false;
    } catch (InterruptedException ex) {
        return true;
    }
}

private void scheduleRemainingTasks(ThreadGroup group,
                                    TaskRunnable[] runnables,
                                    TaskRunnable[] running,
                                    int nextTask)
    throws InterruptedException {

    while (nextTask < runnables.length && stillRunning) {
        int availableSlot = findAvailableSlot(running);

        if (availableSlot < 0) {
            semaphore.wait();
            continue;
        }

        running[availableSlot] = runnables[nextTask++];
        startThread(group, running[availableSlot]);
    }
}

private int findAvailableSlot(TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        if (running[i] == null || running[i].isFinished()) {
            return i;
        }
    }
    return -1;
}

private void waitForRunningTasks(TaskRunnable[] running)
    throws InterruptedException {

    while (stillRunning && hasUnfinishedTask(running)) {
        semaphore.wait();
    }

    stillRunning = false;
}

private boolean hasUnfinishedTask(TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        if (running[i] != null && !running[i].isFinished()) {
            return true;
        }
    }
    return false;
}

private void startThread(ThreadGroup group, TaskRunnable runnable) {
    new Thread(group, runnable).start();
}

private void validateExecutionState(boolean interrupted)
    throws BuildException {

    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }
}

private void processTaskExceptions(TaskRunnable[] daemons,
                                   TaskRunnable[] runnables)
    throws BuildException {

    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;

    processExceptions(daemons);
    processExceptions(runnables);

    if (numExceptions == 1) {
        throwSingleException();
    }
    if (numExceptions > 1) {
        throw new BuildException(exceptionMessage.toString(), firstLocation);
    }
}

private void throwSingleException() throws BuildException {
    if (firstException instanceof BuildException) {
        throw (BuildException) firstException;
    }
    throw new BuildException(firstException);
}