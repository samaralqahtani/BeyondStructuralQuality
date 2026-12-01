protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    validateResources(filesets, zipFile, initialResources);

    Resource[][] newerResources = getNewerResources(filesets, initialResources, needsUpdate);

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

        if ("skip".equals(emptyBehavior)) {
            logEmptyBehavior(zipFile, Project.MSG_VERBOSE, "not updated because no new files were included.");
        } else if ("fail".equals(emptyBehavior)) {
            throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
        } else {
            if (!zipFile.exists()) {
                needsUpdate = true;
            }
        }
    }
    return new ArchiveState(needsUpdate, initialResources);
}

private void logEmptyBehavior(File zipFile, int logLevel, String message) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " " + message, logLevel);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private void validateResources(FileSet[] filesets, File zipFile, Resource[][] initialResources) throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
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
}

private Resource[][] getNewerResources(FileSet[] filesets, Resource[][] initialResources, boolean needsUpdate) {
    Resource[][] newerResources = new Resource[filesets.length][];

    for (int i = 0; i < filesets.length; i++) {
        if (initialResources[i].length == 0) {
            newerResources[i] = new Resource[] {};
            continue;
        }

        FileNameMapper mapper = getFileNameMapper(filesets[i]);
        newerResources[i] = selectOutOfDateResources(initialResources[i], mapper);
        needsUpdate = needsUpdate || (newerResources[i].length > 0);

        if (needsUpdate && !doUpdate) {
            break;
        }
    }
    return newerResources;
}

private FileNameMapper getFileNameMapper(FileSet fileset) {
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
        String fullPath = zfs.getFullpath(getProject());
        String prefix = zfs.getPrefix(getProject());

        if (fullPath != null && !fullPath.equals("")) {
            MergingMapper fm = new MergingMapper();
            fm.setTo(fullPath);
            return fm;
        } else if (prefix != null && !prefix.equals("")) {
            GlobPatternMapper gm = new GlobPatternMapper();
            gm.setFrom("*");
            if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                prefix += "/";
            }
            gm.setTo(prefix + "*");
            return gm;
        }
    }
    return new IdentityMapper();
}