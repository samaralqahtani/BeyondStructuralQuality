private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = createTaskRunnables(nestedTasks);
    TaskRunnable[] running =
        new TaskRunnable[Math.min(runnables.length, numThreads)];
    TaskRunnable[] daemons = createDaemonRunnables();
    ThreadGroup group = new ThreadGroup("parallel");
    boolean interrupted = false;

    stillRunning = true;
    timedOut = false;

    synchronized (semaphore) {
        startThreads(group, daemons, true);
        startTimeoutThread();

        try {
            runTasks(group, runnables, running);
        } catch (InterruptedException e) {
            interrupted = true;
        }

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

    TaskRunnable[] daemons =
        new TaskRunnable[daemonTasks.tasks.size()];

    for (int i = 0; i < daemons.length; i++) {
        daemons[i] =
            new TaskRunnable((Task) daemonTasks.tasks.get(i));
    }

    return daemons;
}

private void startThreads(ThreadGroup group, TaskRunnable[] tasks,
                          boolean daemon) {
    if (tasks == null) {
        return;
    }

    for (int i = 0; i < tasks.length; i++) {
        Thread thread = new Thread(group, tasks[i]);
        thread.setDaemon(daemon);
        thread.start();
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
            } catch (InterruptedException e) {
                // Ignore timeout thread interruption.
            }
        }
    };
    timeoutThread.start();
}

private void runTasks(ThreadGroup group, TaskRunnable[] tasks,
                      TaskRunnable[] running)
    throws InterruptedException {

    int nextTask = startInitialTasks(group, tasks, running);

    while (nextTask < tasks.length && stillRunning) {
        int availableSlot = findAvailableSlot(running);

        if (availableSlot < 0) {
            semaphore.wait();
        } else {
            running[availableSlot] = tasks[nextTask++];
            new Thread(group, running[availableSlot]).start();
        }
    }

    waitForRunningTasks(running);
}

private int startInitialTasks(ThreadGroup group, TaskRunnable[] tasks,
                              TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        running[i] = tasks[i];
        new Thread(group, running[i]).start();
    }

    return running.length;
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

    while (stillRunning) {
        if (allTasksFinished(running)) {
            stillRunning = false;
        } else {
            semaphore.wait();
        }
    }
}

private boolean allTasksFinished(TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        if (running[i] != null && !running[i].isFinished()) {
            return false;
        }
    }

    return true;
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
        if (firstException instanceof BuildException) {
            throw (BuildException) firstException;
        }
        throw new BuildException(firstException);
    }

    if (numExceptions > 1) {
        throw new BuildException(exceptionMessage.toString(),
                                 firstLocation);
    }
}