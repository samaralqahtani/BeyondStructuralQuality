private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createRunnables(nestedTasks);
    TaskRunnable[] daemons = createDaemonRunnables();
    
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    synchronized (semaphore) {
        // Memory barrier - ensure data visibility
    }

    synchronized (semaphore) {
        try {
            // Start daemon threads if any
            startDaemonThreads(daemons);
            
            // Execute main tasks with thread limiting
            interrupted = executeMainTasks(runnables, numTasks);
            
        } catch (InterruptedException ie) {
            interrupted = true;
        } finally {
            // Cleanup running threads if needed
            if (!timedOut && !failOnAny) {
                killAll(createRunningArray(runnables, numTasks));
            }
        }
    }

    handleExecutionCompletion(interrupted);
    
    // Process exceptions from all threads
    processAllExceptions(daemons, runnables);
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

private TaskRunnable[] createRunningArray(TaskRunnable[] runnables, int numTasks) {
    final int maxRunning = Math.min(numTasks, numThreads);
    return new TaskRunnable[maxRunning];
}

private void startDaemonThreads(TaskRunnable[] daemons) {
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

private boolean executeMainTasks(TaskRunnable[] runnables, int numTasks) 
        throws InterruptedException {
    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    ThreadGroup group = new ThreadGroup("parallel");
    int threadNumber = 0;
    boolean interrupted = false;

    // Start timeout thread if configured
    if (timeout != 0) {
        startTimeoutThread();
    }

    try {
        // Start initial batch of threads
        threadNumber = startInitialThreads(running, runnables, group, maxRunning);
        
        // Execute remaining threads with slot management
        threadNumber = executeRemainingThreads(running, runnables, group, 
                                              threadNumber, numTasks, maxRunning);
        
        // Wait for all threads to complete
        waitForCompletion(running, maxRunning);
        
    } catch (InterruptedException ie) {
        interrupted = true;
    }
    
    return interrupted;
}

private void startTimeoutThread() {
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

private int startInitialThreads(TaskRunnable[] running, TaskRunnable[] runnables, 
                               ThreadGroup group, int maxRunning) {
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
    return maxRunning;
}

private int executeRemainingThreads(TaskRunnable[] running, TaskRunnable[] runnables, 
                                   ThreadGroup group, int threadNumber, 
                                   int numTasks, int maxRunning) 
        throws InterruptedException {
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
    return threadNumber;
}

private void waitForCompletion(TaskRunnable[] running, int maxRunning) 
        throws InterruptedException {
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

private void handleExecutionCompletion(boolean interrupted) {
    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }
}

private void processAllExceptions(TaskRunnable[] daemons, TaskRunnable[] runnables) {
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