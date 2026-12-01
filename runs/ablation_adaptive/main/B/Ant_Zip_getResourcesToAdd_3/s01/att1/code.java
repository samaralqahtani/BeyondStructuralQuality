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
        logSkip(zipFile);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }
}

private void logSkip(File zipFile) {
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
    return checkForNewerResources(filesets, needsUpdate, initialResources);
}

private ArchiveState checkForNewerResources(FileSet[] filesets, boolean needsUpdate, Resource[][] initialResources) {
    Resource[][] newerResources = new Resource[filesets.length][];
    for (int i = 0; i < filesets.length; i++) {
        checkForSelfInclusion(filesets, initialResources, i);
        newerResources[i] = getNewerResources(filesets, initialResources, i);
        needsUpdate = needsUpdate || (newerResources[i].length > 0);
        if (needsUpdate && !doUpdate) {
            return new ArchiveState(true, initialResources);
        }
    }
    return new ArchiveState(needsUpdate, newerResources);
}

private void checkForSelfInclusion(FileSet[] filesets, Resource[][] initialResources, int i) {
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

private Resource[] getNewerResources(FileSet[] filesets, Resource[][] initialResources, int i) {
    if (initialResources[i].length == 0) {
        return new Resource[]{};
    }
    FileNameMapper myMapper = getFileNameMapper(filesets, i);
    return selectOutOfDateResources(initialResources[i], myMapper);
}

private FileNameMapper getFileNameMapper(FileSet[] filesets, int i) {
    FileNameMapper myMapper = new IdentityMapper();
    if (filesets[i] instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) filesets[i];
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
    }
    return myMapper;
}