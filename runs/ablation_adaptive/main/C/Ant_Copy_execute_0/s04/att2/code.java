private void handleFileSet(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs) {
    FileSet fs = (FileSet) rc;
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

private void handleNonFileSet(ResourceCollection rc, HashMap filesByBasedir, HashMap dirsByBasedir, HashSet baseDirs, ArrayList nonFileResources) {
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