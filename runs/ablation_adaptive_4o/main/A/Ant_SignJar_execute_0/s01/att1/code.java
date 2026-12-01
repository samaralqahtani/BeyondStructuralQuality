public void execute() throws BuildException {
    validateInputs();

    beginExecution();

    try {
        if (isSingleJarSigning()) {
            signOneJar(jar, signedjar);
        } else {
            processMultipleJars();
        }
    } finally {
        endExecution();
    }
}

private void validateInputs() throws BuildException {
    if (jar == null && !hasResources()) {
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
    if (hasResources() && signedjar != null) {
        throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
    }
    if (destDir == null && mapper != null) {
        throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
    }
}

private boolean isSingleJarSigning() {
    return jar != null && signedjar != null;
}

private void processMultipleJars() throws BuildException {
    Path sources = createUnifiedSourcePath();
    FileNameMapper destMapper = (mapper != null) ? mapper : new IdentityMapper();

    for (Resource resource : sources) {
        FileResource fileResource = ResourceUtils.asFileResource((FileProvider) resource.as(FileProvider.class));
        File toDir = (destDir != null) ? destDir : fileResource.getBaseDir();
        File destFile = mapDestinationFile(destMapper, fileResource, toDir);
        signOneJar(fileResource.getFile(), destFile);
    }
}

private File mapDestinationFile(FileNameMapper destMapper, FileResource fileResource, File toDir) throws BuildException {
    String[] destFilenames = destMapper.mapFileName(fileResource.getName());
    if (destFilenames == null || destFilenames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + fileResource.getFile());
    }
    return new File(toDir, destFilenames[0]);
}