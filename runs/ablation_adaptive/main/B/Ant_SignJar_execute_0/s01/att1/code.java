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

private boolean hasJar() {
    return jar != null;
}

private boolean isSingleJarProcessing() {
    return hasJar() && signedjar != null;
}

private void processMultipleJars() throws BuildException {
    Path sources = createUnifiedSourcePath();
    FileNameMapper destMapper = getDestMapper();

    Iterator iter = sources.iterator();
    while (iter.hasNext()) {
        Resource r = (Resource) iter.next();
        FileResource fr = ResourceUtils.asFileResource((FileProvider) r.as(FileProvider.class));

        File toDir = getToDir(fr);
        String[] destFilenames = destMapper.mapFileName(fr.getName());

        if (destFilenames == null || destFilenames.length != 1) {
            throw new BuildException(ERROR_BAD_MAP + fr.getFile());
        }

        File destFile = new File(toDir, destFilenames[0]);
        signOneJar(fr.getFile(), destFile);
    }
}

private FileNameMapper getDestMapper() {
    return mapper != null ? mapper : new IdentityMapper();
}

private File getToDir(FileResource fr) {
    return destDir != null ? destDir : fr.getBaseDir();
}