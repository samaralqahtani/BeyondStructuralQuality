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

        if (!hasJar && !hasResources()) {
            throw new BuildException(ERROR_NO_SOURCE);
        }
        if (null == alias) {
            throw new BuildException(ERROR_NO_ALIAS);
        }
        if (null == storepass) {
            throw new BuildException(ERROR_NO_STOREPASS);
        }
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
        FileNameMapper destMapper = mapper != null ? mapper : new IdentityMapper();

        Iterator iter = sources.iterator();
        while (iter.hasNext()) {
            Resource r = (Resource) iter.next();
            FileResource fr = ResourceUtils
                .asFileResource((FileProvider) r.as(FileProvider.class));

            File toDir = destDir != null ? destDir : fr.getBaseDir();
            String[] destFilenames = destMapper.mapFileName(fr.getName());
            
            if (destFilenames == null || destFilenames.length != 1) {
                throw new BuildException(ERROR_BAD_MAP + fr.getFile());
            }
            
            File destFile = new File(toDir, destFilenames[0]);
            signOneJar(fr.getFile(), destFile);
        }
    }