public void execute() throws org.apache.tools.ant.BuildException {
    validateRepository();

    Commandline commandLine = setupCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();

        log(commandLine.describeCommand(), Project.MSG_VERBOSE);
        executeCommand(commandLine, tmp);

        validateTempFile(tmp);

        createFolders(tmp);
        massagePCLI(tmp, tmp2);

        setupGetCommand(commandLine, tmp2);
        executeGetCommand(commandLine);

    } catch (FileNotFoundException e) {
        throw new BuildException("Failed executing: " + commandLine.toString()
                + ". Exception: " + e.getMessage(), getLocation());
    } catch (IOException e) {
        throw new BuildException("Failed executing: " + commandLine.toString()
                + ". Exception: " + e.getMessage(), getLocation());
    } catch (ParseException e) {
        throw new BuildException("Failed executing: " + commandLine.toString()
                + ". Exception: " + e.getMessage(), getLocation());
    } finally {
        deleteTempFiles(tmp, tmp2);
    }
}

// ... rest of the methods remain the same as in the previous attempt ...