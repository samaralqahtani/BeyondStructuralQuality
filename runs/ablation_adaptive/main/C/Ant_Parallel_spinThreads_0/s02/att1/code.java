private void spinThreads() throws BuildException {
    final int numTasks = nestedTasks.size();
    TaskRunnable[] runnables = createTaskRunnables(numTasks);
    stillRunning = true;
    timedOut = false;
    boolean interrupted = false;

    final int maxRunning = Math.min(numTasks, numThreads);
    TaskRunnable[] running = new TaskRunnable[maxRunning];

    ThreadGroup group = new ThreadGroup("parallel");
    TaskRunnable[] daemons = createDaemonRunnables();

    startDaemonThreads(group, daemons);
    startInitialThreads(group, running, runnables);

    if (timeout != 0) {
        startTimeoutThread();
    }

    try {
        findAvailableRunningSlots(runnables, running, maxRunning, numTasks);
        checkRunningThreads(running, maxRunning);
    } catch (InterruptedException ie) {
        interrupted = true;
    }

    if (!timedOut && !failOnAny) {
        killAll(running);
    }

    handleInterruptedException(interrupted);
    handleTimeoutException();

    processAllExceptions(daemons, runnables);
}

private TaskRunnable[] createTaskRunnables(int numTasks) {
    TaskRunnable[] runnables = new TaskRunnable[numTasks];
    int threadNumber = 0;
    for (Enumeration e = nestedTasks.elements(); e.hasMoreElements(); threadNumber++) {
        Task nestedTask = (Task) e.nextElement();
        runnables[threadNumber] = new TaskRunnable(nestedTask);
    }
    return runnables;
}

private TaskRunnable[] createDaemonRunnables() {
    TaskRunnable[] daemons = null;
    if (daemonTasks != null && daemonTasks.tasks.size() != 0) {
        daemons = new TaskRunnable[daemonTasks.tasks.size()];
    }
    return daemons;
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

private void startInitialThreads(ThreadGroup group, TaskRunnable[] running, TaskRunnable[] runnables) {
    for (int i = 0; i < running.length; ++i) {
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

private void findAvailableRunningSlots(TaskRunnable[] runnables, TaskRunnable[] running, int maxRunning, int numTasks) throws InterruptedException {
    int threadNumber = maxRunning;
    outer: while (threadNumber < numTasks && stillRunning) {
        for (int i = 0; i < maxRunning; i++) {
            if (running[i] == null || running[i].isFinished()) {
                running[i] = runnables[threadNumber++];
                Thread thread = new Thread(running[i]);
                thread.start();
                continue outer;
            }
        }
        semaphore.wait();
    }
}

private void checkRunningThreads(TaskRunnable[] running, int maxRunning) throws InterruptedException {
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

private void handleInterruptedException(boolean interrupted) {
    if (interrupted) {
        throw new BuildException("Parallel execution interrupted.");
    }
}

private void handleTimeoutException() {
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