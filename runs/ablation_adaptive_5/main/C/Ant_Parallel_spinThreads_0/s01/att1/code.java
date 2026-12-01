private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = createTaskRunnables(nestedTasks);
    TaskRunnable[] daemons = createDaemonRunnables();
    int maxRunning = Math.min(runnables.length, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    ThreadGroup group = new ThreadGroup("parallel");
    boolean interrupted = false;

    stillRunning = true;
    timedOut = false;

    synchronized (semaphore) {
        startThreads(group, daemons, true);
        int nextTask = startInitialThreads(group, runnables, running);

        startTimeoutThread();

        try {
            runRemainingTasks(group, runnables, running, nextTask);
            waitForRunningTasks(running);
        } catch (InterruptedException e) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    checkExecutionStatus(interrupted);
    processTaskExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables(List tasks) {
    TaskRunnable[] runnables = new TaskRunnable[tasks.size()];

    for (int i = 0; i < tasks.size(); i++) {
        runnables[i] = new TaskRunnable((Task) tasks.get(i));
    }

    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    if (daemonTasks == null || daemonTasks.tasks.size() == 0) {
        return null;
    }

    return createTaskRunnables(daemonTasks.tasks);
}

private void startThreads(ThreadGroup group, TaskRunnable[] runnables,
                          boolean daemon) {
    if (runnables == null) {
        return;
    }

    for (int i = 0; i < runnables.length; i++) {
        startThread(group, runnables[i], daemon);
    }
}

private void startThread(ThreadGroup group, TaskRunnable runnable,
                         boolean daemon) {
    Thread thread = new Thread(group, runnable);
    thread.setDaemon(daemon);
    thread.start();
}

private int startInitialThreads(ThreadGroup group,
                                TaskRunnable[] runnables,
                                TaskRunnable[] running) {
    int nextTask = 0;

    while (nextTask < running.length) {
        running[nextTask] = runnables[nextTask];
        startThread(group, running[nextTask], false);
        nextTask++;
    }

    return nextTask;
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
                // Ignore timeout-thread interruption.
            }
        }
    };
    timeoutThread.start();
}

private void runRemainingTasks(ThreadGroup group,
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
            startThread(group, running[availableSlot], false);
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