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
    if (file == null) {
        return;
    }

    if (file.exists()) {
        if (file.isDirectory()) {
            log("Directory " + file.getAbsolutePath()
                + " cannot be removed using the file attribute.  "
                + "Use dir instead.", quiet ? Project.MSG_VERBOSE : verbosity);
        } else {
            log("Deleting: " + file.getAbsolutePath());
            if (!delete(file)) {
                handle("Unable to delete file " + file.getAbsolutePath());
            }
        }
    } else if (isDanglingSymlink(file)) {
        log("Trying to delete file " + file.getAbsolutePath()
            + " which looks like a broken symlink.",
            quiet ? Project.MSG_VERBOSE : verbosity);
        if (!delete(file)) {
            handle("Unable to delete file " + file.getAbsolutePath());
        }
    } else {
        log("Could not find file " + file.getAbsolutePath()
            + " to delete.", quiet ? Project.MSG_VERBOSE : verbosity);
    }
}

private void deleteDirectory() {
    if (dir == null || usedMatchingTask) {
        return;
    }

    if (dir.exists() && dir.isDirectory()) {
        if (verbosity == Project.MSG_VERBOSE) {
            log("Deleting directory " + dir.getAbsolutePath());
        }
        removeDir(dir);
    } else if (isDanglingSymlink(dir)) {
        log("Trying to delete directory " + dir.getAbsolutePath()
            + " which looks like a broken symlink.",
            quiet ? Project.MSG_VERBOSE : verbosity);
        if (!delete(dir)) {
            handle("Unable to delete directory "
                   + dir.getAbsolutePath());
        }
    }
}

private void deleteResourceCollections() {
    Resources resourcesToDelete = createResourcesToDelete();
    Resources filesetDirs = createFilesetDirs();
    FileSet implicit = processImplicitFileSet(filesetDirs);
    
    processFileSets(resourcesToDelete, filesetDirs);
    addRcsToResources(resourcesToDelete);
    
    deleteResources(resourcesToDelete);
    
    cleanupImplicitFileSet(implicit);
}

private Resources createResourcesToDelete() {
    Resources resourcesToDelete = new Resources();
    resourcesToDelete.setProject(getProject());
    resourcesToDelete.setCache(true);
    return resourcesToDelete;
}

private Resources createFilesetDirs() {
    Resources filesetDirs = new Resources();
    filesetDirs.setProject(getProject());
    filesetDirs.setCache(true);
    return filesetDirs;
}

private FileSet processImplicitFileSet(Resources filesetDirs) {
    FileSet implicit = null;
    if (usedMatchingTask && dir != null && dir.isDirectory()) {
        implicit = getImplicitFileSet();
        implicit.setProject(getProject());
        filesets.add(implicit);
    }
    return implicit;
}

private void processFileSets(Resources resourcesToDelete, Resources filesetDirs) {
    final int size = filesets.size();
    for (int i = 0; i < size; i++) {
        FileSet fs = (FileSet) filesets.get(i);
        processFileSet(fs, resourcesToDelete, filesetDirs);
    }
}

private void processFileSet(FileSet fs, Resources resourcesToDelete, Resources filesetDirs) {
    FileSet processedFs = prepareFileSet(fs);
    if (processedFs == null) {
        return;
    }
    
    final File fsDir = processedFs.getDir();
    if (!processedFs.getErrorOnMissingDir() && (fsDir == null || !fsDir.exists())) {
        return;
    }
    
    if (fsDir == null) {
        throw new BuildException("File or Resource without directory or file specified");
    } else if (!fsDir.isDirectory()) {
        handle("Directory does not exist: " + fsDir);
    } else {
        processValidFileSet(processedFs, fsDir, resourcesToDelete, filesetDirs);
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
            handle(e);
            return null;
        }
    }
    return fs;
}

private void processValidFileSet(FileSet fs, File fsDir, Resources resourcesToDelete, Resources filesetDirs) {
    DirectoryScanner ds = fs.getDirectoryScanner();
    final String[] files = ds.getIncludedFiles();
    
    resourcesToDelete.add(createFileResourceCollection(fsDir, files));
    
    if (includeEmpty) {
        filesetDirs.add(new ReverseDirs(getProject(), fsDir, ds.getIncludedDirectories()));
    }
    
    if (removeNotFollowedSymlinks) {
        processSymlinks(ds);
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

private void processSymlinks(DirectoryScanner ds) {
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
    if (rcs != null) {
        Restrict exists = new Restrict();
        exists.add(EXISTS);
        exists.add(rcs);
        Sort s = new Sort();
        s.add(REVERSE_FILESYSTEM);
        s.add(exists);
        resourcesToDelete.add(s);
    }
}

private void deleteResources(Resources resourcesToDelete) {
    try {
        if (resourcesToDelete.isFilesystemOnly()) {
            deleteFileSystemResources(resourcesToDelete);
        } else {
            handle(getTaskName() + " handles only filesystem resources");
        }
    } catch (Exception e) {
        handle(e);
    }
}

private void deleteFileSystemResources(Resources resourcesToDelete) {
    for (Iterator iter = resourcesToDelete.iterator(); iter.hasNext();) {
        Resource r = (Resource) iter.next();
        File f = ((FileProvider) r.as(FileProvider.class)).getFile();
        
        if (!f.exists()) {
            continue;
        }
        
        if (!(f.isDirectory()) || f.list().length == 0) {
            log("Deleting " + f, verbosity);
            if (!delete(f) && failonerror) {
                handle("Unable to delete "
                    + (f.isDirectory() ? "directory " : "file ") + f);
            }
        }
    }
}

private void cleanupImplicitFileSet(FileSet implicit) {
    if (implicit != null) {
        filesets.remove(implicit);
    }
}