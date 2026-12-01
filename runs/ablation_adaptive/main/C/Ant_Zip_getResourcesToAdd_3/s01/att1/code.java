protected ArchiveState getResourcesToAdd(FileSet[] filesets, File zipFile, boolean needsUpdate) throws BuildException {
    Resource[][] initialResources = grabResources(filesets);
    if (isEmpty(initialResources)) {
        return handleEmptyResources(zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists()) {
        return new ArchiveState(true, initialResources);
    }

    if (needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    return handleNonEmptyResources(filesets, zipFile, needsUpdate, initialResources);
}

private ArchiveState handleEmptyResources(File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    if (Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        if (needsUpdate && doUpdate) {
            return new ArchiveState(true, initialResources);
        }

        if (emptyBehavior.equals("skip")) {
            logEmptyBehavior(zipFile);
        } else if (emptyBehavior.equals("fail")) {
            throw new BuildException("Cannot create " + archiveType + " archive " + zipFile + ": no files were included.", getLocation());
        } else {
            if (!zipFile.exists()) {
                needsUpdate = true;
            }
        }
    }

    return new ArchiveState(needsUpdate, initialResources);
}

private void logEmptyBehavior(File zipFile) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile + " not updated because no new files were" + " included.", Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType + " archive " + zipFile + " because no files were included.", Project.MSG_WARN);
    }
}

private ArchiveState handleNonEmptyResources(FileSet[] filesets, File zipFile, boolean needsUpdate, Resource[][] initialResources) {
    Resource[][] newerResources = new Resource[filesets.length][];

    checkFilesets(filesets, initialResources, zipFile);

    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = processFileset(filesets[i], initialResources[i]);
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

private void checkFilesets(FileSet[] filesets, Resource[][] initialResources, File zipFile) {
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

private Resource[] processFileset(FileSet fileset, Resource[] initialResources) {
    if (initialResources.length == 0) {
        return new Resource[]{};
    }

    FileNameMapper myMapper = getFileNameMapper(fileset);

    return selectOutOfDateResources(initialResources, myMapper);
}

private FileNameMapper getFileNameMapper(FileSet fileset) {
    FileNameMapper myMapper = new IdentityMapper();
    if (fileset instanceof ZipFileSet) {
        ZipFileSet zfs = (ZipFileSet) fileset;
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