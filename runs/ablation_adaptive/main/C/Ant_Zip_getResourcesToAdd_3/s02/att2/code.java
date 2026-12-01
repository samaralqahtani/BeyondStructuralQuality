protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);
    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate, initialResources);
    }
    return handleNonEmptyResources(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate, Resource[][] initialResources) throws BuildException {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }
        handleEmptyBehavior(zipFile);
    }
    return new ArchiveState(needsUpdate, initialResources);
}

private void handleEmptyBehavior(File zipFile) throws BuildException {
    if (emptyBehavior.equals("skip")) {
        logSkip(zipFile);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
    } else {
        if (!zipFile.exists())  {
            needsUpdate = true;
        }
    }
}

private void logSkip(File zipFile) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " not updated because no new files were included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private ArchiveState handleNonEmptyResources(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) throws BuildException {
    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }
    return handleUpdate(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleUpdate(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) throws BuildException {
    Resource[][] newerResources = new Resource[filesets.length][];
    checkFilesets(filesets, initialResources, zipFile);
    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = getNewerResources(filesets, initialResources, i, needsUpdate);
        if (needsUpdate && !doUpdate) {
            return new ArchiveState(true, initialResources);
        }
    }
    return new ArchiveState(needsUpdate, newerResources);
}

private void checkFilesets(FileSet[] filesets, Resource[][] initialResources, File zipFile) throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
        if (!(filesets[i] instanceof ZipFileSet) || ((ZipFileSet) filesets[i]).getSrc(getProject()) == null) {
            File base = filesets[i].getDir(getProject());
            checkResources(initialResources, zipFile, i, base);
        }
    }
}

private void checkResources(Resource[][] initialResources, File zipFile, int i, File base) throws BuildException {
    for (int j = 0; j < initialResources[i].length; j++) {
        File resourceAsFile = FILE_UTILS.resolveFile(base, initialResources[i][j].getName());
        if (resourceAsFile.equals(zipFile)) {
            throw new BuildException("A zip file cannot include itself", getLocation());
        }
    }
}

private Resource[] getNewerResources(FileSet[] filesets, Resource[][] initialResources, int i, boolean needsUpdate) {
    if (initialResources[i].length == 0) {
        return new Resource[]{};
    }
    FileNameMapper myMapper = getFileNameMapper(filesets, i);
    Resource[] newerResources = selectOutOfDateResources(initialResources[i], myMapper);
    needsUpdate = needsUpdate || (newerResources.length > 0);
    return newerResources;
}

private FileNameMapper getFileNameMapper(FileSet[] filesets, int i) {
    FileNameMapper myMapper = new IdentityMapper();
    if (filesets[i] instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) filesets[i];
        myMapper = getZipFileSetMapper(zfs, myMapper);
    }
    return myMapper;
}

private FileNameMapper getZipFileSetMapper(ZipFileSet zfs, FileNameMapper myMapper) {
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