protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);
    if (isEmpty(initialResources)) {
        return handleEmptyInitialResources(filesets, zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    return handleNonEmptyInitialResources(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleEmptyInitialResources(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }

        handleEmptyBehavior(zipFile, needsUpdate);

        if (!zipFile.exists()) {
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

private ArchiveState handleNonEmptyInitialResources(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    Resource[][] newerResources = new Resource[filesets.length][];

    for (int i = 0; i < filesets.length; i++) {
        checkForZipFileSet(filesets, zipFile, initialResources, i);
    }

    for (int i = 0; i < filesets.length; i++) {
        needsUpdate = updateNewerResources(filesets, initialResources, newerResources, needsUpdate, i);

        if (needsUpdate && !doUpdate) {
            break;
        }
    }

    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private void checkForZipFileSet(FileSet[] filesets, File zipFile, Resource[][] initialResources, int i) {
    if (!(filesets[i] instanceof ZipFileSet) || ((ZipFileSet) filesets[i]).getSrc(getProject()) == null) {
        File base = filesets[i].getDir(getProject());

        for (int j = 0; j < initialResources[i].length; j++) {
            File resourceAsFile = FILE_UTILS.resolveFile(base, initialResources[i][j].getName());
            if (resourceAsFile.equals(zipFile)) {
                throw new BuildException("A zip file cannot include itself", getLocation());
            }
        }
    }
}

private boolean updateNewerResources(FileSet[] filesets, Resource[][] initialResources, Resource[][] newerResources, boolean needsUpdate, int i) {
    if (initialResources[i].length == 0) {
        newerResources[i] = new Resource[]{};
        return needsUpdate;
    }

    FileNameMapper myMapper = getFileNameMapper(filesets, i);

    newerResources[i] = selectOutOfDateResources(initialResources[i], myMapper);
    return needsUpdate || (newerResources[i].length > 0);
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