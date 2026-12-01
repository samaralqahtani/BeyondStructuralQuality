private void doJava14(Commandline toExecute) {
    processTags(toExecute);
    processSourceArg(toExecute);
    processLinkSource(toExecute);
    processNoQualifier(toExecute);
}

private void processTags(Commandline toExecute) {
    for (Enumeration e = tags.elements(); e.hasMoreElements();) {
        Object element = e.nextElement();
        if (element instanceof TagArgument) {
            processTagArgument(toExecute, (TagArgument) element);
        } else {
            processExtensionInfo(toExecute, (ExtensionInfo) element);
        }
    }
}

private void processTagArgument(Commandline toExecute, TagArgument ta) {
    File tagDir = ta.getDir(getProject());
    if (tagDir == null) {
        addTagArgument(toExecute, ta.getParameter());
    } else {
        processTagFiles(toExecute, ta, tagDir);
    }
}

private void processTagFiles(Commandline toExecute, TagArgument ta, File tagDir) {
    DirectoryScanner tagDefScanner = ta.getDirectoryScanner(getProject());
    String[] files = tagDefScanner.getIncludedFiles();
    for (int i = 0; i < files.length; i++) {
        File tagDefFile = new File(tagDir, files[i]);
        processTagDefFile(toExecute, tagDefFile);
    }
}

private void processTagDefFile(Commandline toExecute, File tagDefFile) {
    BufferedReader in = null;
    try {
        in = new BufferedReader(new FileReader(tagDefFile));
        String line;
        while ((line = in.readLine()) != null) {
            addTagArgument(toExecute, line);
        }
    } catch (IOException ioe) {
        throw new BuildException("Couldn't read tag file from " + tagDefFile.getAbsolutePath(), ioe);
    } finally {
        if (in != null) {
            try {
                in.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }
}

private void addTagArgument(Commandline toExecute, String parameter) {
    toExecute.createArgument().setValue("-tag");
    toExecute.createArgument().setValue(parameter);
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