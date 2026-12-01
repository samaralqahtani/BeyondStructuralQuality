public void execute() throws BuildException {
    validateInputs();

    beginExecution();

    try {
        if (isSingleJarSigning()) {
            signOneJar(jar, signedjar);
            return;
        }

        Path sources = createUnifiedSourcePath();
        FileNameMapper destMapper = getFileNameMapper();

        processJars(sources, destMapper);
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
    if (hasDestDir() && hasSignedJar()) {
        throw new BuildException(ERROR_TODIR_AND_SIGNEDJAR);
    }
    if (hasResources() && hasSignedJar()) {
        throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
    }
    if (!hasDestDir() && hasMapper()) {
        throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
    }
}

private boolean isSingleJarSigning() {
    return hasJar() && hasSignedJar();
}

private FileNameMapper getFileNameMapper() {
    return hasMapper() ? mapper : new IdentityMapper();
}

private void processJars(Path sources, FileNameMapper destMapper) throws BuildException {
    Iterator iter = sources.iterator();
    while (iter.hasNext()) {
        Resource r = (Resource) iter.next();
        FileResource fr = ResourceUtils.asFileResource((FileProvider) r.as(FileProvider.class));

        File toDir = getDestinationDirectory(fr);
        String[] destFilenames = destMapper.mapFileName(fr.getName());

        if (destFilenames == null || destFilenames.length != 1) {
            throw new BuildException(ERROR_BAD_MAP + fr.getFile());
        }

        File destFile = new File(toDir, destFilenames[0]);
        signOneJar(fr.getFile(), destFile);
    }
}

private File getDestinationDirectory(FileResource fr) {
    return hasDestDir() ? destDir : fr.getBaseDir();
}

private boolean hasJar() {
    return jar != null;
}

private boolean hasSignedJar() {
    return signedjar != null;
}

private boolean hasDestDir() {
    return destDir != null;
}

private boolean hasMapper() {
    return mapper != null;
}