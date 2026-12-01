public void execute() throws BuildException {
    final boolean hasJar = jar != null;
    final boolean hasSignedJar = signedjar != null;
    final boolean hasDestDir = destDir != null;
    final boolean hasMapper = mapper != null;
    final boolean hasResources = hasResources();

    validateConfiguration(
        hasJar, hasSignedJar, hasDestDir, hasMapper, hasResources);

    beginExecution();
    try {
        if (hasJar && hasSignedJar) {
            signOneJar(jar, signedjar);
            return;
        }

        signSources(
            createUnifiedSourcePath(),
            hasMapper ? mapper : new IdentityMapper(),
            hasDestDir);
    } finally {
        endExecution();
    }
}

private void validateConfiguration(
        boolean hasJar,
        boolean hasSignedJar,
        boolean hasDestDir,
        boolean hasMapper,
        boolean hasResources) throws BuildException {

    if (!hasJar && !hasResources) {
        throw new BuildException(ERROR_NO_SOURCE);
    }
    if (alias == null) {
        throw new BuildException(ERROR_NO_ALIAS);
    }
    if (storepass == null) {
        throw new BuildException(ERROR_NO_STOREPASS);
    }
    if (hasDestDir && hasSignedJar) {
        throw new BuildException(ERROR_TODIR_AND_SIGNEDJAR);
    }
    if (hasResources && hasSignedJar) {
        throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
    }
    if (!hasDestDir && hasMapper) {
        throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
    }
}

private void signSources(
        Path sources,
        FileNameMapper destinationMapper,
        boolean hasDestDir) throws BuildException {

    for (Object source : sources) {
        Resource resource = (Resource) source;
        FileResource fileResource = toFileResource(resource);
        File destinationDirectory =
            hasDestDir ? destDir : fileResource.getBaseDir();
        File destinationFile =
            mapDestination(fileResource, destinationDirectory, destinationMapper);

        signOneJar(fileResource.getFile(), destinationFile);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider fileProvider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(fileProvider);
}

private File mapDestination(
        FileResource source,
        File destinationDirectory,
        FileNameMapper destinationMapper) throws BuildException {

    String[] destinationNames = destinationMapper.mapFileName(source.getName());
    if (destinationNames == null || destinationNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    return new File(destinationDirectory, destinationNames[0]);
}