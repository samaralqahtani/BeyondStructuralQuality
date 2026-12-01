protected void validateAttributes() throws BuildException {
    validateSource();
    validateDestination();
    validateSourceFile();

    if (destFile != null && rcs.size() > 0) {
        validateSingleResourceCollection();
    }

    if (destFile != null) {
        destDir = destFile.getParentFile();
    }
}

private void validateSource() throws BuildException {
    if (file == null && rcs.size() == 0) {
        throw new BuildException(
            "Specify at least one source--a file or a resource collection.");
    }
}

private void validateDestination() throws BuildException {
    if (destFile != null && destDir != null) {
        throw new BuildException("Only one of tofile and todir may be set.");
    }
    if (destFile == null && destDir == null) {
        throw new BuildException("One of tofile or todir must be set.");
    }
}

private void validateSourceFile() throws BuildException {
    if (file != null && file.isDirectory()) {
        throw new BuildException(
            "Use a resource collection to copy directories.");
    }
}

private void validateSingleResourceCollection() throws BuildException {
    if (rcs.size() != 1) {
        throwMultipleSourcesToSingleFile();
    }

    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    validateResourceCollectionType(rc);

    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    }
    if (rc.size() != 1 || file != null) {
        throwMultipleSourcesToSingleFile();
    }

    assignSingleResource(rc);
    rcs.removeElementAt(0);
}

private void validateResourceCollectionType(ResourceCollection rc)
    throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
}

private void assignSingleResource(ResourceCollection rc) {
    Resource resource = (Resource) rc.iterator().next();
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);

    if (provider != null) {
        file = provider.getFile();
    } else {
        singleResource = resource;
    }
}

private void throwMultipleSourcesToSingleFile() throws BuildException {
    throw new BuildException(
        "Cannot concatenate multiple files into a single file.");
}