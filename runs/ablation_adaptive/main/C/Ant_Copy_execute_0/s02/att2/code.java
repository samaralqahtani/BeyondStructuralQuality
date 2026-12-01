public void execute() throws BuildException {
    File savedFile = file;
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = null;
    if (file == null && destFile != null && rcs.size() == 1) {
        savedRc = (ResourceCollection) rcs.elementAt(0);
    }

    try {
        validateAttributesOrFailOnError();
        copySingleFile();
        processResourceCollections();
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private void validateAttributesOrFailOnError() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
        }
    }
}

private void processResourceCollections() throws BuildException {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        processResourceCollection(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }

    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    doFileOperationsOrFailOnError();
    processNonFileResources(nonFileResources);
}

private void processResourceCollection(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) throws BuildException {
    if (rc instanceof FileSet && rc.isFilesystemOnly()) {
        processFileSet((FileSet) rc, filesByBasedir, dirsByBasedir, baseDirs);
    } else {
        processNonFileSetResourceCollection(rc, filesByBasedir, dirsByBasedir, baseDirs, nonFileResources);
    }
}

private void processFileSet(FileSet fs, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs) throws BuildException {
    DirectoryScanner ds = null;
    try {
        ds = fs.getDirectoryScanner(getProject());
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
            throw e;
        } else {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
            return;
        }
    }
    File fromDir = fs.getDir(getProject());

    String[] srcFiles = ds.getIncludedFiles();
    String[] srcDirs = ds.getIncludedDirectories();
    if (!flatten && mapperElement == null && ds.isEverythingIncluded() && !fs.hasPatterns()) {
        completeDirMap.put(fromDir, destDir);
    }
    add(fromDir, srcFiles, filesByBasedir);
    add(fromDir, srcDirs, dirsByBasedir);
    baseDirs.add(fromDir);
}

private void processNonFileSetResourceCollection(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }

    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        Resource r = (Resource) resources.next();
        if (!r.isExists()) {
            String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
            if (!failonerror) {
                if (!quiet) {
                    log(message, Project.MSG_ERR);
                }
            } else {
                throw new BuildException(message);
            }
            continue;
        }

        File baseDir = NULL_FILE_PLACEHOLDER;
        String name = r.getName();
        FileProvider fp = (FileProvider) r.as(FileProvider.class);
        if (fp != null) {
            FileResource fr = ResourceUtils.asFileResource(fp);
            baseDir = getKeyFile(fr.getBaseDir());
            if (fr.getBaseDir() == null) {
                name = fr.getFile().getAbsolutePath();
            }
        }

        if (r.isDirectory() || fp != null) {
            add(baseDir, name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
            baseDirs.add(baseDir);
        } else {
            nonFileResources.add(r);
        }
    }
}

private void doFileOperationsOrFailOnError() {
    try {
        doFileOperations();
    } catch (BuildException e) {
        if (!failonerror) {
            if (!quiet) {
                log("Warning: " + getMessage(e), Project.MSG_ERR);
            }
        } else {
            throw e;
        }
    }
}

private void processNonFileResources(ArrayList nonFileResources) {
    if (nonFileResources.size() > 0 || singleResource != null) {
        Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
        Map map = scan(nonFiles, destDir);
        if (singleResource != null) {
            map.put(singleResource, new String[]{destFile.getAbsolutePath()});
        }
        try {
            doResourceOperations(map);
        } catch (BuildException e) {
            if (!failonerror) {
                if (!quiet) {
                    log("Warning: " + getMessage(e), Project.MSG_ERR);
                }
            } else {
                throw e;
            }
        }
    }
}

private void cleanup(File savedFile, File savedDestFile, File savedDestDir, ResourceCollection savedRc) {
    singleResource = null;
    file = savedFile;
    destFile = savedDestFile;
    destDir = savedDestDir;
    if (savedRc != null) {
        rcs.insertElementAt(savedRc, 0);
    }
    fileCopyMap.clear();
    dirCopyMap.clear();
    completeDirMap.clear();
}