public void execute() throws BuildException {
    final boolean hasResources = hasResources();
    validateConfiguration(hasResources);

    beginExecution();
    try {
        signConfiguredJars();
    } finally {
        endExecution();
    }
}

private void validateConfiguration(boolean hasResources)
        throws BuildException {
    if (jar == null && !hasResources) {
        throw new BuildException(ERROR_NO_SOURCE);
    }
    if (alias == null) {
        throw new BuildException(ERROR_NO_ALIAS);
    }
    if (storepass == null) {
        throw new BuildException(ERROR_NO_STOREPASS);
    }
    if (destDir != null && signedjar != null) {
        throw new BuildException(ERROR_TODIR_AND_SIGNEDJAR);
    }
    if (hasResources && signedjar != null) {
        throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
    }
    if (destDir == null && mapper != null) {
        throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
    }
}

private void signConfiguredJars() throws BuildException {
    if (jar != null && signedjar != null) {
        signOneJar(jar, signedjar);
        return;
    }

    FileNameMapper destinationMapper = getDestinationMapper();
    Iterator resources = createUnifiedSourcePath().iterator();

    while (resources.hasNext()) {
        signResource((Resource) resources.next(), destinationMapper);
    }
}

private FileNameMapper getDestinationMapper() {
    return mapper == null ? new IdentityMapper() : mapper;
}

private void signResource(Resource resource,
                          FileNameMapper destinationMapper)
        throws BuildException {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    FileResource source = ResourceUtils.asFileResource(provider);
    File destination = getDestinationFile(source, destinationMapper);

    signOneJar(source.getFile(), destination);
}

private File getDestinationFile(FileResource source,
                                FileNameMapper destinationMapper)
        throws BuildException {
    String[] destinationNames =
        destinationMapper.mapFileName(source.getName());

    if (destinationNames == null || destinationNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    File destinationDirectory =
        destDir == null ? source.getBaseDir() : destDir;
    return new File(destinationDirectory, destinationNames[0]);
}