private void doJava14(Commandline toExecute) {
    for (Object element : tags.elements()) {
        if (element instanceof TagArgument) {
            processTagArgument(toExecute, (TagArgument) element);
        } else {
            processExtensionInfo(toExecute, (ExtensionInfo) element);
        }
    }

    processSourceArg(toExecute);
    processLinkSource(toExecute);
    processNoQualifier(toExecute);
}

private void processTagArgument(Commandline toExecute, TagArgument ta) {
    File tagDir = ta.getDir(getProject());
    if (tagDir == null) {
        toExecute.createArgument().setValue("-tag");
        toExecute.createArgument().setValue(ta.getParameter());
    } else {
        processTagFiles(toExecute, ta, tagDir);
    }
}

private void processTagFiles(Commandline toExecute, TagArgument ta, File tagDir) {
    DirectoryScanner tagDefScanner = ta.getDirectoryScanner(getProject());
    String[] files = tagDefScanner.getIncludedFiles();
    for (String file : files) {
        File tagDefFile = new File(tagDir, file);
        processTagDefFile(toExecute, tagDefFile);
    }
}

private void processTagDefFile(Commandline toExecute, File tagDefFile) {
    try (BufferedReader in = new BufferedReader(new FileReader(tagDefFile))) {
        String line;
        while ((line = in.readLine()) != null) {
            toExecute.createArgument().setValue("-tag");
            toExecute.createArgument().setValue(line);
        }
    } catch (IOException ioe) {
        throw new BuildException("Couldn't read tag file from " + tagDefFile.getAbsolutePath(), ioe);
    }
}

private void processExtensionInfo(Commandline toExecute, ExtensionInfo tagletInfo) {
    toExecute.createArgument().setValue("-taglet");
    toExecute.createArgument().setValue(tagletInfo.getName());
    if (tagletInfo.getPath() != null) {
        processTagletPath(toExecute, tagletInfo);
    }
}

private void processTagletPath(Commandline toExecute, ExtensionInfo tagletInfo) {
    Path tagletPath = tagletInfo.getPath().concatSystemClasspath("ignore");
    if (tagletPath.size() != 0) {
        toExecute.createArgument().setValue("-tagletpath");
        toExecute.createArgument().setPath(tagletPath);
    }
}

private void processSourceArg(Commandline toExecute) {
    String sourceArg = source != null ? source : getProject().getProperty(MagicNames.BUILD_JAVAC_SOURCE);
    if (sourceArg != null) {
        toExecute.createArgument().setValue("-source");
        toExecute.createArgument().setValue(sourceArg);
    }
}

private void processLinkSource(Commandline toExecute) {
    if (linksource && doclet == null) {
        toExecute.createArgument().setValue("-linksource");
    }
}

private void processNoQualifier(Commandline toExecute) {
    if (noqualifier != null && doclet == null) {
        toExecute.createArgument().setValue("-noqualifier");
        toExecute.createArgument().setValue(noqualifier);
    }
}