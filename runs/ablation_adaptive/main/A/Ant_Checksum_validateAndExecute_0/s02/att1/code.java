private void validateResources() throws BuildException {
    if (resources == null || resources.size() == 0 || !resources.isFilesystemOnly()) {
        throw new BuildException("Specify at least one file-based resource.");
    }
}

private void validateFile() throws BuildException {
    if (file != null) {
        if (file.exists() && file.isDirectory()) {
            throw new BuildException("Checksum cannot be generated for directories");
        }
        if (totalproperty != null) {
            throw new BuildException("File and Totalproperty cannot co-exist.");
        }
    }
}

private void validateProperty() throws BuildException {
    if (property != null) {
        if (fileext != null || forceOverwrite) {
            throw new BuildException("Property cannot co-exist with FileExt or ForceOverwrite.");
        }
        int ct = (resources != null ? resources.size() : 0) + (file != null ? 1 : 0);
        if (ct > 1) {
            throw new BuildException("Multiple files cannot be used when Property is specified");
        }
    }
}

private void validateVerifyProperty() throws BuildException {
    if (verifyProperty != null) {
        isCondition = true;
        if (forceOverwrite) {
            throw new BuildException("VerifyProperty and ForceOverwrite cannot co-exist.");
        }
    }
}

private void validateForceOverwrite() throws BuildException {
    if (forceOverwrite && isCondition) {
        throw new BuildException("ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void initializeMessageDigest() throws BuildException {
    try {
        messageDigest = provider != null ? MessageDigest.getInstance(algorithm, provider) : MessageDigest.getInstance(algorithm);
    } catch (NoSuchAlgorithmException | NoSuchProviderException ex) {
        throw new BuildException(ex, getLocation());
    }
    if (messageDigest == null) {
        throw new BuildException("Unable to create Message Digest", getLocation());
    }
}

private void validateAndSetFileExt() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
    } else if (fileext.trim().isEmpty()) {
        throw new BuildException("File extension when specified must not be an empty string");
    }
}

private void processResources() {
    if (resources != null) {
        for (Resource r : resources) {
            File src = r.as(FileProvider.class).getFile();
            if (totalproperty != null || todir != null) {
                relativeFilePaths.put(src, r.getName().replace(File.separatorChar, '/'));
            }
            addToIncludeFileMap(src);
        }
    }
}

private void processFile() {
    if (file != null) {
        if (totalproperty != null || todir != null) {
            relativeFilePaths.put(file, file.getName().replace(File.separatorChar, '/'));
        }
        addToIncludeFileMap(file);
    }
}

private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;
    try {
        validateResources();
        validateFile();
        validateProperty();
        validateVerifyProperty();
        validateForceOverwrite();
        initializeMessageDigest();
        validateAndSetFileExt();
        processResources();
        processFile();
        return generateChecksums();
    } finally {
        fileext = savedFileExt;
        includeFileMap.clear();
    }
}