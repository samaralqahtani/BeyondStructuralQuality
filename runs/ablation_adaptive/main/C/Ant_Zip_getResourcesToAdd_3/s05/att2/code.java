protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);
    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate);
    }
    if (!zipFile.exists()) {
        return new ArchiveState(true, initialResources);
    }
    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }
    return handleNonEmptyResources(filesets, zipFile, initialResources, needsUpdate);
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate) {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, new Resource[0][0]);
        }
        handleEmptyBehavior(zipFile);
    }
    return new ArchiveState(needsUpdate, new Resource[0][0]);
}

private void handleEmptyBehavior(File zipFile) {
    if (emptyBehavior.equals("skip")) {
        logSkippingZipFile(zipFile);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }
}

private void logSkippingZipFile(File zipFile) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " not updated because no new files were included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private ArchiveState handleNonEmptyResources(FileSet[] filesets, File zipFile, Resource[][] initialResources, boolean needsUpdate) {
    Resource[][] newerResources = new Resource[filesets.length][];
    checkFileSets(filesets, initialResources, zipFile);
    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = getNewerResources(filesets, initialResources, i, needsUpdate);
        needsUpdate = needsUpdate || (newerResources[i].length > 0);
        if (needsUpdate && !doUpdate) {
            break;
        }
    }
    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }
    return new ArchiveState(needsUpdate, newerResources);
}

private void checkFileSets(FileSet[] filesets, Resource[][] initialResources, File zipFile) {
    for (int i = 0; i < filesets.length; i++) {
        if (!(fileset instanceof ZipFileSet) || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
            File base = filesets[i].getDir(getProject());
            checkResources(initialResources[i], base, zipFile);
        }
    }
}

private void checkResources(Resource[] resources, File base, File zipFile) {
    for (int j = 0; j < resources.length; j++) {
        File resourceAsFile = FILE_UTILS.resolveFile(base, resources[j].getName());
        if (resourceAsFile.equals(zipFile)) {
            throw new BuildException("A zip file cannot include itself", getLocation());
        }
    }
}

private Resource[] getNewerResources(FileSet[] filesets, Resource[][] initialResources, int index, boolean needsUpdate) {
    if (initialResources[index].length == 0) {
        return new Resource[] {};
    }
    FileNameMapper myMapper = getFileNameMapper(filesets[index]);
    Resource[] newerResources = selectOutOfDateResources(initialResources[index], myMapper);
    needsUpdate = needsUpdate || (newerResources.length > 0);
    return newerResources;
}

private FileNameMapper getFileNameMapper(FileSet fileset) {
    FileNameMapper myMapper = new IdentityMapper();
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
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
        GlobPatternMapper gm = new GlobPatternMapper();
        gm.setFrom("*");
        String prefix = zfs.getPrefix(getProject());
        if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
            prefix += "/";
        }
        gm.setTo(prefix + "*");
        myMapper = gm;
    }
    return myMapper;
}