private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createTaskRunnables(nestedTasks, numTasks);
    stillRunning = true;
    timedOut = false;

    TaskRunnable[] daemons = createDaemonRunnables();
    startDaemonThreads(daemons);

    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    ThreadGroup group = new ThreadGroup("parallel");

    startInitialThreads(runnables, running, group, maxRunning);

    if (timeout != 0) {
        startTimeoutThread();
    }

    try {
        manageThreads(runnables, running, group, maxRunning);
    } catch (InterruptedException e) {
        handleInterruptedExecution();
    }

    if (!timedOut && !failOnAny) {
        killAll(running);
    }

    handleExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables(Vector<Task> tasks, int numTasks) {
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    int threadNumber = 0;
    for (Enumeration<Task> e = tasks.elements(); e.hasMoreElements(); threadNumber++) {
        runnables[threadNumber] = new TaskRunnable(e.nextElement());
    }
    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    if (daemonTasks == null || daemonTasks.tasks.isEmpty()) {
        return null;
    }
    TaskRunnable[] daemons = new TaskRunnable[daemonTasks.tasks.size()];
    for (int i = 0; i < daemons.length; i++) {
        daemons[i] = new TaskRunnable(daemonTasks.tasks.get(i));
    }
    return daemons;
}

private void startDaemonThreads(TaskRunnable[] daemons) {
    if (daemons == null) return;

    ThreadGroup group = new ThreadGroup("parallel-daemons");
    for (TaskRunnable daemon : daemons) {
        Thread daemonThread = new Thread(group, daemon);
        daemonThread.setDaemon(true);
        daemonThread.start();
    }
}

private void startInitialThreads(TaskRunnable[] runnables, TaskRunnable[] running, ThreadGroup group, int maxRunning) {
    for (int i = 0; i < maxRunning; i++) {
        running[i] = runnables[i];
        new Thread(group, running[i]).start();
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
        } catch (InterruptedException ignored) {
        }
    });
    timeoutThread.start();
}

private void manageThreads(TaskRunnable[] runnables, TaskRunnable[] running, ThreadGroup group, int maxRunning) throws InterruptedException {
    int threadNumber = maxRunning;

    synchronized (semaphore) {
        while (threadNumber < runnables.length && stillRunning) {
            for (int i = 0; i < maxRunning; i++) {
                if (running[i] == null || running[i].isFinished()) {
                    running[i] = runnables[threadNumber++];
                    new Thread(group, running[i]).start();
                    break;
                }
            }
            semaphore.wait();
        }

        while (stillRunning) {
            boolean allFinished = true;
            for (TaskRunnable task : running) {
                if (task != null && !task.isFinished()) {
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
}

private void handleInterruptedExecution() throws BuildException {
    throw new BuildException("Parallel execution interrupted.");
}

private void handleExceptions(TaskRunnable[] daemons, TaskRunnable[] runnables) throws BuildException {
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