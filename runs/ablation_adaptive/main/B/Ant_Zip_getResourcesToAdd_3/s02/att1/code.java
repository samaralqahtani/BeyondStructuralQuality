protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);
    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate, initialResources);
    }
    return handleNonEmptyResources(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }
        handleEmptyBehavior(zipFile);
    }
    return new ArchiveState(needsUpdate, initialResources);
}

private void handleEmptyBehavior(File zipFile) {
    if (emptyBehavior.equals("skip")) {
        logSkipping(zipFile);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }
}

private void logSkipping(File zipFile) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " not updated because no new files were included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private ArchiveState handleNonEmptyResources(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }
    return handleUpdate(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleUpdate(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    Resource[][] newerResources = new Resource[filesets.length][];
    checkFilesets(filesets, initialResources);
    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = getNewerResources(filesets, initialResources, i);
        needsUpdate = needsUpdate || (newerResources[i].length > 0);
        if (needsUpdate && !doUpdate) {
            return new ArchiveState(true, initialResources);
        }
    }
    return new ArchiveState(needsUpdate, newerResources);
}

private void checkFilesets(FileSet[] filesets, Resource[][] initialResources) {
    for (int i = 0; i < filesets.length; i++) {
        if (!(fileset instanceof ZipFileSet) || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
            checkResources(filesets[i].getDir(getProject()), initialResources[i]);
        }
    }
}

private void checkResources(File base, Resource[] resources) {
    for (Resource resource : resources) {
        File resourceAsFile = FILE_UTILS.resolveFile(base, resource.getName());
        if (resourceAsFile.equals(zipFile)) {
            throw new BuildException("A zip file cannot include itself", getLocation());
        }
    }
}

private Resource[] getNewerResources(FileSet[] filesets, Resource[][] initialResources, int i) {
    if (initialResources[i].length == 0) {
        return new Resource[] {};
    }
    FileNameMapper myMapper = getMapper(filesets[i]);
    return selectOutOfDateResources(initialResources[i], myMapper);
}

private FileNameMapper getMapper(FileSet fileset) {
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
        if (zfs.getFullpath(getProject()) != null && !zfs.getFullpath(getProject()).equals("")) {
            return getMergingMapper(zfs.getFullpath(getProject()));
        } else if (zfs.getPrefix(getProject()) != null && !zfs.getPrefix(getProject()).equals("")) {
            return getGlobPatternMapper(zfs.getPrefix(getProject()));
        }
    }
    return new IdentityMapper();
}

private FileNameMapper getMergingMapper(String fullPath) {
    MergingMapper fm = new MergingMapper();
    fm.setTo(fullPath);
    return fm;
}

private FileNameMapper getGlobPatternMapper(String prefix) {
    GlobPatternMapper gm = new GlobPatternMapper();
    gm.setFrom("*");
    if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
        prefix += "/";
    }
    gm.setTo(prefix + "*");
    return gm;
}