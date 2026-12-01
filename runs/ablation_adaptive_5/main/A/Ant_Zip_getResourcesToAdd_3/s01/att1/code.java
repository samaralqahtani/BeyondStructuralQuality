protected ArchiveState getResourcesToAdd(FileSet[] filesets,
                                         File zipFile,
                                         boolean needsUpdate)
        throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return createEmptyArchiveState(zipFile, needsUpdate, initialResources);
    }

    if (!zipFile.exists() || needsUpdate && !doUpdate) {
        return new ArchiveState(true, initialResources);
    }

    validateArchiveDoesNotIncludeItself(filesets, initialResources, zipFile);

    Resource[][] newerResources = new Resource[filesets.length][];
    boolean updateRequired = needsUpdate;

    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = findOutOfDateResources(filesets[i],
                                                   initialResources[i]);
        updateRequired |= newerResources[i].length > 0;

        if (updateRequired && !doUpdate) {
            return new ArchiveState(true, initialResources);
        }
    }

    return new ArchiveState(updateRequired, newerResources);
}

private ArchiveState createEmptyArchiveState(File zipFile,
                                             boolean needsUpdate,
                                             Resource[][] resources)
        throws BuildException {
    if (!Boolean.FALSE.equals(haveNonFileSetResourcesToAdd.get())) {
        return new ArchiveState(needsUpdate, resources);
    }

    if (needsUpdate && doUpdate) {
        return new ArchiveState(true, resources);
    }

    if ("skip".equals(emptyBehavior)) {
        logEmptyArchiveSkipped(zipFile);
    } else if ("fail".equals(emptyBehavior)) {
        throw new BuildException(
                "Cannot create " + archiveType + " archive " + zipFile
                        + ": no files were included.",
                getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }

    return new ArchiveState(needsUpdate, resources);
}

private void logEmptyArchiveSkipped(File zipFile) {
    if (doUpdate) {
        logWhenWriting(
                archiveType + " archive " + zipFile
                        + " not updated because no new files were included.",
                Project.MSG_VERBOSE);
        return;
    }

    logWhenWriting(
            "Warning: skipping " + archiveType + " archive " + zipFile
                    + " because no files were included.",
            Project.MSG_WARN);
}

private void validateArchiveDoesNotIncludeItself(FileSet[] filesets,
                                                 Resource[][] resources,
                                                 File zipFile)
        throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
        if (isArchiveBackedFileSet(filesets[i])) {
            continue;
        }

        File baseDirectory = filesets[i].getDir(getProject());
        for (Resource resource : resources[i]) {
            File resourceFile =
                    FILE_UTILS.resolveFile(baseDirectory, resource.getName());
            if (resourceFile.equals(zipFile)) {
                throw new BuildException(
                        "A zip file cannot include itself", getLocation());
            }
        }
    }
}

private boolean isArchiveBackedFileSet(FileSet fileset) {
    return fileset instanceof ZipFileSet
            && ((ZipFileSet) fileset).getSrc(getProject()) != null;
}

private Resource[] findOutOfDateResources(FileSet fileset,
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
    if (fullPath != null && !fullPath.isEmpty()) {
        MergingMapper mapper = new MergingMapper();
        mapper.setTo(fullPath);
        return mapper;
    }

    String prefix = zipFileSet.getPrefix(getProject());
    if (prefix == null || prefix.isEmpty()) {
        return new IdentityMapper();
    }

    GlobPatternMapper mapper = new GlobPatternMapper();
    mapper.setFrom("*");
    mapper.setTo(normalizePrefix(prefix) + "*");
    return mapper;
}

private String normalizePrefix(String prefix) {
    return prefix.endsWith("/") || prefix.endsWith("\\")
            ? prefix
            : prefix + "/";
}