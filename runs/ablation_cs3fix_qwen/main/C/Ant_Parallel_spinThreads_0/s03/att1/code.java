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
            // Memory barrier - see original comments
        }

        synchronized (semaphore) {
            startDaemonThreads(daemons, runnables, running, maxRunning, numTasks);
            
            interrupted = waitForCompletion(runnables, running, maxRunning, numTasks);
            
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

    private void startDaemonThreads(TaskRunnable[] daemons, TaskRunnable[] runnables, 
                                  TaskRunnable[] running, int maxRunning, int numTasks) {
        ThreadGroup group = new ThreadGroup("parallel");
        
        // Start daemon threads
        if (daemons != null) {
            for (int i = 0; i < daemons.length; ++i) {
                daemons[i] = new TaskRunnable((Task) daemonTasks.tasks.get(i));
                Thread daemonThread = new Thread(group, daemons[i]);
                daemonThread.setDaemon(true);
                daemonThread.start();
            }
        }

        // Start timeout thread if needed
        if (timeout != 0) {
            startTimeoutThread(group);
        }

        // Start initial batch of threads
        for (int i = 0; i < maxRunning && i < numTasks; ++i) {
            running[i] = runnables[i];
            Thread thread = new Thread(group, running[i]);
            thread.start();
        }
    }

    private void startTimeoutThread(ThreadGroup group) {
        Thread timeoutThread = new Thread(group, new Runnable() {
            public void run() {
                try {
                    Thread.sleep(timeout);
                    synchronized (semaphore) {
                        stillRunning = false;
                        timedOut = true;
                        semaphore.notifyAll();
                    }
                } catch (InterruptedException e) {
                    // ignore
                }
            }
        });
        timeoutThread.start();
    }

    private boolean waitForCompletion(TaskRunnable[] runnables, TaskRunnable[] running, 
                                    int maxRunning, int numTasks) {
        boolean interrupted = false;
        int threadNumber = maxRunning;
        
        try {
            // Find available running slots for remaining threads
            while (threadNumber < numTasks && stillRunning) {
                boolean foundSlot = false;
                for (int i = 0; i < maxRunning; i++) {
                    if (running[i] == null || running[i].isFinished()) {
                        if (threadNumber < numTasks) {
                            running[i] = runnables[threadNumber++];
                            Thread thread = new Thread(new ThreadGroup("parallel"), running[i]);
                            thread.start();
                            foundSlot = true;
                            break;
                        }
                    }
                }
                
                if (!foundSlot && stillRunning) {
                    semaphore.wait();
                }
            }

            // Wait for all threads to finish
            while (stillRunning) {
                boolean anyRunning = false;
                for (int i = 0; i < maxRunning; ++i) {
                    if (running[i] != null && !running[i].isFinished()) {
                        anyRunning = true;
                        break;
                    }
                }
                
                if (anyRunning && stillRunning) {
                    semaphore.wait();
                } else {
                    stillRunning = false;
                }
            }
        } catch (InterruptedException ie) {
            interrupted = true;
        }
        
        return interrupted;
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