public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = setupCommandLine();

    File tmp = null;
    File tmp2 = null;
    FileOutputStream fos = null;
    try {
        tmp = createTempFile();
        fos = new FileOutputStream(tmp);
        tmp2 = createTempFile();
        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        int result = executeCommand(commandLine, fos);
        validateExecutionResult(result, commandLine);

        validateTempFileExistence(tmp);

        log("Creating folders", Project.MSG_INFO);
        createFolders(tmp);

        massagePCLI(tmp, tmp2);

        commandLine = setupGetCommandLine(commandLine, tmp2);
        log("Getting files", Project.MSG_INFO);
        result = runCmd(commandLine,
            new LogStreamHandler(this, Project.MSG_INFO, Project.MSG_WARN));
        validateExecutionResult(result, commandLine);

    } catch (FileNotFoundException e) {
        handleException(commandLine, e);
    } catch (IOException e) {
        handleException(commandLine, e);
    } catch (ParseException e) {
        handleException(commandLine, e);
    } finally {
        FileUtils.close(fos);
        if (tmp != null) {
            tmp.delete();
        }
        if (tmp2 != null) {
            tmp2.delete();
        }
    }
}

private void handleException(Commandline commandLine, Exception e) {
    String msg = "Failed executing: " + commandLine.toString()
        + ". Exception: " + e.getMessage();
    throw new BuildException(msg, getLocation());
}

// Other methods remain the same as in the previous attempt