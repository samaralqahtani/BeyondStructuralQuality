public void execute() throws BuildException {
    boolean hasJar = jar != null;
    boolean hasSignedJar = signedjar != null;
    boolean hasDestDir = destDir != null;
    boolean hasMapper = mapper != null;
    boolean hasResources = hasResources();

    validateConfiguration(hasJar, hasSignedJar, hasDestDir,
                          hasMapper, hasResources);

    beginExecution();
    try {
        if (hasJar && hasSignedJar) {
            signOneJar(jar, signedjar);
        } else {
            signSources(hasDestDir, getDestinationMapper());
        }
    } finally {
        endExecution();
    }
}

private void validateConfiguration(boolean hasJar,
                                   boolean hasSignedJar,
                                   boolean hasDestDir,
                                   boolean hasMapper,
                                   boolean hasResources)
    throws BuildException {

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

private FileNameMapper getDestinationMapper() {
    return mapper == null ? new IdentityMapper() : mapper;
}

private void signSources(boolean hasDestDir, FileNameMapper destMapper)
    throws BuildException {

    Path sources = createUnifiedSourcePath();
    Iterator iter = sources.iterator();

    while (iter.hasNext()) {
        Resource resource = (Resource) iter.next();
        FileResource source = toFileResource(resource);
        File destination = getDestinationFile(source, hasDestDir, destMapper);
        signOneJar(source.getFile(), destination);
    }
}

private FileResource toFileResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File getDestinationFile(FileResource source,
                                boolean hasDestDir,
                                FileNameMapper destMapper)
    throws BuildException {

    String[] mappedNames = destMapper.mapFileName(source.getName());
    validateMappedNames(source, mappedNames);

    File destinationDirectory =
        hasDestDir ? destDir : source.getBaseDir();
    return new File(destinationDirectory, mappedNames[0]);
}

private void validateMappedNames(FileResource source, String[] mappedNames)
    throws BuildException {

    if (mappedNames == null || mappedNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }
}