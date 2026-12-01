protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    validateResources(filesets, initialResources, zipFile);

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

        switch (emptyBehavior) {
            case "skip":
                logEmptyBehavior(zipFile, Project.MSG_VERBOSE, "not updated because no new files were included.");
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

private void logEmptyBehavior(File zipFile, int logLevel, String message) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " " + message, logLevel);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private void validateResources(FileSet[] filesets, Resource[][] initialResources, File zipFile) throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
        if (!(fileset instanceof ZipFileSet) || ((ZipFileSet) fileset).getSrc(getProject()) == null) {
            File base = filesets[i].getDir(getProject());
            for (Resource resource : initialResources[i]) {
                File resourceAsFile = FILE_UTILS.resolveFile(base, resource.getName());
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
            newerResources[i] = new Resource[]{};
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

        if (fullPath != null && !fullPath.isEmpty()) {
            MergingMapper mergingMapper = new MergingMapper();
            mergingMapper.setTo(fullPath);
            return mergingMapper;
        } else if (prefix != null && !prefix.isEmpty()) {
            GlobPatternMapper globMapper = new GlobPatternMapper();
            globMapper.setFrom("*");
            if (!prefix.endsWith("/") && !prefix.endsWith("\\")) {
                prefix += "/";
            }
            globMapper.setTo(prefix + "*");
            return globMapper;
        }
    }
    return new IdentityMapper();
}