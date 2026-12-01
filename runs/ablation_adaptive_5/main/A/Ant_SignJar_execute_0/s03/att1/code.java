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
        } else {
            signSources(createUnifiedSourcePath(), createDestinationMapper(), hasDestDir);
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
    boolean hasResourceSources
) throws BuildException {
    if (!hasJar && !hasResourceSources) {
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
    if (hasResourceSources && hasSignedJar) {
        throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
    }
    if (!hasDestDir && hasMapper) {
        throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
    }
}

private FileNameMapper createDestinationMapper() {
    return mapper != null ? mapper : new IdentityMapper();
}

private void signSources(
    Path sources,
    FileNameMapper destinationMapper,
    boolean hasDestDir
) throws BuildException {
    Iterator<?> resources = sources.iterator();

    while (resources.hasNext()) {
        Resource resource = (Resource) resources.next();
        FileResource source = toFileResource(resource);
        File destinationDirectory = hasDestDir ? destDir : source.getBaseDir();
        File destination = mapDestination(source, destinationDirectory, destinationMapper);

        signOneJar(source.getFile(), destination);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider provider = (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File mapDestination(
    FileResource source,
    File destinationDirectory,
    FileNameMapper destinationMapper
) throws BuildException {
    String[] mappedNames = destinationMapper.mapFileName(source.getName());

    if (mappedNames == null || mappedNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    return new File(destinationDirectory, mappedNames[0]);
}