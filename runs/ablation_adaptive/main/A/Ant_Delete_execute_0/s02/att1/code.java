public void execute() throws BuildException {
    validateAttributes();
    deleteSingleFile();
    deleteDirectory();
    processFileSets();
}

private void validateAttributes() throws BuildException {
    if (usedMatchingTask) {
        logDeprecatedUsage();
    }

    if (file == null && dir == null && filesets.size() == 0 && rcs == null) {
        throw new BuildException("At least one of the file or dir attributes, or a nested resource collection, must be set.");
    }

    if (quiet && failonerror) {
        throw new BuildException("quiet and failonerror cannot both be set to true", getLocation());
    }
}

private void logDeprecatedUsage() {
    log("DEPRECATED - Use of the implicit FileSet is deprecated. Use a nested fileset element instead.", quiet ? Project.MSG_VERBOSE : verbosity);
}

private void deleteSingleFile() {
    if (file != null) {
        if (file.exists()) {
            handleFileExistence();
        } else if (isDanglingSymlink(file)) {
            handleDanglingSymlink(file);
        } else {
            logNonExistentFile(file);
        }
    }
}

private void handleFileExistence() {
    if (file.isDirectory()) {
        logDirectoryRemovalError();
    } else {
        deleteFile(file);
    }
}

private void logDirectoryRemovalError() {
    log("Directory " + file.getAbsolutePath() + " cannot be removed using the file attribute. Use dir instead.", quiet ? Project.MSG_VERBOSE : verbosity);
}

private void deleteFile(File file) {
    log("Deleting: " + file.getAbsolutePath());
    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void handleDanglingSymlink(File file) {
    log("Trying to delete file " + file.getAbsolutePath() + " which looks like a broken symlink.", quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(file)) {
        handle("Unable to delete file " + file.getAbsolutePath());
    }
}

private void logNonExistentFile(File file) {
    log("Could not find file " + file.getAbsolutePath() + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
}

private void deleteDirectory() {
    if (dir != null && !usedMatchingTask) {
        if (dir.exists() && dir.isDirectory()) {
            deleteDirectory(dir);
        } else if (isDanglingSymlink(dir)) {
            handleDanglingSymlink(dir);
        }
    }
}

private void deleteDirectory(File dir) {
    if (verbosity == Project.MSG_VERBOSE) {
        log("Deleting directory " + dir.getAbsolutePath());
    }
    removeDir(dir);
}

private void processFileSets() {
    Resources resourcesToDelete = prepareResources();
    processResources(resourcesToDelete);
}

private Resources prepareResources() {
    Resources resourcesToDelete = new Resources();
    resourcesToDelete.setProject(getProject());
    resourcesToDelete.setCache(true);
    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = prepareImplicitFileSet(filesetDirs, implicit);
    }
    processFileSet(resourcesToDelete, filesetDirs, implicit);
    return resourcesToDelete;
}

private FileSet prepareImplicitFileSet(Resources filesetDirs, FileSet implicit) {
    implicit = getImplicitFileSet();
    implicit.setProject(getProject());
    filesets.add(implicit);
    return implicit;
}

private void processFileSet(Resources resourcesToDelete, Resources filesetDirs, FileSet implicit) {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fs = (FileSet) filesets.get(i);
        processSingleFileSet(resourcesToDelete, filesetDirs, fs);
    }
    resourcesToDelete.add(filesetDirs);
    if (rcs != null) {
        sortResources(resourcesToDelete);
    }
    if (implicit != null) {
        filesets.remove(implicit);
    }
}

private void processSingleFileSet(Resources resourcesToDelete, Resources filesetDirs, FileSet fs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified; assuming executing project", Project.MSG_VERBOSE);
        fs = (FileSet) fs.clone();
        fs.setProject(getProject());
    }
    final File fsDir = fs.getDir();
    if (!fs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
        return;
    }
    if (fsDir == null) {
        throw new BuildException("File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        processDirectory(resourcesToDelete, filesetDirs, fs, fsDir);
    }
}

private void processDirectory(Resources resourcesToDelete, Resources filesetDirs, FileSet fs, File fsDir) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    final String[] files = ds.getIncludedFiles();
    resourcesToDelete.add(new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }
        public int size() {
            return files.length;
        }
        public Iterator iterator() {
            return new FileResourceIterator(getProject(), fsDir, files);
        }
    });
    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir, ds.getIncludedDirectories()));
    }
    if (removeNotFollowedSymlinks) {
        deleteNotFollowedSymlinks(ds);
    }
}

private void deleteNotFollowedSymlinks(DirectoryScanner ds) {
    String[] n = ds.getNotFollowedSymlinks();
    if (n.length > 0) {
        String[] links = new String[n.length];
        System.arraycopy(n, 0, links, 0, n.length);
        Arrays.sort(links, ReverseDirs.REVERSE);
        for (int l = 0; l < links.length; l++) {
            try {
                SYMLINK_UTILS.deleteSymbolicLink(new File(links[l]), this);
            } catch (java.io.IOException ex) {
                handle(ex);
            }
        }
    }
}

private void sortResources(Resources resourcesToDelete) {
    Restrict exists = new Restrict();
    exists.add(EXISTS);
    exists.add(rcs);
    Sort s = new Sort();
    s.add(REVERSE_FILESYSTEM);
    s.add(exists);
    resourcesToDelete.add(s);
}

private void processResources(Resources resourcesToDelete) {
    try {
        if (resourcesToDelete.isFilesystemOnly()) {
            deleteResources(resourcesToDelete);
        } else {
            handle(getTaskName() + " handles only filesystem resources");
        }
    } catch (Exception e) {
        handle(e);
    }
}

private void deleteResources(Resources resourcesToDelete) {
    for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
        Resource r = (Resource) iter.next();
        File f = ((FileProvider) r.as(FileProvider.class)).getFile();
        if (!f.exists()) {
            continue;
        }
        if (!(f.isDirectory()) || f.list().length == 0) {
            log("Deleting " + f, verbosity);
            if (!delete(f) && failonerror) {
                handle("Unable to delete " + (f.isDirectory() ? "directory " : "file ") + f);
            }
        }
    }
}