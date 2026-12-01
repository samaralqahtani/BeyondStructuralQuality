public void execute() throws BuildException {
    File savedFile = file; // may be altered in validateAttributes
    File savedDestFile = destFile;
    File savedDestDir = destDir;
    ResourceCollection savedRc = null;
    if (file == null && destFile != null && rcs.size() == 1) {
        // will be removed in validateAttributes
        savedRc = (ResourceCollection) rcs.elementAt(0);
    }

    try {
        if (!validateAndPrepare()) {
            return;
        }

        // deal with the single file
        copySingleFile();

        // process resource collections
        processResourceCollections();

        // do all the copy operations now...
        performCopyOperations();

    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private boolean validateAndPrepare() throws BuildException {
    try {
        validateAttributes();
    } catch (BuildException e) {
        if (failonerror || !getMessage(e).equals(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE)) {
            throw e;
        } else {
            log("Warning: " + getMessage(e), Project.MSG_ERR);
            return false;
        }
    }
    return true;
}

private void processResourceCollections() throws BuildException {
    HashMap filesByBasedir = new HashMap();
    HashMap dirsByBasedir = new HashMap();
    HashSet baseDirs = new HashSet();
    ArrayList nonFileResources = new ArrayList();
    
    final int size = rcs.size();
    for (int i = 0; i < size; i++) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
        
        if (isFileSetWithFileSystemOnly(rc)) {
            processFileSetResource((FileSet) rc, baseDirs, filesByBasedir, dirsByBasedir);
        } else {
            processNonFileSetResource(rc, nonFileResources, baseDirs, dirsByBasedir, filesByBasedir);
        }
    }
    
    iterateOverBaseDirs(baseDirs, dirsByBasedir, filesByBasedir);
    
    // Handle non-file resources
    if (nonFileResources.size() > 0) {
        Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
        Map map = scan(nonFiles, destDir);
        if (singleResource != null) {
            map.put(singleResource, new String[] { destFile.getAbsolutePath() });
        }
        this.nonFileResourceMap = map;
    } else {
        this.nonFileResourceMap = null;
    }
}

private boolean isFileSetWithFileSystemOnly(ResourceCollection rc) {
    return rc instanceof FileSet && rc.isFilesystemOnly();
}

private void processFileSetResource(FileSet fs, HashSet baseDirs, 
                                  HashMap filesByBasedir, HashMap dirsByBasedir) throws BuildException {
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

private void processNonFileSetResource(ResourceCollection rc, ArrayList nonFileResources,
                                     HashSet baseDirs, HashMap dirsByBasedir, HashMap filesByBasedir) 
                                     throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }

    Iterator resources = rc.iterator();
    while (resources.hasNext()) {
        Resource r = (Resource) resources.next();
        if (!processResource(r, nonFileResources, baseDirs, dirsByBasedir, filesByBasedir)) {
            continue;
        }
    }
}

private boolean processResource(Resource r, ArrayList nonFileResources, HashSet baseDirs,
                               HashMap dirsByBasedir, HashMap filesByBasedir) throws BuildException {
    if (!r.isExists()) {
        return handleMissingResource(r);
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

    // copying of dirs is trivial and can be done
    // for non-file resources as well as for real files.
    if (r.isDirectory() || fp != null) {
        add(baseDir, name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
        baseDirs.add(baseDir);
        return true;
    } else {
        // a not-directory file resource needs special treatment
        nonFileResources.add(r);
        return true;
    }
}

private boolean handleMissingResource(Resource r) throws BuildException {
    String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
    if (!failonerror) {
        if (!quiet) {
            log(message, Project.MSG_ERR);
        }
        return false;
    } else {
        throw new BuildException(message);
    }
}

private void performCopyOperations() throws BuildException {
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

    // Handle non-file resource operations
    if (nonFileResourceMap != null) {
        try {
            doResourceOperations(nonFileResourceMap);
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
    // clean up again, so this instance can be used a second time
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

// Add this field to the class to store the map for non-file resources
private Map nonFileResourceMap;