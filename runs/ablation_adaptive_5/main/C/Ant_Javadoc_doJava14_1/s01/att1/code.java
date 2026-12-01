private void doJava14(Commandline toExecute) {
    addTagArguments(toExecute);
    addSourceArgument(toExecute);

    if (linksource && doclet == null) {
        addArgument(toExecute, "-linksource");
    }
    if (noqualifier != null && doclet == null) {
        addArgument(toExecute, "-noqualifier", noqualifier);
    }
}

private void addTagArguments(Commandline toExecute) {
    for (Enumeration e = tags.elements(); e.hasMoreElements();) {
        Object tag = e.nextElement();
        if (tag instanceof TagArgument) {
            addTagArgument(toExecute, (TagArgument) tag);
        } else {
            addTagletArgument(toExecute, (ExtensionInfo) tag);
        }
    }
}

private void addTagArgument(Commandline toExecute, TagArgument tag) {
    File tagDir = tag.getDir(getProject());
    if (tagDir == null) {
        addArgument(toExecute, "-tag", tag.getParameter());
        return;
    }

    DirectoryScanner scanner = tag.getDirectoryScanner(getProject());
    String[] files = scanner.getIncludedFiles();
    for (int i = 0; i < files.length; i++) {
        addTagDefinitions(toExecute, new File(tagDir, files[i]));
    }
}

private void addTagDefinitions(Commandline toExecute, File tagFile) {
    try {
        BufferedReader reader = new BufferedReader(new FileReader(tagFile));
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                addArgument(toExecute, "-tag", line);
            }
        } finally {
            reader.close();
        }
    } catch (IOException ioe) {
        throw new BuildException(
            "Couldn't read tag file from " + tagFile.getAbsolutePath(), ioe);
    }
}

private void addTagletArgument(Commandline toExecute,
                               ExtensionInfo tagletInfo) {
    addArgument(toExecute, "-taglet", tagletInfo.getName());

    Path path = tagletInfo.getPath();
    if (path == null) {
        return;
    }

    Path tagletPath = path.concatSystemClasspath("ignore");
    if (tagletPath.size() != 0) {
        addArgument(toExecute, "-tagletpath");
        toExecute.createArgument().setPath(tagletPath);
    }
}

private void addSourceArgument(Commandline toExecute) {
    String sourceArg = source;
    if (sourceArg == null) {
        sourceArg = getProject().getProperty(MagicNames.BUILD_JAVAC_SOURCE);
    }
    if (sourceArg != null) {
        addArgument(toExecute, "-source", sourceArg);
    }
}

private void addArgument(Commandline commandline, String argument) {
    commandline.createArgument().setValue(argument);
}

private void addArgument(Commandline commandline, String option,
                         String value) {
    addArgument(commandline, option);
    addArgument(commandline, value);
}