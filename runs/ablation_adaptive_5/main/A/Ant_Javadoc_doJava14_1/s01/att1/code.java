private void doJava14(Commandline toExecute) {
    addTagArguments(toExecute);
    addSourceArgument(toExecute);
    addStandardDocletArguments(toExecute);
}

private void addTagArguments(Commandline commandLine) {
    for (Enumeration<?> elements = tags.elements(); elements.hasMoreElements();) {
        addTagArgument(commandLine, elements.nextElement());
    }
}

private void addTagArgument(Commandline commandLine, Object element) {
    if (element instanceof TagArgument) {
        addTagDefinition(commandLine, (TagArgument) element);
        return;
    }

    addTaglet(commandLine, (ExtensionInfo) element);
}

private void addTagDefinition(Commandline commandLine, TagArgument tagArgument) {
    File tagDirectory = tagArgument.getDir(getProject());
    if (tagDirectory == null) {
        addOption(commandLine, "-tag", tagArgument.getParameter());
        return;
    }

    DirectoryScanner scanner = tagArgument.getDirectoryScanner(getProject());
    String[] includedFiles = scanner.getIncludedFiles();

    for (String includedFile : includedFiles) {
        addTagDefinitionsFromFile(
            commandLine,
            new File(tagDirectory, includedFile)
        );
    }
}

private void addTagDefinitionsFromFile(
    Commandline commandLine,
    File tagDefinitionFile
) {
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
            exception
        );
    }
}

private void addTaglet(
    Commandline commandLine,
    ExtensionInfo tagletInfo
) {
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

private void addOption(
    Commandline commandLine,
    String option,
    String value
) {
    commandLine.createArgument().setValue(option);
    commandLine.createArgument().setValue(value);
}