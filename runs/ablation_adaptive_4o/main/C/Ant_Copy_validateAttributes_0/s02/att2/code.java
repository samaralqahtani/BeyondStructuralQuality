protected void validateAttributes() throws BuildException {
    validateSourceAndDestination();
    validateFileAndResourceCollection();
    validateDestinationFile();
}

private void validateSourceAndDestination() throws BuildException {
    if (file == null && rcs.size() == 0) {
        throw new BuildException("Specify at least one source--a file or a resource collection.");
    }
    if (destFile != null && destDir != null) {
        throw new BuildException("Only one of tofile and todir may be set.");
    }
    if (destFile == null && destDir == null) {
        throw new BuildException("One of tofile or todir must be set.");
    }
}

private void validateFileAndResourceCollection() throws BuildException {
    if (file != null && file.isDirectory()) {
        throw new BuildException("Use a resource collection to copy directories.");
    }
    if (destFile != null && rcs.size() > 0) {
        validateResourceCollectionForSingleFile();
    }
}

private void validateResourceCollectionForSingleFile() throws BuildException {
    if (rcs.size() > 1) {
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    validateResourceCollection(rc);
}

private void validateResourceCollection(ResourceCollection rc) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    }
    handleSingleResource(rc);
}

private void handleSingleResource(ResourceCollection rc) throws BuildException {
    if (rc.size() == 1) {
        Resource res = (Resource) rc.iterator().next();
        FileProvider fileProvider = (FileProvider) res.as(FileProvider.class);
        if (file == null) {
            assignFileOrSingleResource(fileProvider, res);
        } else {
            throw new BuildException("Cannot concatenate multiple files into a single file.");
        }
    } else {
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
}

private void assignFileOrSingleResource(FileProvider fileProvider, Resource res) {
    if (fileProvider != null) {
        file = fileProvider.getFile();
    } else {
        singleResource = res;
    }
    rcs.removeElementAt(0);
}

private void validateDestinationFile() {
    if (destFile != null) {
        destDir = destFile.getParentFile();
    }
}