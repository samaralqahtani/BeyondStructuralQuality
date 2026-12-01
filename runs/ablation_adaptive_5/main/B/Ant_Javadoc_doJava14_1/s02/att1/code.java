private void doJava14(Commandline toExecute) {
    addTagArguments(toExecute);
    addSourceArgument(toExecute);
    addStandardDocletArguments(toExecute);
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
        addArgumentPair(toExecute, "-tag", tag.getParameter());
        return;
    }

    DirectoryScanner scanner = tag.getDirectoryScanner(getProject());
    String[] files = scanner.getIncludedFiles();
    for (int i = 0; i < files.length; i++) {
        addTagsFromFile(toExecute, new File(tagDir, files[i]));
    }
}

private void addTagsFromFile(Commandline toExecute, File tagFile) {
    BufferedReader reader = null;
    try {
        reader = new BufferedReader(new FileReader(tagFile));
        String line;
        while ((line = reader.readLine()) != null) {
            addArgumentPair(toExecute, "-tag", line);
        }
    } catch (IOException ioe) {
        throw new BuildException(
            "Couldn't read tag file from " + tagFile.getAbsolutePath(), ioe);
    } finally {
        closeTagFile(reader, tagFile);
    }
}

private void closeTagFile(BufferedReader reader, File tagFile) {
    if (reader == null) {
        return;
    }

    try {
        reader.close();
    } catch (IOException ioe) {
        throw new BuildException(
            "Couldn't close tag file " + tagFile.getAbsolutePath(), ioe);
    }
}

private void addTagletArgument(Commandline toExecute,
                               ExtensionInfo tagletInfo) {
    addArgumentPair(toExecute, "-taglet", tagletInfo.getName());

    Path path = tagletInfo.getPath();
    if (path == null) {
        return;
    }

    Path tagletPath = path.concatSystemClasspath("ignore");
    if (tagletPath.size() != 0) {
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
        addArgumentPair(toExecute, "-source", sourceArg);
    }
}

private void addStandardDocletArguments(Commandline toExecute) {
    if (doclet != null) {
        return;
    }

    addArgIf(linksource, "-linksource");
    if (noqualifier != null) {
        addArgumentPair(toExecute, "-noqualifier", noqualifier);
    }
}

private void addArgumentPair(Commandline toExecute, String option,
                             String value) {
    toExecute.createArgument().setValue(option);
    toExecute.createArgument().setValue(value);
}