private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createRunnables(nestedTasks);
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    TaskRunnable[] daemons = createDaemonRunnables();
    
    synchronized (semaphore) {
        // Memory synchronization block
    }

    synchronized (semaphore) {
        // Start daemon threads
        startDaemonThreads(daemons, running);
        
        // Start initial batch of threads
        startInitialThreads(runnables, running, maxRunning);
        
        // Start timeout thread if needed
        Thread timeoutThread = startTimeoutThreadIfNeeded();

        try {
            // Process remaining threads
            processRemainingThreads(runnables, running, maxRunning, numTasks);
            
            // Wait for all threads to finish
            waitForAllThreadsToFinish(running, maxRunning);
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    handleExecutionResults(interrupted, timeoutThread);
    
    // Process exceptions
    processAndThrowExceptions();
}

private TaskRunnable[] createRunnables(Vector tasks) {
    TaskRunnable[] runnables = new TaskRunnable[tasks.size()];
    int threadNumber = 0;
    for (Enumeration e = tasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        return new TaskRunnable[daemonTasks.tasks.size()];
    }
    return null;
}

private Thread startTimeoutThreadIfNeeded() {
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
        return timeoutThread;
    }
    return null;
}

private void startDaemonThreads(TaskRunnable[] daemons, TaskRunnable[] running) {
    if (daemons != null) {
        ThreadGroup group = new ThreadGroup("parallel");
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void startInitialThreads(TaskRunnable[] runnables, TaskRunnable[] running, int maxRunning) {
    ThreadGroup group = new ThreadGroup("parallel");
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
}

private void processRemainingThreads(TaskRunnable[] runnables, TaskRunnable[] running, 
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

private void waitForAllThreadsToFinish(TaskRunnable[] running, int maxRunning) throws InterruptedException {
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
}

private void processAndThrowExceptions() {
    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;
    
    processExceptions(daemonTasks != null ? createDaemonRunnables() : null);
    processExceptions(createRunnables(nestedTasks));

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