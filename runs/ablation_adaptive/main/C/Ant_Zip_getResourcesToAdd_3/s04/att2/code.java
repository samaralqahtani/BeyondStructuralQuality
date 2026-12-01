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
    boolean needsUpdate = false;
    for (int i = 0; i < newerResources.length; i++) {
        if (newerResources[i].length > 0) {
            needsUpdate = true;
            break;
        }
    }
    return needsUpdate;
}

// Other methods remain the same as in the previous attempt