protected void validateAttributes() throws BuildException {
    validateSourceAttributes();
    validateDestinationAttributes();
    validateFileAndResourceCollections();
    handleDestFileParentDirectory();
}

private void validateSourceAttributes() throws BuildException {
    if (file == null && rcs.size() == 0) {
        throw new BuildException(
            "Specify at least one source--a file or a resource collection.");
    }
    
    if (file != null && file.isDirectory()) {
        throw new BuildException("Use a resource collection to copy directories.");
    }
}

private void validateDestinationAttributes() throws BuildException {
    if (destFile != null && destDir != null) {
        throw new BuildException(
            "Only one of tofile and todir may be set.");
    }
    
    if (destFile == null && destDir == null) {
        throw new BuildException("One of tofile or todir must be set.");
    }
}

private void validateFileAndResourceCollections() throws BuildException {
    if (destFile != null && rcs.size() > 0) {
        processResourceCollectionsForDestFile();
    }
}

private void processResourceCollectionsForDestFile() throws BuildException {
    if (rcs.size() > 1) {
        throw new BuildException(
            "Cannot concatenate multiple files into a single file.");
    }
    
    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    validateResourceCollection(rc);
    
    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    } else if (rc.size() == 1) {
        processSingleResource(rc);
    } else {
        throw new BuildException(
            "Cannot concatenate multiple files into a single file.");
    }
}

private void validateResourceCollection(ResourceCollection rc) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are"
                                 + " supported.");
    }
}

private void processSingleResource(ResourceCollection rc) throws BuildException {
    Resource res = (Resource) rc.iterator().next();
    FileProvider r = (FileProvider) res.as(FileProvider.class);
    
    if (file == null) {
        if (r != null) {
            file = r.getFile();
        } else {
            singleResource = res;
        }
        rcs.removeElementAt(0);
    } else {
        throw new BuildException(
            "Cannot concatenate multiple files into a single file.");
    }
}

private void handleDestFileParentDirectory() {
    if (destFile != null) {
        destDir = destFile.getParentFile();
    }
}