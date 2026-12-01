protected void validateAttributes() throws BuildException {
    validateSource();
    validateDestination();
    validateFileAndResourceCollection();
    if (destFile != null) {
        destDir = destFile.getParentFile();
    }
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
        validateResourceCollection();
    }
}

private void validateResourceCollection() throws BuildException {
    if (rcs.size() > 1 || !isSingleValidResource()) {
        throw new BuildException("Cannot concatenate multiple files into a single file.");
    }
}

private boolean isSingleValidResource() throws BuildException {
    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    }
    return handleSingleResource(rc);
}

private boolean handleSingleResource(ResourceCollection rc) throws BuildException {
    if (rc.size() == 1) {
        Resource res = (Resource) rc.iterator().next();
        FileProvider r = (FileProvider) res.as(FileProvider.class);
        if (file == null) {
            if (r != null) {
                file = r.getFile();
            } else {
                singleResource = res;
            }
            rcs.removeElementAt(0);
            return true;
        }
    }
    return false;
}