protected void validateAttributes() throws BuildException {
    validateSourceAttributes();
    validateDestinationAttributes();
    handleResourceCollectionSpecialCases();
    adjustDestinationDirectory();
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
        throw new BuildException("Only one of tofile and todir may be set.");
    }
    
    if (destFile == null && destDir == null) {
        throw new BuildException("One of tofile or todir must be set.");
    }
}

private void handleResourceCollectionSpecialCases() throws BuildException {
    if (destFile != null && rcs.size() > 0) {
        handleMultipleResourceCollections();
    }
}

private void handleMultipleResourceCollections() throws BuildException {
    if (rcs.size() > 1) {
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
    
    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    validateSingleResourceCollection(rc);
}

private void validateSingleResourceCollection(ResourceCollection rc) throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
    
    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    } else if (rc.size() == 1) {
        handleSingleResource(rc);
    } else {
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
}

private void handleSingleResource(ResourceCollection rc) {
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
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
}

private void adjustDestinationDirectory() {
    if (destFile != null) {
        destDir = destFile.getParentFile();
    }
}