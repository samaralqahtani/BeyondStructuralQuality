    public void execute() throws BuildException {
        validateConfiguration();
        beginExecution();

        try {
            if (shouldProcessSingleJar()) {
                signOneJar(jar, signedjar);
                return;
            }

            processMultipleJars();
        } finally {
            endExecution();
        }
    }

    private void validateConfiguration() throws BuildException {
        boolean hasJar = jar != null;
        boolean hasSignedJar = signedjar != null;
        boolean hasDestDir = destDir != null;
        boolean hasMapper = mapper != null;

        validateRequiredAttributes();
        validateMutualExclusions(hasJar, hasSignedJar, hasDestDir, hasMapper);
    }

    private void validateRequiredAttributes() throws BuildException {
        if (!hasJar() && !hasResources()) {
            throw new BuildException(ERROR_NO_SOURCE);
        }
        if (alias == null) {
            throw new BuildException(ERROR_NO_ALIAS);
        }
        if (storepass == null) {
            throw new BuildException(ERROR_NO_STOREPASS);
        }
    }

    private void validateMutualExclusions(boolean hasJar, boolean hasSignedJar, 
                                         boolean hasDestDir, boolean hasMapper) throws BuildException {
        if (hasDestDir && hasSignedJar) {
            throw new BuildException(ERROR_TODIR_AND_SIGNEDJAR);
        }
        if (hasResources() && hasSignedJar) {
            throw new BuildException(ERROR_SIGNEDJAR_AND_PATHS);
        }
        if (!hasDestDir && hasMapper) {
            throw new BuildException(ERROR_MAPPER_WITHOUT_DEST);
        }
    }

    private boolean shouldProcessSingleJar() {
        return jar != null && signedjar != null;
    }

    private void processMultipleJars() throws BuildException {
        Path sources = createUnifiedSourcePath();
        FileNameMapper destMapper = getDestinationMapper();

        Iterator<Resource> iter = sources.iterator();
        while (iter.hasNext()) {
            Resource r = iter.next();
            FileResource fr = ResourceUtils.asFileResource((FileProvider) r.as(FileProvider.class));
            
            File toDir = determineDestinationDirectory(fr);
            File destFile = mapDestinationFile(destMapper, fr, toDir);
            signOneJar(fr.getFile(), destFile);
        }
    }

    private FileNameMapper getDestinationMapper() {
        return mapper != null ? mapper : new IdentityMapper();
    }

    private File determineDestinationDirectory(FileResource fr) {
        return destDir != null ? destDir : fr.getBaseDir();
    }

    private File mapDestinationFile(FileNameMapper destMapper, FileResource fr, File toDir) 
            throws BuildException {
        String[] destFilenames = destMapper.mapFileName(fr.getName());
        if (destFilenames == null || destFilenames.length != 1) {
            throw new BuildException(ERROR_BAD_MAP + fr.getFile());
        }
        return new File(toDir, destFilenames[0]);
    }

    private boolean hasJar() {
        return jar != null;
    }

    private boolean hasResources() {
        // Implementation would depend on original hasResources() method
        return false; // Placeholder - replace with actual implementation
    }