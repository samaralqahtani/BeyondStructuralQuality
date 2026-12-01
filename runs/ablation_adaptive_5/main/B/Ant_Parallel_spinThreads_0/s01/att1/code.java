private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = createTaskRunnables(nestedTasks);
    TaskRunnable[] daemons = createDaemonRunnables();
    TaskRunnable[] running =
        new TaskRunnable[Math.min(runnables.length, numThreads)];
    ThreadGroup group = new ThreadGroup("parallel");

    stillRunning = true;
    timedOut = false;

    boolean interrupted = runTasks(group, runnables, running, daemons);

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

private boolean runTasks(ThreadGroup group, TaskRunnable[] runnables,
                         TaskRunnable[] running, TaskRunnable[] daemons) {
    boolean interrupted = false;

    synchronized (semaphore) {
        startDaemons(group, daemons);
        int nextTask = startInitialTasks(group, runnables, running);
        startTimeoutThread();

        try {
            startRemainingTasks(group, runnables, running, nextTask);
            waitForRunningTasks(running);
        } catch (InterruptedException e) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    return interrupted;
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

private int startInitialTasks(ThreadGroup group, TaskRunnable[] runnables,
                              TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        running[i] = runnables[i];
        startThread(group, running[i]);
    }

    return running.length;
}

private void startRemainingTasks(ThreadGroup group,
                                 TaskRunnable[] runnables,
                                 TaskRunnable[] running,
                                 int nextTask)
    throws InterruptedException {

    while (nextTask < runnables.length && stillRunning) {
        int availableSlot = findAvailableSlot(running);

        if (availableSlot < 0) {
            semaphore.wait();
        } else {
            running[availableSlot] = runnables[nextTask++];
            startThread(group, running[availableSlot]);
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

    while (stillRunning && hasUnfinishedTask(running)) {
        semaphore.wait();
    }

    if (stillRunning) {
        stillRunning = false;
    }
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