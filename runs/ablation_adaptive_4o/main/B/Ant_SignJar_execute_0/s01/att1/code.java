public void execute() throws BuildException {
    validateInputs();

    beginExecution();

    try {
        if (isSingleJarSigning()) {
            signOneJar(jar, signedjar);
            return;
        }

        processMultipleJars();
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

    for (Iterator iter = sources.iterator(); iter.hasNext(); ) {
        Resource resource = (Resource) iter.next();
        FileResource fileResource = ResourceUtils.asFileResource((FileProvider) resource.as(FileProvider.class));

        File toDir = (destDir != null) ? destDir : fileResource.getBaseDir();
        String[] destFilenames = destMapper.mapFileName(fileResource.getName());

        validateDestinationFilenames(destFilenames, fileResource);

        File destFile = new File(toDir, destFilenames[0]);
        signOneJar(fileResource.getFile(), destFile);
    }
}

private void validateDestinationFilenames(String[] destFilenames, FileResource fileResource) throws BuildException {
    if (destFilenames == null || destFilenames.length != 1) {
        throw new BuildException(ERROR_BAD_MAP + fileResource.getFile());
    }
}