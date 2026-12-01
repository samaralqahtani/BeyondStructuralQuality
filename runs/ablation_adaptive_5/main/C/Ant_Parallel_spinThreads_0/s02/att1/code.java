private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = createTaskRunnables(nestedTasks);
    TaskRunnable[] running =
        new TaskRunnable[Math.min(runnables.length, numThreads)];
    TaskRunnable[] daemons = createDaemonRunnables();
    ThreadGroup group = new ThreadGroup("parallel");

    stillRunning = true;
    timedOut = false;

    boolean interrupted;
    synchronized (semaphore) {
        startThreads(group, daemons);
        interrupted = runTasks(group, runnables, running);

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    checkExecutionStatus(interrupted);
    checkTaskExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables(Vector tasks) {
    TaskRunnable[] runnables = new TaskRunnable[tasks.size()];
    int index = 0;

    for (Enumeration e = tasks.elements(); e.hasMoreElements();) {
        runnables[index++] = new TaskRunnable((Task) e.nextElement());
    }

    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    if (daemonTasks == null || daemonTasks.tasks.size() == 0) {
        return null;
    }

    TaskRunnable[] runnables =
        new TaskRunnable[daemonTasks.tasks.size()];

    for (int i = 0; i < runnables.length; i++) {
        runnables[i] =
            new TaskRunnable((Task) daemonTasks.tasks.get(i));
    }

    return runnables;
}

private boolean runTasks(ThreadGroup group, TaskRunnable[] runnables,
                         TaskRunnable[] running) {
    startThreads(group, running, runnables);

    if (timeout != 0) {
        startTimeoutThread();
    }

    try {
        scheduleRemainingTasks(group, runnables, running, running.length);
        waitForRunningTasks(running);
        return false;
    } catch (InterruptedException e) {
        return true;
    }
}

private void startThreads(ThreadGroup group, TaskRunnable[] runnables) {
    if (runnables == null) {
        return;
    }

    for (int i = 0; i < runnables.length; i++) {
        Thread thread = new Thread(group, runnables[i]);
        thread.setDaemon(true);
        thread.start();
    }
}

private void startThreads(ThreadGroup group, TaskRunnable[] running,
                          TaskRunnable[] runnables) {
    for (int i = 0; i < running.length; i++) {
        running[i] = runnables[i];
        new Thread(group, running[i]).start();
    }
}

private void startTimeoutThread() {
    Thread timeoutThread = new Thread() {
        public synchronized void run() {
            try {
                wait(timeout);
                signalTimeout();
            } catch (InterruptedException e) {
                // Ignore timeout thread interruption.
            }
        }
    };
    timeoutThread.start();
}

private void signalTimeout() {
    synchronized (semaphore) {
        stillRunning = false;
        timedOut = true;
        semaphore.notifyAll();
    }
}

private void scheduleRemainingTasks(ThreadGroup group,
                                    TaskRunnable[] runnables,
                                    TaskRunnable[] running,
                                    int nextTask)
    throws InterruptedException {

    while (nextTask < runnables.length && stillRunning) {
        int slot = findAvailableSlot(running);

        if (slot < 0) {
            semaphore.wait();
        } else {
            running[slot] = runnables[nextTask++];
            new Thread(group, running[slot]).start();
        }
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

    while (stillRunning && hasRunningTasks(running)) {
        semaphore.wait();
    }

    if (stillRunning) {
        stillRunning = false;
    }
}

private boolean hasRunningTasks(TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        if (running[i] != null && !running[i].isFinished()) {
            return true;
        }
    }
    return false;
}

private void checkExecutionStatus(boolean interrupted)
    throws BuildException {

    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }
}

private void checkTaskExceptions(TaskRunnable[] daemons,
                                 TaskRunnable[] runnables)
    throws BuildException {

    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;

    processExceptions(daemons);
    processExceptions(runnables);

    if (numExceptions == 1) {
        throwFirstException();
    }
    if (numExceptions > 1) {
        throw new BuildException(exceptionMessage.toString(), firstLocation);
    }
}

private void throwFirstException() throws BuildException {
    if (firstException instanceof BuildException) {
        throw (BuildException) firstException;
    }
    throw new BuildException(firstException);
}