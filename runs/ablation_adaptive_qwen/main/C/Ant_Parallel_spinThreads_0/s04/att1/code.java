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
        // Memory barrier - ensures data visibility
    }

    synchronized (semaphore) {
        try {
            startDaemonThreads(daemons, running);
            startInitialThreads(runnables, running, maxRunning);
            
            Thread timeoutThread = null;
            if (timeout != 0) {
                timeoutThread = startTimeoutThread();
            }

            processRemainingTasks(runnables, running, maxRunning, numTasks);
            waitForAllThreads(running, maxRunning);
            
            if (timeoutThread != null) {
                timeoutThread.interrupt();
            }
            
        } catch (InterruptedException ie) {
            interrupted = true;
        } finally {
            cleanupThreads(running, daemons);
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

private void startDaemonThreads(TaskRunnable[] daemons, TaskRunnable[] running) {
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(new ThreadGroup("parallel"), daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private void startInitialThreads(TaskRunnable[] runnables, TaskRunnable[] running, 
                                int maxRunning) {
    ThreadGroup group = new ThreadGroup("parallel");
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[i];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
}

private Thread startTimeoutThread() {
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

private void processRemainingTasks(TaskRunnable[] runnables, TaskRunnable[] running, 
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

private void cleanupThreads(TaskRunnable[] running, TaskRunnable[] daemons) {
    if (!timedOut && !failOnAny) {
        killAll(running);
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