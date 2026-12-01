protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    Resource[][] newerResources = processFileSets(filesets, initialResources, zipFile);

    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate, Resource[][] initialResources) throws BuildException {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }

        switch (emptyBehavior) {
            case "skip":
                logSkipBehavior(zipFile);
                break;
            case "fail":
                throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
            default:
                if (!zipFile.exists()) {
                    needsUpdate = true;
                }
        }
    }
    return new ArchiveState(needsUpdate, initialResources);
}

private void logSkipBehavior(File zipFile) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " not updated because no new files were included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private Resource[][] processFileSets(FileSet[] filesets, Resource[][] initialResources, File zipFile) throws BuildException {
    Resource[][] newerResources = new Resource[filesets.length][];

    for (int i = 0; i < filesets.length; i++) {
        validateFileSet(filesets[i], initialResources[i], zipFile);
    }

    boolean needsUpdate = false;
    for (int i = 0; i < filesets.length; i++) {
        if (initialResources[i].length == 0) {
            newerResources[i] = new Resource[]{};
            continue;
        }

        FileNameMapper myMapper = createFileNameMapper(filesets[i]);
        newerResources[i] = selectOutOfDateResources(initialResources[i], myMapper);
        needsUpdate = needsUpdate || (newerResources[i].length > 0);

        if (needsUpdate && !doUpdate) {
            break;
        }
    }

    return newerResources;
}

private void validateFileSet(FileSet fileset, Resource[] resources, File zipFile) throws BuildException {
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

private FileNameMapper createFileNameMapper(FileSet fileset) {
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
        if (zfs.getFullpath(getProject()) != null && !zfs.getFullpath(getProject()).isEmpty()) {
            MergingMapper fm = new MergingMapper();
            fm.setTo(zfs.getFullpath(getProject()));
            return fm;
        } else if (zfs.getPrefix(getProject()) != null && !zfs.getPrefix(getProject()).isEmpty()) {
            GlobPatternMapper gm = new GlobPatternMapper();
            gm.setFrom("*");
            String prefix = zfs.getPrefix(getProject());
            if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                prefix += "/";
            }
            gm.setTo(prefix + "*");
            return gm;
        }
    }
    return new IdentityMapper();
}