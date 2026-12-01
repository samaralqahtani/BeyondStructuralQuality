public void execute() throws BuildException {
    boolean hasJar = jar != null;
    boolean hasSignedJar = signedjar != null;
    boolean hasDestDir = destDir != null;
    boolean hasResources = hasResources();

    validateConfiguration(hasJar, hasSignedJar, hasDestDir,
                          hasResources, mapper != null);

    beginExecution();
    try {
        if (hasJar && hasSignedJar) {
            signOneJar(jar, signedjar);
        } else {
            signResources(createDestinationMapper(), hasDestDir);
        }
    } finally {
        endExecution();
    }
}

private void validateConfiguration(boolean hasJar,
                                   boolean hasSignedJar,
                                   boolean hasDestDir,
                                   boolean hasResources,
                                   boolean hasMapper) {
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

private FileNameMapper createDestinationMapper() {
    return mapper == null ? new IdentityMapper() : mapper;
}

private void signResources(FileNameMapper destMapper,
                           boolean hasDestDir) {
    Path sources = createUnifiedSourcePath();
    Iterator iterator = sources.iterator();

    while (iterator.hasNext()) {
        Resource resource = (Resource) iterator.next();
        FileResource source = toFileResource(resource);
        File destination = getDestinationFile(source, destMapper,
                                              hasDestDir);
        signOneJar(source.getFile(), destination);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File getDestinationFile(FileResource source,
                                FileNameMapper destMapper,
                                boolean hasDestDir) {
    String[] mappedNames = destMapper.mapFileName(source.getName());
    validateMappedNames(mappedNames, source.getFile());

    File destinationDirectory =
        hasDestDir ? destDir : source.getBaseDir();
    return new File(destinationDirectory, mappedNames[0]);
}

private void validateMappedNames(String[] mappedNames, File source) {
    if (mappedNames == null || mappedNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source);
    }
}