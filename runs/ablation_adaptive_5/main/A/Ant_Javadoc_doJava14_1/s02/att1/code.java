private void doJava14(Commandline commandLine) {
    addTagArguments(commandLine);
    addSourceArgument(commandLine);
    addStandardDocletArguments(commandLine);
}

private void addTagArguments(Commandline commandLine) {
    for (Enumeration elements = tags.elements(); elements.hasMoreElements();) {
        Object element = elements.nextElement();
        if (element instanceof TagArgument) {
            addTagArgument(commandLine, (TagArgument) element);
        } else {
            addTagletArgument(commandLine, (ExtensionInfo) element);
        }
    }
}

private void addTagArgument(Commandline commandLine, TagArgument tagArgument) {
    File tagDirectory = tagArgument.getDir(getProject());
    if (tagDirectory == null) {
        addOption(commandLine, "-tag", tagArgument.getParameter());
        return;
    }

    DirectoryScanner scanner = tagArgument.getDirectoryScanner(getProject());
    String[] includedFiles = scanner.getIncludedFiles();
    for (int i = 0; i < includedFiles.length; i++) {
        addTagDefinitions(commandLine, new File(tagDirectory, includedFiles[i]));
    }
}

private void addTagDefinitions(Commandline commandLine, File tagDefinitionFile) {
    try (BufferedReader reader =
             new BufferedReader(new FileReader(tagDefinitionFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
            addOption(commandLine, "-tag", line);
        }
    } catch (IOException exception) {
        throw new BuildException(
            "Couldn't read tag file from "
                + tagDefinitionFile.getAbsolutePath(),
            exception);
    }
}

private void addTagletArgument(Commandline commandLine,
                               ExtensionInfo tagletInfo) {
    addOption(commandLine, "-taglet", tagletInfo.getName());

    Path configuredPath = tagletInfo.getPath();
    if (configuredPath == null) {
        return;
    }

    Path tagletPath = configuredPath.concatSystemClasspath("ignore");
    if (tagletPath.size() > 0) {
        commandLine.createArgument().setValue("-tagletpath");
        commandLine.createArgument().setPath(tagletPath);
    }
}

private void addSourceArgument(Commandline commandLine) {
    String sourceArgument = source;
    if (sourceArgument == null) {
        sourceArgument =
            getProject().getProperty(MagicNames.BUILD_JAVAC_SOURCE);
    }

    if (sourceArgument != null) {
        addOption(commandLine, "-source", sourceArgument);
    }
}

private void addStandardDocletArguments(Commandline commandLine) {
    if (doclet != null) {
        return;
    }

    if (linksource) {
        commandLine.createArgument().setValue("-linksource");
    }

    if (noqualifier != null) {
        addOption(commandLine, "-noqualifier", noqualifier);
    }
}

private void addOption(Commandline commandLine,
                       String option,
                       String value) {
    commandLine.createArgument().setValue(option);
    commandLine.createArgument().setValue(value);
}