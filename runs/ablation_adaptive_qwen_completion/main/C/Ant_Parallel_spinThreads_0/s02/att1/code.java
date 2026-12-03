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
            executeTasksWithLimiting(runnables, numTasks);
            
            // Handle timeout if configured
            Thread timeoutThread = startTimeoutThreadIfConfigured();
            
            // Wait for completion
            waitForCompletion(runnables);
            
            if (timeoutThread != null) {
                timeoutThread.interrupt();
            }
            
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(runnables);
        }
    }

    handleExecutionResult(interrupted);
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

private void startDaemonThreads(TaskRunnable[] daemons) {
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(new ThreadGroup("parallel"), daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void executeTasksWithLimiting(TaskRunnable[] runnables, int numTasks) throws InterruptedException {
    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];
    int threadNumber = 0;
    ThreadGroup group = new ThreadGroup("parallel");

    // Start initial batch of threads
    for (int i = 0; i < maxRunning && threadNumber < numTasks; ++i) {
        running[i] = runnables[threadNumber++];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }

    // Process remaining threads
    while (threadNumber < numTasks && stillRunning) {
        boolean foundSlot = false;
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(group, running[i]);
                thread.start();
                foundSlot = true;
                break;
            }
        }
        
        if (!foundSlot) {
            semaphore.wait();
        }
    }
}

private Thread startTimeoutThreadIfConfigured() {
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

private void waitForCompletion(TaskRunnable[] running) throws InterruptedException {
    final int maxRunning = running.length;
    boolean allFinished = false;
    
    while (stillRunning && !allFinished) {
        allFinished = true;
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                allFinished = false;
                semaphore.wait();
                break;
            }
        }
    }
}

private void handleExecutionResult(boolean interrupted) {
    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }

    // Process exceptions
    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;
    
    // Exception processing would go here
}