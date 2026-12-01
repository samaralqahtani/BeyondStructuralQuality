public void execute() throws BuildException {
    validateRepository();

    Commandline commandLine = buildCommandLine();

    File tmp = null;
    File tmp2 = null;
    try {
        tmp = createTempFile();
        tmp2 = createTempFile();

        int result = executeCommand(commandLine, tmp);

        validateExecution(result, commandLine, tmp);

        createFolders(tmp);

        massagePCLI(tmp, tmp2);

        commandLine = buildGetCommandLine(tmp2);

        result = executeGetCommand(commandLine);

        validateGetExecution(result, commandLine);
    } catch (FileNotFoundException e) {
        handleException(e, commandLine);
    } catch (IOException e) {
        handleException(e, commandLine);
    } catch (ParseException e) {
        handleException(e, commandLine);
    } finally {
        deleteTempFiles(tmp, tmp2);
    }
}

// The rest of the methods remain the same as in the previous attempt.