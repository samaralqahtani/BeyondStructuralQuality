protected void validateAttributes() throws BuildException {
    validateSource();
    validateDestination();
    validateSourceFile();

    if (destFile != null) {
        validateSingleFileDestination();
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

private void validateSingleFileDestination() throws BuildException {
    if (rcs.size() == 0) {
        return;
    }

    if (rcs.size() > 1) {
        throwCannotConcatenate();
    }

    ResourceCollection collection =
        (ResourceCollection) rcs.elementAt(0);

    validateResourceCollectionType(collection);
    validateResourceCollectionSize(collection);
    useSingleResource(collection);
}

private void validateResourceCollectionType(ResourceCollection collection)
        throws BuildException {
    if (!collection.isFilesystemOnly() && !supportsNonFileResources()) {
        throw new BuildException("Only FileSystem resources are supported.");
    }
}

private void validateResourceCollectionSize(ResourceCollection collection)
        throws BuildException {
    if (collection.size() == 0) {
        throw new BuildException(MSG_WHEN_COPYING_EMPTY_RC_TO_FILE);
    }

    if (collection.size() > 1) {
        throwCannotConcatenate();
    }
}

private void useSingleResource(ResourceCollection collection)
        throws BuildException {
    if (file != null) {
        throwCannotConcatenate();
    }

    Resource resource = (Resource) collection.iterator().next();
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);

    if (provider != null) {
        file = provider.getFile();
    } else {
        singleResource = resource;
    }

    rcs.removeElementAt(0);
}

private void throwCannotConcatenate() throws BuildException {
    throw new BuildException(
        "Cannot concatenate multiple files into a single file.");
}