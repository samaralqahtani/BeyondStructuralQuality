protected ArchiveState getResourcesToAdd(FileSet[] filesets,
                                         File zipFile,
                                         boolean needsUpdate)
        throws BuildException {
    Resource[][] initialResources = grabResources(filesets);

    if (isEmpty(initialResources)) {
        return getEmptyArchiveState(initialResources, zipFile, needsUpdate);
    }

    if (!zipFile.exists() || (needsUpdate && !doUpdate)) {
        return new ArchiveState(true, initialResources);
    }

    checkForArchiveSelfInclusion(filesets, initialResources, zipFile);

    Resource[][] newerResources = new Resource[filesets.length][];
    for (int i = 0; i < filesets.length; i++) {
        newerResources[i] = getOutOfDateResources(filesets[i],
                                                  initialResources[i]);

        if (newerResources[i].length > 0) {
            needsUpdate = true;
        }

        if (needsUpdate && !doUpdate) {
            return new ArchiveState(true, initialResources);
        }
    }

    return new ArchiveState(needsUpdate, newerResources);
}

private ArchiveState getEmptyArchiveState(Resource[][] resources,
                                          File zipFile,
                                          boolean needsUpdate)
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
        throw new BuildException("Cannot create " + archiveType
                                 + " archive " + zipFile
                                 + ": no files were included.",
                                 getLocation());
    } else if (!zipFile.exists()) {
        needsUpdate = true;
    }

    return new ArchiveState(needsUpdate, resources);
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

private void checkForArchiveSelfInclusion(FileSet[] filesets,
                                          Resource[][] resources,
                                          File zipFile)
        throws BuildException {
    for (int i = 0; i < filesets.length; i++) {
        if (isArchiveFileSet(filesets[i])) {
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

private boolean isArchiveFileSet(FileSet fileSet) {
    return fileSet instanceof ZipFileSet
        && ((ZipFileSet) fileSet).getSrc(getProject()) != null;
}

private Resource[] getOutOfDateResources(FileSet fileSet,
                                         Resource[] resources) {
    if (resources.length == 0) {
        return new Resource[] {};
    }

    return selectOutOfDateResources(resources, createMapper(fileSet));
}

private FileNameMapper createMapper(FileSet fileSet) {
    if (!(fileSet instanceof ZipFileSet)) {
        return new IdentityMapper();
    }

    ZipFileSet zipFileSet = (ZipFileSet) fileSet;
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
        mapper.setTo(normalizePrefix(prefix) + "*");
        return mapper;
    }

    return new IdentityMapper();
}

private String normalizePrefix(String prefix) {
    if (prefix.endsWith("/") || prefix.endsWith("\\")) {
        return prefix;
    }
    return prefix + "/";
}