public void execute() throws BuildException {
    validateInputs();
    beginExecution();

    try {
        if (isSingleJarProcessing()) {
            signOneJar(jar, signedjar);
            return;
        }

        processMultipleJars();
    } finally {
        endExecution();
    }
}

private void validateInputs() throws BuildException {
    if (!hasJar() && !hasResources()) {
        throw new BuildException(ERROR_NO_SOURCE);
    }
    if (alias == null) {
        throw new BuildException(ERROR_NO_ALIAS);
    }
    if (storepass == null) {
        throw new BuildException(ERROR_NO_STOREPASS);
    }
    if (isDestDirAndSignedJar()) {
        throw new BuildException(ERROR_TODIR_AND_SIGNEDJAR);
    }
    if (isResourcesAndSignedJar()) {
        throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
    }
    if (!hasDestDir() && hasMapper()) {
        throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
    }
}

private boolean hasJar() {
    return jar != null;
}

private boolean hasDestDir() {
    return destDir != null;
}

private boolean isDestDirAndSignedJar() {
    return hasDestDir() && signedjar != null;
}

private boolean isResourcesAndSignedJar() {
    return hasResources() && signedjar != null;
}

private boolean isSingleJarProcessing() {
    return hasJar() && signedjar != null;
}

private void processMultipleJars() throws BuildException {
    Path sources = createUnifiedSourcePath();
    FileNameMapper destMapper = getDestMapper();

    Iterator iter = sources.iterator();
    while (iter.hasNext()) {
        processSingleResource((Resource) iter.next(), destMapper);
    }
}

private FileNameMapper getDestMapper() {
    return hasMapper() ? mapper : new IdentityMapper();
}

private void processSingleResource(Resource r, FileNameMapper destMapper) throws BuildException {
    FileResource fr = ResourceUtils.asFileResource((FileProvider) r.as(FileProvider.class));
    File toDir = getToDir(fr);
    String[] destFilenames = destMapper.mapFileName(fr.getName());

    if (destFilenames == null || destFilenames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + fr.getFile());
    }

    File destFile = new File(toDir, destFilenames[0]);
    signOneJar(fr.getFile(), destFile);
}

private File getToDir(FileResource fr) {
    return hasDestDir() ? destDir : fr.getBaseDir();
}

private boolean hasMapper() {
    return mapper != null;
}