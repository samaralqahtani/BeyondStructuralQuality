private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = createTaskRunnables();
    TaskRunnable[] running =
        new TaskRunnable[Math.min(runnables.length, numThreads)];
    TaskRunnable[] daemons = createDaemonRunnables();

    stillRunning = true;
    timedOut = false;

    ThreadGroup group = new ThreadGroup("parallel");
    boolean interrupted = executeTasks(group, runnables, running, daemons);

    checkExecutionStatus(interrupted);
    processTaskExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables() {
    TaskRunnable[] runnables = new TaskRunnable[nestedTasks.size()];
    int index = 0;

    for (Enumeration<?> tasks = nestedTasks.elements();
         tasks.hasMoreElements();) {
        runnables[index++] = new TaskRunnable((Task) tasks.nextElement());
    }

    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    if (daemonTasks == null || daemonTasks.tasks.isEmpty()) {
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

private boolean executeTasks(
    ThreadGroup group,
    TaskRunnable[] runnables,
    TaskRunnable[] running,
    TaskRunnable[] daemons) {

    boolean interrupted = false;

    synchronized (semaphore) {
        startDaemonThreads(group, daemons);
        int nextTask = startInitialTasks(group, runnables, running);
        startTimeoutThread();

        try {
            nextTask = startRemainingTasks(
                group, runnables, running, nextTask);
            waitForRunningTasks(running);
        } catch (InterruptedException exception) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    return interrupted;
}

private void startDaemonThreads(
    ThreadGroup group, TaskRunnable[] daemons) {

    if (daemons == null) {
        return;
    }

    for (int i = 0; i < daemons.length; i++) {
        Thread thread = new Thread(group, daemons[i]);
        thread.setDaemon(true);
        thread.start();
    }
}

private int startInitialTasks(
    ThreadGroup group,
    TaskRunnable[] runnables,
    TaskRunnable[] running) {

    int nextTask = 0;

    for (int i = 0; i < running.length; i++) {
        running[i] = runnables[nextTask++];
        startThread(group, running[i]);
    }

    return nextTask;
}

private int startRemainingTasks(
    ThreadGroup group,
    TaskRunnable[] runnables,
    TaskRunnable[] running,
    int nextTask) throws InterruptedException {

    while (nextTask < runnables.length && stillRunning) {
        int availableSlot = findAvailableSlot(running);

        if (availableSlot < 0) {
            semaphore.wait();
            continue;
        }

        running[availableSlot] = runnables[nextTask++];
        startThread(group, running[availableSlot]);
    }

    return nextTask;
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

private void startThread(ThreadGroup group, TaskRunnable runnable) {
    new Thread(group, runnable).start();
}

private void startTimeoutThread() {
    if (timeout == 0) {
        return;
    }

    final long timeoutMillis = timeout;

    Thread timeoutThread = new Thread() {
        public void run() {
            try {
                Thread.sleep(timeoutMillis);

                synchronized (semaphore) {
                    stillRunning = false;
                    timedOut = true;
                    semaphore.notifyAll();
                }
            } catch (InterruptedException exception) {
                // Timeout cancellation requires no further action.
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

private void processTaskExceptions(
    TaskRunnable[] daemons,
    TaskRunnable[] runnables) throws BuildException {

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
        throw new BuildException(
            exceptionMessage.toString(), firstLocation);
    }
}