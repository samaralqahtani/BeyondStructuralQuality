protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);
    if (isEmpty(initialResources)) {
        return handleEmptyInitialResources(zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    Resource[][] newerResources = getNewerResources(filesets, initialResources, zipFile);
    needsUpdate = checkIfNeedsUpdate(newerResources, needsUpdate);

    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private ArchiveState handleEmptyInitialResources(File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }

        handleEmptyBehavior(zipFile, needsUpdate);

        if (!zipFile.exists())  {
            needsUpdate = true;
        }
    }

    return new ArchiveState(needsUpdate, initialResources);
}

private void handleEmptyBehavior(File zipFile, boolean needsUpdate) {
    if (emptyBehavior.equals("skip")) {
        handleSkipBehavior(zipFile, needsUpdate);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
    }
}

private void handleSkipBehavior(File zipFile, boolean needsUpdate) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " not updated because no new files were included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private Resource[][] getNewerResources(FileSet[] filesets, Resource[][] initialResources, File zipFile) {
    Resource[][] newerResources = new Resource[filesets.length][];

    for (int i = 0; i < filesets.length; i++) {
        validateFileSet(filesets, initialResources, zipFile, i);
        newerResources[i] = getNewerResourcesForFileSet(filesets, initialResources, i);
    }

    return newerResources;
}

private void validateFileSet(FileSet[] filesets, Resource[][] initialResources, File zipFile, int i) {
    if (!(fileset instanceof ZipFileSet) || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
        File base = filesets[i].getDir(getProject());

        for (int j = 0; j < initialResources[i].length; j++) {
            File resourceAsFile = FILE_UTILS.resolveFile(base, initialResources[i][j].getName());
            if (resourceAsFile.equals(zipFile)) {
                throw new BuildException("A zip file cannot include itself", getLocation());
            }
        }
    }
}

private Resource[] getNewerResourcesForFileSet(FileSet[] filesets, Resource[][] initialResources, int i) {
    if (initialResources[i].length == 0) {
        return new Resource[] {};
    }

    FileNameMapper myMapper = getFileNameMapper(filesets, i);
    return selectOutOfDateResources(initialResources[i], myMapper);
}

private FileNameMapper getFileNameMapper(FileSet[] filesets, int i) {
    FileNameMapper myMapper = new IdentityMapper();
    if (filesets[i] instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) filesets[i];
        myMapper = getMapperForZipFileSet(zfs, myMapper);
    }
    return myMapper;
}

private FileNameMapper getMapperForZipFileSet(ZipFileSet zfs, FileNameMapper myMapper) {
    if (zfs.getFullpath(getProject()) != null && !zfs.getFullpath(getProject()).equals("")) {
        MergingMapper fm = new MergingMapper();
        fm.setTo(zfs.getFullpath(getProject()));
        myMapper = fm;
    } else if (zfs.getPrefix(getProject()) != null && !zfs.getPrefix(getProject()).equals("")) {
        myMapper = getMapperForPrefix(zfs);
    }
    return myMapper;
}

private FileNameMapper getMapperForPrefix(ZipFileSet zfs) {
    GlobPatternMapper gm = new GlobPatternMapper();
    gm.setFrom("*");
    String prefix = zfs.getPrefix(getProject());
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    gm.setTo(prefix + "*");
    return gm;
}

private boolean checkIfNeedsUpdate(Resource[][] newerResources, boolean needsUpdate) {
    for (Resource[] newerResource : newerResources) {
        needsUpdate = needsUpdate || (newerResource.length > 0);
        if (needsUpdate && !doUpdate) {
            break;
        }
    }
    return needsUpdate;
}