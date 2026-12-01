private void doJava14(Commandline toExecute) {
    for (Object element : tags.elements()) {
        if (element instanceof TagArgument) {
            handleTagArgument(toExecute, (TagArgument) element);
        } else {
            handleExtensionInfo(toExecute, (ExtensionInfo) element);
        }
    }

    handleSourceArg(toExecute);
    handleLinksource(toExecute);
    handleNoqualifier(toExecute);
}

private void handleTagArgument(Commandline toExecute, TagArgument ta) {
    File tagDir = ta.getDir(getProject());
    if (tagDir == null) {
        addTagArgument(toExecute, ta.getParameter());
    } else {
        handleTagFileset(toExecute, ta, tagDir);
    }
}

private void handleTagFileset(Commandline toExecute, TagArgument ta, File tagDir) {
    DirectoryScanner tagDefScanner = ta.getDirectoryScanner(getProject());
    String[] files = tagDefScanner.getIncludedFiles();
    for (String file : files) {
        File tagDefFile = new File(tagDir, file);
        addTagFromFile(toExecute, tagDefFile);
    }
}

private void addTagArgument(Commandline toExecute, String value) {
    toExecute.createArgument().setValue("-tag");
    toExecute.createArgument().setValue(value);
}

private void addTagFromFile(Commandline toExecute, File tagDefFile) {
    try (BufferedReader in = new BufferedReader(new FileReader(tagDefFile))) {
        String line;
        while ((line = in.readLine()) != null) {
            addTagArgument(toExecute, line);
        }
    } catch (IOException ioe) {
        throw new BuildException("Couldn't read tag file from " + tagDefFile.getAbsolutePath(), ioe);
    }
}

private void handleExtensionInfo(Commandline toExecute, ExtensionInfo tagletInfo) {
    toExecute.createArgument().setValue("-taglet");
    toExecute.createArgument().setValue(tagletInfo.getName());
    if (tagletInfo.getPath() != null) {
        handleTagletPath(toExecute, tagletInfo);
    }
}

private void handleTagletPath(Commandline toExecute, ExtensionInfo tagletInfo) {
    Path tagletPath = tagletInfo.getPath().concatSystemClasspath("ignore");
    if (tagletPath.size() != 0) {
        toExecute.createArgument().setValue("-tagletpath");
        toExecute.createArgument().setPath(tagletPath);
    }
}

private void handleSourceArg(Commandline toExecute) {
    String sourceArg = source != null ? source : getProject().getProperty(MagicNames.BUILD_JAVAC_SOURCE);
    if (sourceArg != null) {
        toExecute.createArgument().setValue("-source");
        toExecute.createArgument().setValue(sourceArg);
    }
}

private void handleLinksource(Commandline toExecute) {
    if (linksource && doclet == null) {
        toExecute.createArgument().setValue("-linksource");
    }
}

private void handleNoqualifier(Commandline toExecute) {
    if (noqualifier != null && doclet == null) {
        toExecute.createArgument().setValue("-noqualifier");
        toExecute.createArgument().setValue(noqualifier);
    }
}