private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = initializeRunnables(numTasks);
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    ThreadGroup group = new ThreadGroup("parallel");
    TaskRunnable[] daemons = initializeDaemons();

    synchronized (semaphore) {
        startDaemonThreads(daemons, group);
        startInitialBatchOfThreads(runnables, running, group, maxRunning);
        startTimeoutThread();

        try {
            findAvailableRunningSlotsForRemainingThreads(runnables, running, numTasks, maxRunning);
            checkIfAllThreadsFinished(running, maxRunning);
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }

    processExceptionsAndThrowIfAny(daemons, runnables);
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

private TaskRunnable[] initializeDaemons() {
    TaskRunnable[] daemons = null;
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        daemons = new TaskRunnable[daemonTasks.tasks.size()];
    }
    return daemons;
}

private void startDaemonThreads(TaskRunnable[] daemons, ThreadGroup group) {
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread =  new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void startInitialBatchOfThreads(TaskRunnable[] runnables, TaskRunnable[] running, ThreadGroup group, int maxRunning) {
    int threadNumber = 0;
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[threadNumber++];
        Thread thread =  new Thread(group, running[i]);
        thread.start();
    }
}

private void startTimeoutThread() {
    if (timeout != 0) {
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
                    // ignore
                }
            }
        };
        timeoutThread.start();
    }
}

private void findAvailableRunningSlotsForRemainingThreads(TaskRunnable[] runnables, TaskRunnable[] running, int numTasks, int maxRunning) throws InterruptedException {
    int threadNumber = maxRunning;
    outer: while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(group, running[i]);
                thread.start();
                continue outer;
            }
        }
        semaphore.wait();
    }
}

private void checkIfAllThreadsFinished(TaskRunnable[] running, int maxRunning) throws InterruptedException {
    outer2: while (stillRunning) {
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                semaphore.wait();
                continue outer2;
            }
        }
        stillRunning = false;
    }
}

private void processExceptionsAndThrowIfAny(TaskRunnable[] daemons, TaskRunnable[] runnables) throws BuildException {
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