public void execute() throws BuildException {
    boolean hasJar = jar != null;
    boolean hasResources = hasResources();
    boolean hasSignedJar = signedjar != null;
    boolean hasDestDir = destDir != null;
    boolean hasMapper = mapper != null;

    validateConfiguration(hasJar, hasResources, hasSignedJar,
                          hasDestDir, hasMapper);

    beginExecution();
    try {
        if (hasJar && hasSignedJar) {
            signOneJar(jar, signedjar);
        } else {
            signSources(hasDestDir, hasMapper);
        }
    } finally {
        endExecution();
    }
}

private void validateConfiguration(boolean hasJar, boolean hasResources,
                                   boolean hasSignedJar, boolean hasDestDir,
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

private void signSources(boolean hasDestDir, boolean hasMapper) {
    Path sources = createUnifiedSourcePath();
    FileNameMapper destMapper = getDestinationMapper(hasMapper);
    Iterator iter = sources.iterator();

    while (iter.hasNext()) {
        Resource resource = (Resource) iter.next();
        FileResource source = getFileResource(resource);
        File destination = getDestinationFile(source, destMapper, hasDestDir);
        signOneJar(source.getFile(), destination);
    }
}

private FileNameMapper getDestinationMapper(boolean hasMapper) {
    return hasMapper ? mapper : new IdentityMapper();
}

private FileResource getFileResource(Resource resource) {
    FileProvider provider =
        (FileProvider) resource.as(FileProvider.class);
    return ResourceUtils.asFileResource(provider);
}

private File getDestinationFile(FileResource source,
                                FileNameMapper destMapper,
                                boolean hasDestDir) {
    String[] mappedNames = destMapper.mapFileName(source.getName());

    if (mappedNames == null || mappedNames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + source.getFile());
    }

    File destinationDirectory =
        hasDestDir ? destDir : source.getBaseDir();
    return new File(destinationDirectory, mappedNames[0]);
}