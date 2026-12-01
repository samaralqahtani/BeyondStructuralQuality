public void execute() throws BuildException {
    validateConfiguration();
    beginExecution();

    try {
        if (jar != null && signedjar != null) {
            signOneJar(jar, signedjar);
            return;
        }

        signSources(createUnifiedSourcePath(), getDestinationMapper());
    } finally {
        endExecution();
    }
}

private void validateConfiguration() throws BuildException {
    boolean hasResources = hasResources();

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

private FileNameMapper getDestinationMapper() {
    return mapper != null ? mapper : new IdentityMapper();
}

private void signSources(Path sources, FileNameMapper destinationMapper)
        throws BuildException {
    Iterator iterator = sources.iterator();

    while (iterator.hasNext()) {
        Resource resource = (Resource) iterator.next();
        FileResource source = toFileResource(resource);
        File destination = resolveDestination(source, destinationMapper);

        signOneJar(source.getFile(), destination);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File resolveDestination(
        FileResource source, FileNameMapper destinationMapper) {
    String[] mappedNames = destinationMapper.mapFileName(source.getName());

    if (mappedNames == null || mappedNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    File destinationDirectory =
        destDir != null ? destDir : source.getBaseDir();
    return new File(destinationDirectory, mappedNames[0]);
}