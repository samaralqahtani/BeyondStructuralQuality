private void spinThreads() throws BuildException {
    TaskRunnable[] runnables = initializeRunnables();
    TaskRunnable[] running = initializeRunningArray(runnables);
    TaskRunnable[] daemons = initializeDaemons();
    
    executeThreads(runnables, running, daemons);
    handleCompletion(daemons, runnables);
}

private TaskRunnable[] initializeRunnables() {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] initializeRunningArray(TaskRunnable[] runnables) {
    final int numTasks = nestedTasks.size();
    final int maxRunning = numTasks < numThreads ? numTasks : numThreads;
    return new TaskRunnable[maxRunning];
}

private TaskRunnable[] initializeDaemons() {
    TaskRunnable[] daemons = null;
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        daemons = new TaskRunnable[daemonTasks.tasks.size()];
    }
    return daemons;
}

private void executeThreads(TaskRunnable[] runnables, TaskRunnable[] running, TaskRunnable[] daemons) 
        throws BuildException {
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;
    
    synchronized (semaphore) {
        // Memory synchronization block
    }
    
    synchronized (semaphore) {
        try {
            startDaemonThreads(daemons);
            startInitialThreads(runnables, running);
            
            if (timeout != 0) {
                startTimeoutThread();
            }
            
            manageThreadExecution(runnables, running);
            waitForAllThreads(running);
            
        } catch (InterruptedException ie) {
            interrupted = true;
        } finally {
            if (!timedOut && !failOnAny) {
                killAll(running);
            }
        }
    }
    
    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
    if (timedOut) {
        throw new BuildException("Parallel execution timed out");
    }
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

private void startInitialThreads(TaskRunnable[] runnables, TaskRunnable[] running) {
    ThreadGroup group = new ThreadGroup("parallel");
    int threadNumber = 0;
    final int maxRunning = running.length;
    
    for (int i = 0; i < maxRunning; ++i) {
        running[i] = runnables[threadNumber++];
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

private void manageThreadExecution(TaskRunnable[] runnables, TaskRunnable[] running) 
        throws InterruptedException {
    int threadNumber = running.length;
    final int numTasks = nestedTasks.size();
    final int maxRunning = running.length;
    
    outer: while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                ThreadGroup group = new ThreadGroup("parallel");
                Thread thread = new Thread(group, running[i]);
                thread.start();
                continue outer;
            }
        }
        semaphore.wait();
    }
}

private void waitForAllThreads(TaskRunnable[] running) throws InterruptedException {
    final int maxRunning = running.length;
    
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

private void handleCompletion(TaskRunnable[] daemons, TaskRunnable[] runnables) {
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