private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    initializeRunnables(runnables);
    
    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    synchronized (semaphore) {
        // Memory barrier synchronization
    }

    synchronized (semaphore) {
        TaskRunnable[] daemons = startDaemonThreads();
        
        ThreadGroup group = new ThreadGroup("parallel");
        startInitialThreads(running, runnables, group, maxRunning);
        
        Thread timeoutThread = null;
        if (timeout != 0) {
            timeoutThread = startTimeoutThread();
            timeoutThread.start();
        }

        try {
            executeRemainingTasks(running, runnables, maxRunning, numTasks);
            waitForAllThreads(running, maxRunning);
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    handleExecutionResults(interrupted, timeoutThread);
}

private void initializeRunnables(TaskRunnable[] runnables) {
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
}

private TaskRunnable[] startDaemonThreads() {
    TaskRunnable[] daemons = null;
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        daemons = new TaskRunnable[daemonTasks.tasks.size()];
        ThreadGroup group = new ThreadGroup("parallel-daemon");
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
    return daemons;
}

private void startInitialThreads(TaskRunnable[] running, TaskRunnable[] runnables, 
                                ThreadGroup group, int maxRunning) {
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
}

private Thread startTimeoutThread() {
    return new Thread() {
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
}

private void executeRemainingTasks(TaskRunnable[] running, TaskRunnable[] runnables,
                                  int maxRunning, int numTasks) throws InterruptedException {
    int threadNumber = maxRunning;
    outer: while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(new ThreadGroup("parallel"), running[i]);
                thread.start();
                continue outer;
            }
        }
        semaphore.wait();
    }
}

private void waitForAllThreads(TaskRunnable[] running, int maxRunning) throws InterruptedException {
    outer: while (stillRunning) {
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                semaphore.wait();
                continue outer;
            }
        }
        stillRunning = false;
    }
}

private void handleExecutionResults(boolean interrupted, Thread timeoutThread) {
    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }

    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;
    
    processExceptions(null); // Process daemon exceptions first
    processExceptions(new TaskRunnable[0]); // Process runnable exceptions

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