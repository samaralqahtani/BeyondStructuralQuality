public void execute() throws BuildException {
    final boolean hasJar = jar != null;
    final boolean hasSignedJar = signedjar != null;
    final boolean hasDestDir = destDir != null;
    final boolean hasMapper = mapper != null;
    final boolean hasResources = hasResources();

    validateConfiguration(
        hasJar,
        hasSignedJar,
        hasDestDir,
        hasMapper,
        hasResources
    );

    beginExecution();
    try {
        if (hasJar && hasSignedJar) {
            signOneJar(jar, signedjar);
        } else {
            signSources(hasDestDir, createDestinationMapper(hasMapper));
        }
    } finally {
        endExecution();
    }
}

private void validateConfiguration(
    boolean hasJar,
    boolean hasSignedJar,
    boolean hasDestDir,
    boolean hasMapper,
    boolean hasResources
) throws BuildException {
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

private FileNameMapper createDestinationMapper(boolean hasMapper) {
    return hasMapper ? mapper : new IdentityMapper();
}

private void signSources(
    boolean hasDestDir,
    FileNameMapper destinationMapper
) throws BuildException {
    Path sources = createUnifiedSourcePath();
    Iterator iterator = sources.iterator();

    while (iterator.hasNext()) {
        Resource resource = (Resource) iterator.next();
        signResource(resource, hasDestDir, destinationMapper);
    }
}

private void signResource(
    Resource resource,
    boolean hasDestDir,
    FileNameMapper destinationMapper
) throws BuildException {
    FileResource fileResource = ResourceUtils.asFileResource(
        (FileProvider) resource.as(FileProvider.class)
    );

    File destinationDirectory = hasDestDir
        ? destDir
        : fileResource.getBaseDir();

    String destinationName = mapDestinationName(
        fileResource,
        destinationMapper
    );

    signOneJar(
        fileResource.getFile(),
        new File(destinationDirectory, destinationName)
    );
}

private String mapDestinationName(
    FileResource fileResource,
    FileNameMapper destinationMapper
) throws BuildException {
    String[] destinationNames =
        destinationMapper.mapFileName(fileResource.getName());

    if (destinationNames == null || destinationNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + fileResource.getFile());
    }

    return destinationNames[0];
}