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

        signSources(
            createUnifiedSourcePath(),
            hasDestDir,
            hasMapper ? mapper : new IdentityMapper()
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

private void signSources(
    Path sources,
    boolean hasDestDir,
    FileNameMapper destinationMapper
) throws BuildException {
    Iterator iterator = sources.iterator();

    while (iterator.hasNext()) {
        Resource resource = (Resource) iterator.next();
        FileResource source = toFileResource(resource);
        File destination = resolveDestination(
            source,
            hasDestDir,
            destinationMapper
        );

        signOneJar(source.getFile(), destination);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File resolveDestination(
    FileResource source,
    boolean hasDestDir,
    FileNameMapper destinationMapper
) throws BuildException {
    File destinationDirectory = hasDestDir ? destDir : source.getBaseDir();
    String[] mappedNames = destinationMapper.mapFileName(source.getName());

    if (mappedNames == null || mappedNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    return new File(destinationDirectory, mappedNames[0]);
}