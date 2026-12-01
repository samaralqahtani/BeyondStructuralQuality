// Refactored method to reduce complexity and improve maintainability
private void doJava14(Commandline toExecute) {
    processTags(toExecute);
    processSourceArgument(toExecute);
    processLinkSourceAndNoQualifier(toExecute);
}

private void processTags(Commandline toExecute) {
    for (Enumeration e = tags.elements(); e.hasMoreElements();) {
        Object element = e.nextElement();
        if (element instanceof TagArgument) {
            processTagArgument((TagArgument) element, toExecute);
        } else if (element instanceof ExtensionInfo) {
            processExtensionInfo((ExtensionInfo) element, toExecute);
        }
    }
}

private void processTagArgument(TagArgument tagArgument, Commandline toExecute) {
    File tagDir = tagArgument.getDir(getProject());
    if (tagDir == null) {
        // Tag specified directly
        toExecute.createArgument().setValue("-tag");
        toExecute.createArgument().setValue(tagArgument.getParameter());
    } else {
        // Tag specified as a fileset
        processTagFiles(tagArgument, tagDir, toExecute);
    }
}

private void processTagFiles(TagArgument tagArgument, File tagDir, Commandline toExecute) {
    DirectoryScanner tagDefScanner = tagArgument.getDirectoryScanner(getProject());
    String[] files = tagDefScanner.getIncludedFiles();
    for (String file : files) {
        File tagDefFile = new File(tagDir, file);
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
}

private void processExtensionInfo(ExtensionInfo tagletInfo, Commandline toExecute) {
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

private void processLinkSourceAndNoQualifier(Commandline toExecute) {
    if (linksource && doclet == null) {
        toExecute.createArgument().setValue("-linksource");
    }
    if (noqualifier != null && doclet == null) {
        toExecute.createArgument().setValue("-noqualifier");
        toExecute.createArgument().setValue(noqualifier);
    }
}