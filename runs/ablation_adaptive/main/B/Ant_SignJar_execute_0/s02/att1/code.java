public void execute() throws BuildException {
    validateInput();

    beginExecution();

    try {
        if (isSingleJarProcessing()) {
            signOneJar(jar, signedjar);
            return;
        }

        FileNameMapper destMapper = getFileNameMapper();

        processPaths(destMapper);
    } finally {
        endExecution();
    }
}

private void validateInput() throws BuildException {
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

private boolean isSingleJarProcessing() {
    return jar != null && signedjar != null;
}

private FileNameMapper getFileNameMapper() {
    return mapper != null ? mapper : new IdentityMapper();
}

private void processPaths(FileNameMapper destMapper) throws BuildException {
    Path sources = createUnifiedSourcePath();
    Iterator iter = sources.iterator();

    while (iter.hasNext()) {
        Resource r = (Resource) iter.next();
        FileResource fr = ResourceUtils.asFileResource((FileProvider) r.as(FileProvider.class));

        File toDir = destDir != null ? destDir : fr.getBaseDir();

        String[] destFilenames = destMapper.mapFileName(fr.getName());
        if (destFilenames == null || destFilenames.length != 1) {
            throw new BuildException(ERROR_BAD_MAP + fr.getFile());
        }

        File destFile = new File(toDir, destFilenames[0]);
        signOneJar(fr.getFile(), destFile);
    }
}