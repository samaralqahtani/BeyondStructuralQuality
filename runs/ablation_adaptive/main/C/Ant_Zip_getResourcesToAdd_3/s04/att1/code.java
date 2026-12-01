protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    Resource[][] newerResources = getNewerResources(filesets, initialResources, zipFile);

    needsUpdate = Arrays.stream(newerResources).flatMap(Arrays::stream).toArray().length > 0;

    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate) throws BuildException {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        return handleEmptyFileSetResources(zipFile, needsUpdate);
    }

    return new ArchiveState(needsUpdate, new Resource[0][0]);
}

private ArchiveState handleEmptyFileSetResources(File zipFile, boolean needsUpdate) throws BuildException {
    if (needsUpdate && doUpdate) {
        return new ArchiveState(true, new Resource[0][0]);
    }

    if (emptyBehavior.equals("skip")) {
        logEmptyBehavior(zipFile, doUpdate ? Project.MSG_VERBOSE : Project.MSG_WARN);
    } else if (emptyBehavior.equals("fail")) {
        throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }

    return new ArchiveState(needsUpdate, new Resource[0][0]);
}

private void logEmptyBehavior(File zipFile, int logLevel) {
    String message = doUpdate ? archiveType + " archive " + zipFile + " not updated because no new files were included."
            : "Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.";
    logWhenWriting(message, logLevel);
}

private Resource[][] getNewerResources(FileSet[] filesets, Resource[][] initialResources, File zipFile) throws BuildException {
    Resource[][] newerResources = new Resource[filesets.length][];

    for (int i = 0; i < filesets.length; i++) {
        validateResources(filesets[i], initialResources[i], zipFile);
        newerResources[i] = initialResources[i].length == 0 ? new Resource[] {} : getUpdatedResources(filesets[i], initialResources[i]);
    }

    return newerResources;
}

private void validateResources(FileSet fileset, Resource[] resources, File zipFile) throws BuildException {
    if (!(fileset instanceof ZipFileSet) || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
        File base = fileset.getDir(getProject());

        for (Resource resource : resources) {
            File resourceAsFile = FILE_UTILS.resolveFile(base, resource.getName());
            if (resourceAsFile.equals(zipFile)) {
                throw new BuildException("A zip file cannot include itself", getLocation());
            }
        }
    }
}

private Resource[] getUpdatedResources(FileSet fileset, Resource[] resources) {
    FileNameMapper myMapper = fileset instanceof ZipFileSet ? getMapper((ZipFileSet) fileset) : new IdentityMapper();
    return selectOutOfDateResources(resources, myMapper);
}

private FileNameMapper getMapper(ZipFileSet zfs) {
    String fullPath = zfs.getFullpath(getProject());
    String prefix = zfs.getPrefix(getProject());

    if (fullPath != null && !fullPath.equals("")) {
        MergingMapper fm = new MergingMapper();
        fm.setTo(fullPath);
        return fm;
    } else if (prefix != null && !prefix.equals("")) {
        GlobPatternMapper gm = new GlobPatternMapper();
        gm.setFrom("*");
        gm.setTo((!prefix.endsWith("/") && !prefix.endsWith("\\") ? prefix + "/" : prefix) + "*");
        return gm;
    }

    return new IdentityMapper();
}