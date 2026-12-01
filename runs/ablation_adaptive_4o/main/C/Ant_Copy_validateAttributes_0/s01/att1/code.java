protected void validateAttributes() throws BuildException {
    validateSource();
    validateDestination();
    validateFileAndResourceCollection();
    handleSingleResource();
    setDestinationDirectory();
}

private void validateSource() throws BuildException {
    if (file == null && rcs.isEmpty()) {
        throw new BuildException("Specify at least one source--a file or a resource collection.");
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

private void validateFileAndResourceCollection() throws BuildException {
    if (file != null && file.isDirectory()) {
        throw new BuildException("Use a resource collection to copy directories.");
    }
    if (destFile != null && !rcs.isEmpty()) {
        validateResourceCollectionForSingleFile();
    }
}

private void validateResourceCollectionForSingleFile() throws BuildException {
    if (rcs.size() > 1) {
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    }
}

private void handleSingleResource() throws BuildException {
    if (destFile != null && !rcs.isEmpty() && rcs.size() == 1) {
        ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
        if (rc.size() == 1) {
            Resource res = (Resource) rc.iterator().next();
            FileProvider fileProvider = (FileProvider) res.as(FileProvider.class);
            if (file == null) {
                if (fileProvider != null) {
                    file = fileProvider.getFile();
                } else {
                    singleResource = res;
                }
                rcs.removeElementAt(0);
            } else {
                throw new BuildException("Cannot concatenate multiple files into a single file.");
            }
        } else {
            throw new BuildException("Cannot concatenate multiple files into a single file.");
        }
    }
}

private void setDestinationDirectory() {
    if (destFile != null) {
        destDir = destFile.getParentFile();
    }
}