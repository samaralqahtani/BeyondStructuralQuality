public class Rpm extends Task {

    // ... other class members ...

    private OutputStream outputstream;
    private OutputStream errorstream;

    public void execute() throws BuildException {
        Commandline toExecute = setupCommandline();

        ExecuteStreamHandler streamhandler = setupStreamHandler();

        Execute exe = getExecute(toExecute, streamhandler);
        try {
            log("Building the RPM based on the " + specFile + " file");
            int returncode = exe.execute();
            if (Execute.isFailure(returncode)) {
                handleExecuteFailure(toExecute, returncode);
            }
        } catch (IOException e) {
            throw new BuildException(e, getLocation());
        } finally {
            FileUtils.close(outputstream);
            FileUtils.close(errorstream);
        }
    }

    // ... other refactored methods ...
}