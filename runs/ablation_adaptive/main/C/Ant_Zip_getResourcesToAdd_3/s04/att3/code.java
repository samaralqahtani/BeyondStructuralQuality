protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    Resource[][] newerResources = getNewerResources(filesets, initialResources, zipFile);

    needsUpdate = checkIfResourcesAreNewer(newerResources);

    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private boolean checkIfResourcesAreNewer(Resource[][] newerResources) {
    for (Resource[] resources : newerResources) {
        if (resources.length > 0) {
            return true;
        }
    }
    return false;
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate) throws BuildException {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, new Resource[0][0]);
        }

        if (emptyBehavior.equals("skip")) {
            logEmptyBehavior(zipFile, "not updated because no new files were included.", Project.MSG_VERBOSE);
        } else if (emptyBehavior.equals("fail")) {
            throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
        } else {
            if (!zipFile.exists()) {
                needsUpdate = true;
            }
        }
    }

    return new ArchiveState(needsUpdate, new Resource[0][0]);
}

private void logEmptyBehavior(File zipFile, String message, int logLevel) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " " + message, logLevel);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private Resource[][] getNewerResources(FileSet[] filesets, Resource[][] initialResources, File zipFile) throws BuildException {
    Resource[][] newerResources = new Resource[filesets.length][];

    for (int i = 0; i < filesets.length; i++) {
        validateFileSet(filesets[i], initialResources[i], zipFile);
        newerResources[i] = selectOutOfDateResources(initialResources[i], getFileNameMapper(filesets[i]));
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

private FileNameMapper getFileNameMapper(FileSet fileset) {
    FileNameMapper myMapper = new IdentityMapper();
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
        myMapper = getZipFileSetMapper(zfs);
    }
    return myMapper;
}

private FileNameMapper getZipFileSetMapper(ZipFileSet zfs) {
    FileNameMapper myMapper;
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
    } else {
        myMapper = new IdentityMapper();
    }
    return myMapper;
}