private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = initializeRunnables(numTasks);
    TaskRunnable[] running = initializeRunningThreads(numTasks);
    ThreadGroup group = new ThreadGroup("parallel");
    TaskRunnable[] daemons = initializeDaemonThreads(group);

    synchronized (semaphore) {
        startDaemonThreads(group, daemons);
        startInitialThreads(group, runnables, running);

        if (timeout != 0) {
            startTimeoutThread();
        }

        try {
            manageThreadExecution(runnables, running, group);
        } catch (InterruptedException ie) {
            handleInterruptedExecution();
        }
    }

    processThreadResults(daemons, runnables);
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

private TaskRunnable[] initializeRunningThreads(int numTasks) {
    final int maxRunning = Math.min(numTasks, numThreads);
    return new TaskRunnable[maxRunning];
}

private TaskRunnable[] initializeDaemonThreads(ThreadGroup group) {
    if (daemonTasks != null && !daemonTasks.tasks.isEmpty()) {
        TaskRunnable[] daemons = new TaskRunnable[daemonTasks.tasks.size()];
        for (int i = 0; i < daemons.length; i++) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
        }
        return daemons;
    }
    return null;
}

private void startDaemonThreads(ThreadGroup group, TaskRunnable[] daemons) {
    if (daemons != null) {
        for (TaskRunnable daemon : daemons) {
            Thread daemonThread = new Thread(group, daemon);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void startInitialThreads(ThreadGroup group, TaskRunnable[] runnables, TaskRunnable[] running) {
    int threadNumber = 0;
    for (int i = 0; i < running.length; i++) {
        running[i] = runnables[threadNumber++];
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
        } catch (InterruptedException ignored) {
        }
    });
    timeoutThread.start();
}

private void manageThreadExecution(TaskRunnable[] runnables, TaskRunnable[] running, ThreadGroup group) throws InterruptedException {
    int threadNumber = running.length;
    while (threadNumber < runnables.length && stillRunning) {
        manageAvailableSlots(runnables, running, group, threadNumber);
        threadNumber++;
    }
    waitForThreadsToFinish(running);
}

private void manageAvailableSlots(TaskRunnable[] runnables, TaskRunnable[] running, ThreadGroup group, int threadNumber) throws InterruptedException {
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

private void handleInterruptedExecution() throws BuildException {
    if (!timedOut && !failOnAny) {
        killAll(running);
    }
    throw new BuildException("Parallel execution interrupted.");
}

private void processThreadResults(TaskRunnable[] daemons, TaskRunnable[] runnables) throws BuildException {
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
        throwSingleException();
    } else if (numExceptions > 1) {
        throw new BuildException(exceptionMessage.toString(), firstLocation);
    }
}

private void throwSingleException() throws BuildException {
    if (firstException instanceof BuildException) {
        throw (BuildException) firstException;
    } else {
        throw new BuildException(firstException);
    }
}