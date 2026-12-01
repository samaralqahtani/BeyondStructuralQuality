protected ArchiveState getResourcesToAdd(FileSet[] filesets,
                                             File zipFile,
                                             boolean needsUpdate)
        throws BuildException
{
    Resource[][] initialResources = grabResources(filesets);
    
    if (isEmpty(initialResources)) {
        return handleEmptyResources(filesets, zipFile, needsUpdate, initialResources);
    }

    return handleNonEmptyResources(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleEmptyResources(FileSet[] filesets, File zipFile, 
                                        boolean needsUpdate, Resource[][] initialResources) 
        throws BuildException {
    
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }

        if (emptyBehavior.equals("skip")) {
            handleSkipBehavior(zipFile, doUpdate);
        } else if (emptyBehavior.equals("fail")) {
            throw new BuildException("Cannot create " + archiveType
                                     + " archive " + zipFile
                                     + ": no files were included.",
                                     getLocation());
        } else {
            // Create behavior
            if (!zipFile.exists()) {
                needsUpdate = true;
            }
        }
    }

    return new ArchiveState(needsUpdate, initialResources);
}

private void handleSkipBehavior(File zipFile, boolean doUpdate) {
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

private ArchiveState handleNonEmptyResources(FileSet[] filesets, File zipFile,
                                           boolean needsUpdate, Resource[][] initialResources)
        throws BuildException {
    
    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    validateNoSelfInclusion(filesets, zipFile, initialResources);
    
    Resource[][] newerResources = processFileSets(filesets, initialResources, needsUpdate);
    
    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private void validateNoSelfInclusion(FileSet[] filesets, File zipFile, 
                                   Resource[][] initialResources) throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
        if (!(fileset instanceof ZipFileSet)
            || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
            File base = filesets[i].getDir(getProject());

            for (int j = 0; j < initialResources[i].length; j++) {
                File resourceAsFile =
                    FILE_UTILS.resolveFile(base,
                                          initialResources[i][j].getName());
                if (resourceAsFile.equals(zipFile)) {
                    throw new BuildException("A zip file cannot include "
                                             + "itself", getLocation());
                }
            }
        }
    }
}

private Resource[][] processFileSets(FileSet[] filesets, Resource[][] initialResources, 
                                   boolean needsUpdate) throws BuildException {
    Resource[][] newerResources = new Resource[filesets.length][];
    
    for (int i = 0; i < filesets.length; i++) {
        if (initialResources[i].length == 0) {
            newerResources[i] = new Resource[]{};
            continue;
        }

        FileNameMapper mapper = createMapperForFileSet(filesets[i]);
        newerResources[i] = selectOutOfDateResources(initialResources[i], mapper);
        
        needsUpdate = needsUpdate || (newerResources[i].length > 0);

        if (needsUpdate && !doUpdate) {
            break;
        }
    }
    
    return newerResources;
}

private FileNameMapper createMapperForFileSet(FileSet fileset) {
    FileNameMapper myMapper = new IdentityMapper();
    
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
        
        if (isNonEmpty(zfs.getFullpath(getProject()))) {
            MergingMapper fm = new MergingMapper();
            fm.setTo(zfs.getFullpath(getProject()));
            myMapper = fm;
        } else if (isNonEmpty(zfs.getPrefix(getProject()))) {
            GlobPatternMapper gm = new GlobPatternMapper();
            gm.setFrom("*");
            String prefix = zfs.getPrefix(getProject());
            if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                prefix += "/";
            }
            gm.setTo(prefix + "*");
            myMapper = gm;
        }
    }
    
    return myMapper;
}

private boolean isNonEmpty(String value) {
    return value != null && !value.equals("");
}