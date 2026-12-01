protected ArchiveState getResourcesToAdd(FileSet[] filesets,
                                             File zipFile,
                                             boolean needsUpdate)
        throws BuildException {

    Resource[][] initialResources = grabResources(filesets);
    
    // Handle empty resources case
    if (isEmpty(initialResources)) {
        return handleEmptyResources(filesets, zipFile, needsUpdate, initialResources);
    }

    // Handle non-empty resources
    return handleNonEmptyResources(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleEmptyResources(FileSet[] filesets, 
                                          File zipFile, 
                                          boolean needsUpdate,
                                          Resource[][] initialResources) throws BuildException {
    
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }

        return handleEmptyBehavior(zipFile, needsUpdate, initialResources);
    }

    // Either there are non-fileset resources or we (re-)create the archive anyway
    return new ArchiveState(needsUpdate, initialResources);
}

private ArchiveState handleEmptyBehavior(File zipFile, 
                                        boolean needsUpdate,
                                        Resource[][] initialResources) throws BuildException {
    
    if (emptyBehavior.equals("skip")) {
        handleSkipBehavior(zipFile, needsUpdate);
        return new ArchiveState(needsUpdate, initialResources);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType
                                + " archive " + zipFile
                                + ": no files were included.",
                                getLocation());
    } else {
        // Create behavior
        if (!zipFile.exists()) {
            return new ArchiveState(true, initialResources);
        }
        return new ArchiveState(needsUpdate, initialResources);
    }
}

private void handleSkipBehavior(File zipFile, boolean needsUpdate) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile
                      + " not updated because no new files were"
                      + " included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType
                      + " archive " + zipFile
                      + " because no files were included.",
                      Project.MSG_WARN);
    }
}

private ArchiveState handleNonEmptyResources(FileSet[] filesets,
                                             File zipFile,
                                             boolean needsUpdate,
                                             Resource[][] initialResources) throws BuildException {
    
    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    validateFileSets(filesets, zipFile, initialResources);
    
    Resource[][] newerResources = processFileSets(filesets, initialResources, needsUpdate);
    
    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private void validateFileSets(FileSet[] filesets, 
                             File zipFile, 
                             Resource[][] initialResources) throws BuildException {
    
    for (int i = 0; i < filesets.length; i++) {
        if (!(fileset instanceof ZipFileSet)
            || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
            
            File base = filesets[i].getDir(getProject());
            validateResourcesNotSelfReferencing(base, initialResources[i], zipFile);
        }
    }
}

private void validateResourcesNotSelfReferencing(File base, 
                                                Resource[] resources,
                                                File zipFile) throws BuildException {
    
    for (int j = 0; j < resources.length; j++) {
        File resourceAsFile = FILE_UTILS.resolveFile(base, resources[j].getName());
        if (resourceAsFile.equals(zipFile)) {
            throw new BuildException("A zip file cannot include itself", getLocation());
        }
    }
}

private Resource[][] processFileSets(FileSet[] filesets,
                                    Resource[][] initialResources,
                                    boolean needsUpdate) throws BuildException {
    
    Resource[][] newerResources = new Resource[filesets.length][];
    
    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = processFileSet(filesets[i], initialResources[i]);
        
        needsUpdate = needsUpdate || (newerResources[i].length > 0);
        
        if (needsUpdate && !doUpdate) {
            // We will return initialResources anyway, no reason to scan further
            break;
        }
    }
    
    return newerResources;
}

private Resource[] processFileSet(FileSet fileset, Resource[] resources) throws BuildException {
    
    if (resources.length == 0) {
        return new Resource[]{};
    }

    FileNameMapper mapper = createMapperForFileSet(fileset);
    return selectOutOfDateResources(resources, mapper);
}

private FileNameMapper createMapperForFileSet(FileSet fileset) {
    
    FileNameMapper myMapper = new IdentityMapper();
    
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
        
        if (hasFullPath(zfs)) {
            myMapper = createMergingMapper(zfs);
        } else if (hasPrefix(zfs)) {
            myMapper = createGlobPatternMapper(zfs);
        }
    }
    
    return myMapper;
}

private boolean hasFullPath(ZipFileSet zfs) {
    String fullPath = zfs.getFullpath(getProject());
    return fullPath != null && !fullPath.equals("");
}

private boolean hasPrefix(ZipFileSet zfs) {
    String prefix = zfs.getPrefix(getProject());
    return prefix != null && !prefix.equals("");
}

private MergingMapper createMergingMapper(ZipFileSet zfs) {
    MergingMapper fm = new MergingMapper();
    fm.setTo(zfs.getFullpath(getProject()));
    return fm;
}

private GlobPatternMapper createGlobPatternMapper(ZipFileSet zfs) {
    GlobPatternMapper gm = new GlobPatternMapper();
    gm.setFrom("*");
    String prefix = zfs.getPrefix(getProject());
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    gm.setTo(prefix + "*");
    return gm;
}