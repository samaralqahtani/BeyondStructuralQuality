// Refactored doJava14 method
private void doJava14(Commandline toExecute) {
    processTags(toExecute);
    processSourceArgument(toExecute);
    processLinkSource(toExecute);
    processNoQualifier(toExecute);
}

private void processTags(Commandline toExecute) {
    for (Enumeration e = tags.elements(); e.hasMoreElements();) {
        Object element = e.nextElement();
        if (element instanceof TagArgument) {
            processTagArgument(toExecute, (TagArgument) element);
        } else if (element instanceof ExtensionInfo) {
            processExtensionInfo(toExecute, (ExtensionInfo) element);
        }
    }
}

private void processTagArgument(Commandline toExecute, TagArgument tagArgument) {
    File tagDir = tagArgument.getDir(getProject());
    if (tagDir == null) {
        toExecute.createArgument().setValue("-tag");
        toExecute.createArgument().setValue(tagArgument.getParameter());
    } else {
        processTagFiles(toExecute, tagArgument, tagDir);
    }
}

private void processTagFiles(Commandline toExecute, TagArgument tagArgument, File tagDir) {
    DirectoryScanner tagDefScanner = tagArgument.getDirectoryScanner(getProject());
    String[] files = tagDefScanner.getIncludedFiles();
    for (String file : files) {
        File tagDefFile = new File(tagDir, file);
        processTagFile(toExecute, tagDefFile);
    }
}

private void processTagFile(Commandline toExecute, File tagDefFile) {
    try (BufferedReader reader = new BufferedReader(new FileReader(tagDefFile))) {
        String line;
        while ((line = reader.readLine()) != null) {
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
        Path tagletPath = tagletInfo.getPath().concatSystemClasspath("ignore");
        if (tagletPath.size() != 0) {
            toExecute.createArgument().setValue("-tagletpath");
            toExecute.createArgument().setPath(tagletPath);
        }
    }
}

private void processSourceArgument(Commandline toExecute) {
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