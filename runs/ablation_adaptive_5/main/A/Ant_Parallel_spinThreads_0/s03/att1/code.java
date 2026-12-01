private void spinThreads() throws BuildException {
    TaskRunnable[] tasks = createTaskRunnables();
    TaskRunnable[] daemons = createDaemonRunnables();
    TaskRunnable[] running =
        new TaskRunnable[Math.min(tasks.length, numThreads)];

    stillRunning = true;
    timedOut = false;

    boolean interrupted = executeTasks(tasks, daemons, running);

    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }

    throwTaskExceptions(daemons, tasks);
}

private TaskRunnable[] createTaskRunnables() {
    TaskRunnable[] runnables = new TaskRunnable[nestedTasks.size()];
    int index = 0;

    for (Enumeration elements = nestedTasks.elements();
         elements.hasMoreElements();) {
        runnables[index++] = new TaskRunnable((Task) elements.nextElement());
    }

    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    if (daemonTasks == null || daemonTasks.tasks.isEmpty()) {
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

private boolean executeTasks(TaskRunnable[] tasks,
                             TaskRunnable[] daemons,
                             TaskRunnable[] running) {
    ThreadGroup group = new ThreadGroup("parallel");

    synchronized (semaphore) {
        startDaemonThreads(group, daemons);
        int nextTask = startInitialThreads(group, tasks, running);
        startTimeoutThread();

        boolean interrupted = waitForTasks(
            group, tasks, running, nextTask);

        if (!timedOut && !failOnAny) {
            killAll(running);
        }

        return interrupted;
    }
}

private void startDaemonThreads(ThreadGroup group,
                                TaskRunnable[] daemons) {
    if (daemons == null) {
        return;
    }

    for (int i = 0; i < daemons.length; i++) {
        startThread(group, daemons[i], true);
    }
}

private int startInitialThreads(ThreadGroup group,
                                TaskRunnable[] tasks,
                                TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        running[i] = tasks[i];
        startThread(group, running[i], false);
    }

    return running.length;
}

private void startThread(ThreadGroup group,
                         TaskRunnable runnable,
                         boolean daemon) {
    Thread thread = new Thread(group, runnable);
    thread.setDaemon(daemon);
    thread.start();
}

private void startTimeoutThread() {
    if (timeout == 0) {
        return;
    }

    Thread timeoutThread = new Thread() {
        public synchronized void run() {
            try {
                wait(timeout);
                signalTimeout();
            } catch (InterruptedException ignored) {
                // Timeout was cancelled.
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

private boolean waitForTasks(ThreadGroup group,
                             TaskRunnable[] tasks,
                             TaskRunnable[] running,
                             int nextTask) {
    try {
        scheduleRemainingTasks(group, tasks, running, nextTask);
        waitForRunningTasks(running);
        return false;
    } catch (InterruptedException exception) {
        return true;
    }
}

private void scheduleRemainingTasks(ThreadGroup group,
                                    TaskRunnable[] tasks,
                                    TaskRunnable[] running,
                                    int nextTask)
        throws InterruptedException {
    while (nextTask < tasks.length && stillRunning) {
        int availableSlot = findAvailableSlot(running);

        if (availableSlot < 0) {
            semaphore.wait();
            continue;
        }

        running[availableSlot] = tasks[nextTask++];
        startThread(group, running[availableSlot], false);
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
    while (stillRunning && hasRunningTask(running)) {
        semaphore.wait();
    }

    if (stillRunning) {
        stillRunning = false;
    }
}

private boolean hasRunningTask(TaskRunnable[] running) {
    for (int i = 0; i < running.length; i++) {
        if (running[i] != null && !running[i].isFinished()) {
            return true;
        }
    }

    return false;
}

private void throwTaskExceptions(TaskRunnable[] daemons,
                                 TaskRunnable[] tasks)
        throws BuildException {
    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;

    processExceptions(daemons);
    processExceptions(tasks);

    if (numExceptions == 1) {
        throwSingleException();
    }

    if (numExceptions > 1) {
        throw new BuildException(
            exceptionMessage.toString(), firstLocation);
    }
}

private void throwSingleException() throws BuildException {
    if (firstException instanceof BuildException) {
        throw (BuildException) firstException;
    }

    throw new BuildException(firstException);
}