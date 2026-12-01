private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createRunnables(nestedTasks);
    TaskRunnable[] daemons = createDaemonRunnables();
    
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    ThreadGroup group = new ThreadGroup("parallel");
    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    synchronized (semaphore) {
        startDaemonThreads(group, daemons);
        Thread timeoutThread = startTimeoutThread();
        
        try {
            executeMainThreads(group, runnables, running, maxRunning, numTasks);
        } catch (InterruptedException ie) {
            interrupted = true;
        } finally {
            if (timeoutThread != null) {
                timeoutThread.interrupt();
            }
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    handleExecutionResult(interrupted);
    
    // Process exceptions
    exceptionMessage = new StringBuffer();
    numExceptions = 0;
    firstException = null;
    firstLocation = Location.UNKNOWN_LOCATION;
    processExceptions(daemons);
    processExceptions(runnables);

    throwExceptionsIfAny();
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

private Thread startTimeoutThread() {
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

private void startDaemonThreads(ThreadGroup group, TaskRunnable[] daemons) {
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void executeMainThreads(ThreadGroup group, TaskRunnable[] runnables, 
                               TaskRunnable[] running, int maxRunning, int numTasks) 
                               throws InterruptedException {
    int threadNumber = 0;
    
    // Start initial batch of threads
    for (int i = 0; i < maxRunning && threadNumber < numTasks; ++i) {
        running[i] = runnables[threadNumber++];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }

    // Find available running slots for remaining threads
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
        
        // If no slot found, wait for one to become available
        if (!foundSlot) {
            semaphore.wait();
        }
    }

    // Wait for all threads to finish
    while (stillRunning) {
        boolean allFinished = true;
        for (int i = 0; i < maxRunning; ++i) {
            if (running[i] != null && !running[i].isFinished()) {
                allFinished = false;
                break;
            }
        }
        
        if (allFinished) {
            stillRunning = false;
        } else {
            semaphore.wait();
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
}

private void throwExceptionsIfAny() {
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