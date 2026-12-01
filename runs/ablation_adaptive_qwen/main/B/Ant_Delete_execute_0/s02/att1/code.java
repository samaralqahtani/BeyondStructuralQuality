public void execute() throws BuildException {
    validateConfiguration();
    deleteSingleFile();
    deleteDirectory();
    deleteResourceCollections();
}

private void validateConfiguration() throws BuildException {
    if (usedMatchingTask) {
        log("DEPRECATED - Use of the implicit FileSet is deprecated.  "
            + "Use a nested fileset element instead.", quiet ? Project.MSG_VERBOSE : verbosity);
    }

    if (file == null && dir == null && filesets.size() == 0 && rcs == null) {
        throw new BuildException("At least one of the file or dir "
                                 + "attributes, or a nested resource collection, "
                                 + "must be set.");
    }

    if (quiet && failonerror) {
        throw new BuildException("quiet and failonerror cannot both be "
                                 + "set to true", getLocation());
    }
}

private void deleteSingleFile() {
    if (file != null) {
        if (file.exists()) {
            if (file.isDirectory()) {
                log("Directory " + file.getAbsolutePath()
                    + " cannot be removed using the file attribute.  "
                    + "Use dir instead.", quiet ? Project.MSG_VERBOSE : verbosity);
            } else {
                deleteExistingFile(file);
            }
        } else if (isDanglingSymlink(file)) {
            deleteDanglingSymlink(file);
        } else {
            log("Could not find file " + file.getAbsolutePath()
                + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
        }
    }
}

private void deleteExistingFile(File fileToDelete) {
    log("Deleting: " + fileToDelete.getAbsolutePath());
    if (!delete(fileToDelete)) {
        handle("Unable to delete file " + fileToDelete.getAbsolutePath());
    }
}

private void deleteDanglingSymlink(File symlink) {
    log("Trying to delete file " + symlink.getAbsolutePath()
        + " which looks like a broken symlink.",
        quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(symlink)) {
        handle("Unable to delete file " + symlink.getAbsolutePath());
    }
}

private void deleteDirectory() {
    if (dir != null && !usedMatchingTask) {
        if (dir.exists() && dir.isDirectory()) {
            if (verbosity == Project.MSG_VERBOSE) {
                log("Deleting directory " + dir.getAbsolutePath());
            }
            removeDir(dir);
        } else if (isDanglingSymlink(dir)) {
            deleteDanglingDirectory(dir);
        }
    }
}

private void deleteDanglingDirectory(File symlinkDir) {
    log("Trying to delete directory " + symlinkDir.getAbsolutePath()
        + " which looks like a broken symlink.",
        quiet ? Project.MSG_VERBOSE : verbosity);
    if (!delete(symlinkDir)) {
        handle("Unable to delete directory "
               + symlinkDir.getAbsolutePath());
    }
}

private void deleteResourceCollections() {
    try {
        Resources resourcesToDelete = createResourcesToDelete();
        FileSet implicit = processFileSets(resourcesToDelete);
        
        if (rcs != null) {
            addRcsToResources(resourcesToDelete);
        }
        
        deleteCollectedResources(resourcesToDelete);
        
        if (implicit != null) {
            filesets.remove(implicit);
        }
    } catch (Exception e) {
        handle(e);
    }
}

private Resources createResourcesToDelete() {
    Resources resourcesToDelete = new Resources();
    resourcesToDelete.setProject(getProject());
    resourcesToDelete.setCache(true);
    return resourcesToDelete;
}

private FileSet processFileSets(Resources resourcesToDelete) {
    Resources filesetDirs = createFilesetDirs();
    FileSet implicit = getImplicitFileSetIfNeeded();
    
    for (int i = 0; i < filesets.size(); i++) {
        FileSet fs = (FileSet) filesets.get(i);
        processFileSet(fs, resourcesToDelete, filesetDirs);
    }
    
    resourcesToDelete.add(filesetDirs);
    return implicit;
}

private Resources createFilesetDirs() {
    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);
    return filesetDirs;
}

private FileSet getImplicitFileSetIfNeeded() {
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
    return implicit;
}

private void processFileSet(FileSet fs, Resources resourcesToDelete, Resources filesetDirs) {
    FileSet processedFs = prepareFileSet(fs);
    File fsDir = processedFs.getDir();
    
    if (shouldSkipFileSet(processedFs, fsDir)) {
        return;
    }
    
    if (fsDir == null) {
        throw new BuildException(
                "File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        processFileSetDirectory(processedFs, fsDir, resourcesToDelete, filesetDirs);
    }
}

private FileSet prepareFileSet(FileSet fs) {
    if (fs.getProject() == null) {
        log("Deleting fileset with no project specified;"
            + " assuming executing project", Project.MSG_VERBOSE);
        try {
            fs = (FileSet) fs.clone();
            fs.setProject(getProject());
        } catch (CloneNotSupportedException e) {
            // This shouldn't happen as FileSet implements Cloneable
            throw new BuildException("Unable to clone fileset", e);
        }
    }
    return fs;
}

private boolean shouldSkipFileSet(FileSet fs, File fsDir) {
    return !fs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists());
}

private void processFileSetDirectory(FileSet fs, File fsDir, Resources resourcesToDelete, Resources filesetDirs) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    final String[] files = ds.getIncludedFiles();
    
    resourcesToDelete.add(createFileResourceCollection(fsDir, files));
    
    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir,
                                        ds.getIncludedDirectories()));
    }

    if (removeNotFollowedSymlinks) {
        processNotFollowedSymlinks(ds, fsDir);
    }
}

private ResourceCollection createFileResourceCollection(final File fsDir, final String[] files) {
    return new ResourceCollection() {
        public boolean isFilesystemOnly() {
            return true;
        }
        public int size() {
            return files.length;
        }
        public Iterator iterator() {
            return new FileResourceIterator(getProject(), fsDir, files);
        }
    };
}

private void processNotFollowedSymlinks(DirectoryScanner ds, File fsDir) {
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

private void addRcsToResources(Resources resourcesToDelete) {
    Restrict exists = new Restrict();
    exists.add(EXISTS);
    exists.add(rcs);
    Sort s = new Sort();
    s.add(REVERSE_FILESYSTEM);
    s.add(exists);
    resourcesToDelete.add(s);
}

private void deleteCollectedResources(Resources resourcesToDelete) {
    if (resourcesToDelete.isFilesystemOnly()) {
        for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
            deleteResourceIfPossible((Resource) iter.next());
        }
    } else {
         handle(getTaskName() + " handles only filesystem resources");
    }
}

private void deleteResourceIfPossible(Resource r) {
    File f = ((FileProvider) r.as(FileProvider.class)).getFile();
    if (!f.exists()) {
        return;
    }
    if (!(f.isDirectory()) || f.list().length == 0) {
        log("Deleting " + f, verbosity);
        if (!delete(f) && failonerror) {
            handle("Unable to delete "
                + (f.isDirectory() ? "directory " : "file ") + f);
        }
    }
}