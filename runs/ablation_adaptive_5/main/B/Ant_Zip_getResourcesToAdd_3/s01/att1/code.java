protected ArchiveState getResourcesToAdd(FileSet[] filesets,
                                         File zipFile,
                                         boolean needsUpdate)
        throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return getArchiveStateForEmptyResources(initialResources, zipFile,
                                                needsUpdate);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    checkForSelfInclusion(filesets, initialResources, zipFile);

    Resource[][] newerResources = new Resource[filesets.length][];
    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = getOutOfDateResources(filesets[i],
                                                  initialResources[i]);
        needsUpdate = needsUpdate || newerResources[i].length > 0;

        if (needsUpdate && !doUpdate) {
            return new ArchiveState(true, initialResources);
        }
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private ArchiveState getArchiveStateForEmptyResources(
        Resource[][] initialResources, File zipFile, boolean needsUpdate)
        throws BuildException {
    if (!Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        return new ArchiveState(needsUpdate, initialResources);
    }

    if (needsUpdate && doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    if ("skip".equals(emptyBehavior)) {
        logEmptyArchiveSkipped(zipFile);
    } else if ("fail".equals(emptyBehavior)) {
        throw new BuildException("Cannot create " + archiveType
                                 + " archive " + zipFile
                                 + ": no files were included.",
                                 getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }

    return new ArchiveState(needsUpdate, initialResources);
}

private void logEmptyArchiveSkipped(File zipFile) {
    if (doUpdate) {
        logWhenWriting(archiveType + " archive " + zipFile
                       + " not updated because no new files were included.",
                       Project.MSG_VERBOSE);
    } else {
        logWhenWriting("Warning: skipping " + archiveType
                       + " archive " + zipFile
                       + " because no files were included.",
                       Project.MSG_WARN);
    }
}

private void checkForSelfInclusion(FileSet[] filesets,
                                   Resource[][] resources,
                                   File zipFile)
        throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
        if (hasExternalArchiveSource(filesets[i])) {
            continue;
        }

        File baseDir = filesets[i].getDir(getProject());
        for (int j = 0; j < resources[i].length; j++) {
            File resourceFile =
                FILE_UTILS.resolveFile(baseDir, resources[i][j].getName());
            if (resourceFile.equals(zipFile)) {
                throw new BuildException("A zip file cannot include itself",
                                         getLocation());
            }
        }
    }
}

private boolean hasExternalArchiveSource(FileSet fileset) {
    return fileset instanceof ZipFileSet
        && ((ZipFileSet) fileset).getSrc(getProject()) != null;
}

private Resource[] getOutOfDateResources(FileSet fileset,
                                         Resource[] resources) {
    if (resources.length == 0) {
        return new Resource[0];
    }

    return selectOutOfDateResources(resources, createMapper(fileset));
}

private FileNameMapper createMapper(FileSet fileset) {
    if (!(fileset instanceof ZipFileSet)) {
        return new IdentityMapper();
    }

    ZipFileSet zipFileSet = (ZipFileSet) fileset;
    String fullPath = zipFileSet.getFullpath(getProject());
    if (fullPath != null && fullPath.length() > 0) {
        MergingMapper mapper = new MergingMapper();
        mapper.setTo(fullPath);
        return mapper;
    }

    String prefix = zipFileSet.getPrefix(getProject());
    if (prefix != null && prefix.length() > 0) {
        GlobPatternMapper mapper = new GlobPatternMapper();
        mapper.setFrom("*");
        mapper.setTo(appendPathSeparator(prefix) + "*");
        return mapper;
    }

    return new IdentityMapper();
}

private String appendPathSeparator(String prefix) {
    if (prefix.endsWith("/") || prefix.endsWith("\\")) {
        return prefix;
    }
    return prefix + "/";
}