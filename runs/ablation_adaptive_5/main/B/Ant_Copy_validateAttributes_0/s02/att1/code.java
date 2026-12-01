protected void validateAttributes() throws BuildException {
    validateSourceSpecified();
    validateDestinationSpecified();
    validateSourceFile();

    if (destFile != null) {
        validateSingleFileDestination();
        destDir = destFile.getParentFile();
    }
}

private void validateSourceSpecified() throws BuildException {
    if (file == null && rcs.size() == 0) {
        throw new BuildException(
            "Specify at least one source--a file or a resource collection.");
    }
}

private void validateDestinationSpecified() throws BuildException {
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

private void validateSingleFileDestination() throws BuildException {
    if (rcs.size() == 0) {
        return;
    }
    if (rcs.size() > 1) {
        throw cannotConcatenate();
    }

    ResourceCollection rc = (ResourceCollection) rcs.elementAt(0);
    validateResourceCollectionType(rc);
    useSingleResource(rc);
}

private void validateResourceCollectionType(ResourceCollection rc)
    throws BuildException {
    if (!rc.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
}

private void useSingleResource(ResourceCollection rc) throws BuildException {
    if (rc.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    }
    if (rc.size() != 1 || file != null) {
        throw cannotConcatenate();
    }

    Resource resource = (Resource) rc.iterator().next();
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);

    if (provider != null) {
        file = provider.getFile();
    } else {
        singleResource = resource;
    }
    rcs.removeElementAt(0);
}

private BuildException cannotConcatenate() {
    return new BuildException(
        "Cannot concatenate multiple files into a single file.");
}