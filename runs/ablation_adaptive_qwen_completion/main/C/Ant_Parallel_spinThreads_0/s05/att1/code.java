private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createRunnables(numTasks);
    TaskRunnable[] running = initializeRunningArray(numTasks);
    TaskRunnable[] daemons = initializeDaemons();
    
    prepareExecution();
    
    boolean interrupted = false;
    int threadNumber = 0;
    
    synchronized (semaphore) {
        startDaemonThreads(daemons, runnables, running, threadNumber);
        threadNumber = startMainThreadBatch(running, runnables, threadNumber);
        
        if (timeout != 0) {
            startTimeoutThread();
        }

        try {
            threadNumber = processRemainingTasks(threadNumber, numTasks, running, runnables);
            waitForAllThreadsToFinish(running);
        } catch (InterruptedException ie) {
            interrupted = true;
        }

        if (!timedOut && !failOnAny) {
            killAll(running);
        }
    }

    handleExecutionResults(interrupted);
}

private TaskRunnable[] createRunnables(int numTasks) {
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] initializeRunningArray(int numTasks) {
    final int maxRunning = numTasks < numThreads ? numTasks : numThreads;
    return new TaskRunnable[maxRunning];
}

private TaskRunnable[] initializeDaemons() {
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        return new TaskRunnable[daemonTasks.tasks.size()];
    }
    return null;
}

private void prepareExecution() {
    stillRunning = true;
    timedOut = false;
    
    synchronized (semaphore) {
        // When we leave this block we can be sure all data is really
        // stored in main memory before the new threads start, the new
        // threads will for sure load the data from main memory.
        //
        // This probably is slightly paranoid.
    }
}

private void startDaemonThreads(TaskRunnable[] daemons, TaskRunnable[] runnables, 
                               TaskRunnable[] running, int threadNumber) {
    ThreadGroup group = new ThreadGroup("parallel");
    
    if (daemons != null) {
        for (int i = 0; i < daemons.length; ++i) {
            daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
            Thread daemonThread = new Thread(group, daemons[i]);
            daemonThread.setDaemon(true);
            daemonThread.start();
        }
    }
}

private int startMainThreadBatch(TaskRunnable[] running, TaskRunnable[] runnables, int threadNumber) {
    ThreadGroup group = new ThreadGroup("parallel");
    int maxRunning = running.length;
    
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[threadNumber++];
        Thread thread = new Thread(group, running[i]);
        thread.start();
    }
    return threadNumber;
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

private int processRemainingTasks(int threadNumber, int numTasks, TaskRunnable[] running, 
                                 TaskRunnable[] runnables) throws InterruptedException {
    outer: while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < running.length; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(new ThreadGroup("parallel"), running[i]);
                thread.start();
                continue outer;
            }
        }
        semaphore.wait();
    }
    return threadNumber;
}

private void waitForAllThreadsToFinish(TaskRunnable[] running) throws InterruptedException {
    outer: while (stillRunning) {
        for (int i = 0; i < running.length; ++i) {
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

    // now did any of the threads throw an exception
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