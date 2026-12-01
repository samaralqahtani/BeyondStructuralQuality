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
        if (!validateAndHandleErrors()) {
            return;
        }

        // deal with the single file
        copySingleFile();
        
        // Process resource collections
        processResourceCollections();
        
        // do all the copy operations now...
        performCopyOperations();
        
    } finally {
        cleanup(savedFile, savedDestFile, savedDestDir, savedRc);
    }
}

private boolean validateAndHandleErrors() throws BuildException {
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
    ResourceCollectionProcessor processor = new ResourceCollectionProcessor(this);
    processor.processResourceCollections(rcs);
    iterateOverBaseDirs(processor.getBaseDirs(), processor.getDirsByBasedir(), processor.getFilesByBasedir());
    
    if (processor.getNonFileResources().size() > 0 || singleResource != null) {
        handleNonFileResources(processor.getNonFileResources());
    }
}

private void handleNonFileResources(ArrayList nonFileResources) throws BuildException {
    Resource[] nonFiles = (Resource[]) nonFileResources.toArray(new Resource[nonFileResources.size()]);
    // restrict to out-of-date resources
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

// Helper class to encapsulate resource collection processing logic
private static class ResourceCollectionProcessor {
    private Copy parent;
    private HashMap filesByBasedir = new HashMap();
    private HashMap dirsByBasedir = new HashMap();
    private HashSet baseDirs = new HashSet();
    private ArrayList nonFileResources = new ArrayList();

    public ResourceCollectionProcessor(Copy parent) {
        this.parent = parent;
    }

    public void processResourceCollections(Vector rcs) throws BuildException {
        final int size = rcs.size();
        for (int i = 0; i < size; i++) {
            ResourceCollection rc = (ResourceCollection) rcs.elementAt(i);
            processResourceCollection(rc);
        }
    }

    private void processResourceCollection(ResourceCollection rc) throws BuildException {
        if (rc instanceof FileSet && rc.isFilesystemOnly()) {
            processFileSet((FileSet) rc);
        } else {
            processNonFileSetResources(rc);
        }
    }

    private void processFileSet(FileSet fs) throws BuildException {
        DirectoryScanner ds = null;
        try {
            ds = fs.getDirectoryScanner(parent.getProject());
        } catch (BuildException e) {
            if (parent.failonerror || !parent.getMessage(e).endsWith(DirectoryScanner.DOES_NOT_EXIST_POSTFIX)) {
                throw e;
            } else {
                if (!parent.quiet) {
                    parent.log("Warning: " + parent.getMessage(e), Project.MSG_ERR);
                }
                return;
            }
        }
        File fromDir = fs.getDir(parent.getProject());

        String[] srcFiles = ds.getIncludedFiles();
        String[] srcDirs = ds.getIncludedDirectories();
        if (!parent.flatten && parent.mapperElement == null
            && ds.isEverythingIncluded() && !fs.hasPatterns()) {
            parent.completeDirMap.put(fromDir, parent.destDir);
        }
        add(fromDir, srcFiles, filesByBasedir);
        add(fromDir, srcDirs, dirsByBasedir);
        baseDirs.add(fromDir);
    }

    private void processNonFileSetResources(ResourceCollection rc) throws BuildException {
        if (!rc.isFilesystemOnly() && !parent.supportsNonFileResources()) {
            throw new BuildException("Only FileSystem resources are supported.");
        }

        Iterator resources = rc.iterator();
        while (resources.hasNext()) {
            Resource r = (Resource) resources.next();
            if (!r.isExists()) {
                handleMissingResource(r);
                continue;
            }

            processResource(r);
        }
    }

    private void handleMissingResource(Resource r) throws BuildException {
        String message = "Warning: Could not find resource " + r.toLongString() + " to copy.";
        if (!parent.failonerror) {
            if (!parent.quiet) {
                parent.log(message, Project.MSG_ERR);
            }
        } else {
            throw new BuildException(message);
        }
    }

    private void processResource(Resource r) throws BuildException {
        File baseDir = Copy.NULL_FILE_PLACEHOLDER;
        String name = r.getName();
        FileProvider fp = (FileProvider) r.as(FileProvider.class);
        if (fp != null) {
            FileResource fr = ResourceUtils.asFileResource(fp);
            baseDir = Copy.getKeyFile(fr.getBaseDir());
            if (fr.getBaseDir() == null) {
                name = fr.getFile().getAbsolutePath();
            }
        }

        // copying of dirs is trivial and can be done
        // for non-file resources as well as for real files.
        if (r.isDirectory() || fp != null) {
            add(baseDir, name, r.isDirectory() ? dirsByBasedir : filesByBasedir);
            baseDirs.add(baseDir);
        } else { // a not-directory file resource needs special treatment
            nonFileResources.add(r);
        }
    }

    private static void add(File baseDir, String[] names, Map map) {
        List l = (List) map.get(baseDir);
        if (l == null) {
            l = new ArrayList();
            map.put(baseDir, l);
        }
        l.addAll(java.util.Arrays.asList(names));
    }

    private static void add(File baseDir, String name, Map map) {
        List l = (List) map.get(baseDir);
        if (l == null) {
            l = new ArrayList();
            map.put(baseDir, l);
        }
        l.add(name);
    }

    // Getters
    public HashMap getFilesByBasedir() { return filesByBasedir; }
    public HashMap getDirsByBasedir() { return dirsByBasedir; }
    public HashSet getBaseDirs() { return baseDirs; }
    public ArrayList getNonFileResources() { return nonFileResources; }
}