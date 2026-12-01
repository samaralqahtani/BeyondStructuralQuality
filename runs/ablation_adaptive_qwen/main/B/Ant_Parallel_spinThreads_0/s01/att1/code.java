private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createRunnables(nestedTasks);
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    TaskRunnable[] daemons = createDaemonRunnables();
    ThreadGroup group = new ThreadGroup("parallel");

    synchronized (semaphore) {
        // Memory barrier - ensure all data is visible to new threads
    }

    synchronized (semaphore) {
        // Start daemon threads
        startDaemonThreads(daemons, group);

        // Start initial batch of main threads
        startInitialThreads(runnables, running, group, maxRunning);

        // Start timeout thread if needed
        if (timeout != 0) {
            startTimeoutThread();
        }

        try {
            // Process remaining threads
            processRemainingThreads(runnables, running, group, maxRunning, numTasks);
            
            // Wait for all threads to finish
            waitForAllThreads(running, maxRunning);
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    handleExecutionResults(interrupted);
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

private void startDaemonThreads(TaskRunnable[] daemons, ThreadGroup group) {
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void startInitialThreads(TaskRunnable[] runnables, TaskRunnable[] running, 
                                ThreadGroup group, int maxRunning) {
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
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

private void processRemainingThreads(TaskRunnable[] runnables, TaskRunnable[] running,
                                   ThreadGroup group, int maxRunning, int numTasks) 
                                   throws InterruptedException {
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

private void waitForAllThreads(TaskRunnable[] running, int maxRunning) 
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

private void handleExecutionResults(boolean interrupted) {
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
    
    processExceptions(null); // Process daemons first
    processExceptions(new TaskRunnable[0]); // Process runnables
    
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