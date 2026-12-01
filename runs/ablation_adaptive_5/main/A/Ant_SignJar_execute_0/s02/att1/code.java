public void execute() throws BuildException {
    final boolean hasJar = jar != null;
    final boolean hasSignedJar = signedjar != null;
    final boolean hasDestDir = destDir != null;
    final boolean hasMapper = mapper != null;
    final boolean hasResourceSources = hasResources();

    validateConfiguration(
        hasJar,
        hasSignedJar,
        hasDestDir,
        hasMapper,
        hasResourceSources
    );

    beginExecution();
    try {
        if (hasJar && hasSignedJar) {
            signOneJar(jar, signedjar);
            return;
        }

        processSources(
            createUnifiedSourcePath(),
            createDestinationMapper(hasMapper),
            hasDestDir
        );
    } finally {
        endExecution();
    }
}

private void validateConfiguration(
    boolean hasJar,
    boolean hasSignedJar,
    boolean hasDestDir,
    boolean hasMapper,
    boolean hasResourceSources
) throws BuildException {
    require(hasJar || hasResourceSources, ERROR_NO_SOURCE);
    require(alias != null, ERROR_NO_ALIAS);
    require(storepass != null, ERROR_NO_STOREPASS);
    require(!(hasDestDir && hasSignedJar), ERROR_TODIR_AND_SIGNEDJAR);
    require(!(hasResourceSources && hasSignedJar), ERROR_SIGNEDJAR_AND_PATHS);
    require(hasDestDir || !hasMapper, ERROR_MAPPER_WITHOUT_DEST);
}

private void require(boolean condition, String errorMessage)
    throws BuildException {
    if (!condition) {
        throw new BuildException(errorMessage);
    }
}

private FileNameMapper createDestinationMapper(boolean hasMapper) {
    return hasMapper ? mapper : new IdentityMapper();
}

private void processSources(
    Path sources,
    FileNameMapper destinationMapper,
    boolean hasDestDir
) throws BuildException {
    Iterator iterator = sources.iterator();

    while (iterator.hasNext()) {
        FileResource source = toFileResource((Resource) iterator.next());
        File destination = createDestinationFile(
            source,
            destinationMapper,
            hasDestDir
        );

        signOneJar(source.getFile(), destination);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File createDestinationFile(
    FileResource source,
    FileNameMapper destinationMapper,
    boolean hasDestDir
) throws BuildException {
    String destinationName = mapDestinationName(source, destinationMapper);
    File destinationDirectory = hasDestDir ? destDir : source.getBaseDir();

    return new File(destinationDirectory, destinationName);
}

private String mapDestinationName(
    FileResource source,
    FileNameMapper destinationMapper
) throws BuildException {
    String[] destinationNames =
        destinationMapper.mapFileName(source.getName());

    if (destinationNames == null || destinationNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    return destinationNames[0];
}