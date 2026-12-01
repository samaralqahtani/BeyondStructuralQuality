// Do java1.4 arguments
private void doJava14(Commandline toExecute) {
    processTags(toExecute);
    processSourceArgument(toExecute);
    processLinkSourceArgument(toExecute);
    processNoQualifierArgument(toExecute);
}

private void processTags(Commandline toExecute) {
    for (Enumeration e = tags.elements(); e.hasMoreElements();) {
        Object element = e.nextElement();
        if (element instanceof TagArgument) {
            processTagArgument(toExecute, (TagArgument) element);
        } else {
            processTagletInfo(toExecute, (ExtensionInfo) element);
        }
    }
}

private void processTagArgument(Commandline toExecute, TagArgument ta) {
    File tagDir = ta.getDir(getProject());
    if (tagDir == null) {
        // The tag element is not used as a fileset,
        // but specifies the tag directly.
        toExecute.createArgument().setValue("-tag");
        toExecute.createArgument().setValue(ta.getParameter());
    } else {
        // The tag element is used as a fileset. Parse all the files and create -tag arguments.
        processTagFiles(toExecute, ta, tagDir);
    }
}

private void processTagFiles(Commandline toExecute, TagArgument ta, File tagDir) {
    DirectoryScanner tagDefScanner = ta.getDirectoryScanner(getProject());
    String[] files = tagDefScanner.getIncludedFiles();
    for (int i = 0; i < files.length; i++) {
        File tagDefFile = new File(tagDir, files[i]);
        processTagFile(toExecute, tagDefFile);
    }
}

private void processTagFile(Commandline toExecute, File tagDefFile) {
    try {
        BufferedReader in = new BufferedReader(new FileReader(tagDefFile));
        String line = null;
        while ((line = in.readLine()) != null) {
            toExecute.createArgument().setValue("-tag");
            toExecute.createArgument().setValue(line);
        }
        in.close();
    } catch (IOException ioe) {
        throw new BuildException("Couldn't read tag file from " 
            + tagDefFile.getAbsolutePath(), ioe);
    }
}

private void processTagletInfo(Commandline toExecute, ExtensionInfo tagletInfo) {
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

private void processSourceArgument(Commandline toExecute) {
    String sourceArg = source != null ? source 
        : getProject().getProperty(MagicNames.BUILD_JAVAC_SOURCE);
    if (sourceArg != null) {
        toExecute.createArgument().setValue("-source");
        toExecute.createArgument().setValue(sourceArg);
    }
}

private void processLinkSourceArgument(Commandline toExecute) {
    if (linksource && doclet == null) {
        toExecute.createArgument().setValue("-linksource");
    }
}

private void processNoQualifierArgument(Commandline toExecute) {
    if (noqualifier != null && doclet == null) {
        toExecute.createArgument().setValue("-noqualifier");
        toExecute.createArgument().setValue(noqualifier);
    }
}