private void doJava14(Commandline toExecute) {
    addTagArguments(toExecute);
    addSourceArgument(toExecute);
    addStandardJava14Arguments(toExecute);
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
        addOption(toExecute, "-tag", tag.getParameter());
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
        readTagDefinitions(toExecute, tagFile);
    } catch (IOException ioe) {
        throw new BuildException(
            "Couldn't read tag file from " + tagFile.getAbsolutePath(),
            ioe);
    }
}

private void readTagDefinitions(Commandline toExecute, File tagFile)
    throws IOException {
    BufferedReader reader = new BufferedReader(new FileReader(tagFile));
    IOException failure = null;

    try {
        String line;
        while ((line = reader.readLine()) != null) {
            addOption(toExecute, "-tag", line);
        }
    } catch (IOException ioe) {
        failure = ioe;
    } finally {
        try {
            reader.close();
        } catch (IOException ioe) {
            if (failure == null) {
                failure = ioe;
            }
        }
    }

    if (failure != null) {
        throw failure;
    }
}

private void addTagletArgument(Commandline toExecute,
                               ExtensionInfo tagletInfo) {
    addOption(toExecute, "-taglet", tagletInfo.getName());

    Path path = tagletInfo.getPath();
    if (path == null) {
        return;
    }

    Path tagletPath = path.concatSystemClasspath("ignore");
    if (tagletPath.size() > 0) {
        toExecute.createArgument().setValue("-tagletpath");
        toExecute.createArgument().setPath(tagletPath);
    }
}

private void addSourceArgument(Commandline toExecute) {
    String sourceArg = source;
    if (sourceArg == null) {
        sourceArg = getProject().getProperty(MagicNames.BUILD_JAVAC_SOURCE);
    }
    if (sourceArg != null) {
        addOption(toExecute, "-source", sourceArg);
    }
}

private void addStandardJava14Arguments(Commandline toExecute) {
    if (doclet != null) {
        return;
    }

    if (linksource) {
        toExecute.createArgument().setValue("-linksource");
    }
    if (noqualifier != null) {
        addOption(toExecute, "-noqualifier", noqualifier);
    }
}

private void addOption(Commandline toExecute, String option, String value) {
    toExecute.createArgument().setValue(option);
    toExecute.createArgument().setValue(value);
}