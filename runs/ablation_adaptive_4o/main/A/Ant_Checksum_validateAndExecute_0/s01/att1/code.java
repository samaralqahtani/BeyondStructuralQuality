private boolean validateAndExecute() throws BuildException {
    validateInput();
    initializeMessageDigest();
    setFileExtension();

    try {
        processResources();
        processFile();
        return generateChecksums();
    } finally {
        cleanup();
    }
}

private void validateInput() throws BuildException {
    if (file == null && (resources == null || resources.size() == 0)) {
        throw new BuildException("Specify at least one source - a file or a resource collection.");
    }
    if (resources != null && !resources.isFilesystemOnly()) {
        throw new BuildException("Can only calculate checksums for file-based resources.");
    }
    if (file != null) {
        if (file.exists() && file.isDirectory()) {
            throw new BuildException("Checksum cannot be generated for directories");
        }
        if (totalproperty != null) {
            throw new BuildException("File and Totalproperty cannot co-exist.");
        }
    }
    if (property != null) {
        validatePropertyConstraints();
    }
    if (verifyProperty != null) {
        validateVerifyPropertyConstraints();
    }
}

private void validatePropertyConstraints() throws BuildException {
    if (forceOverwrite) {
        throw new BuildException("ForceOverwrite cannot be used when Property is specified");
    }
    int sourceCount = (resources != null ? resources.size() : 0) + (file != null ? 1 : 0);
    if (sourceCount > 1) {
        throw new BuildException("Multiple files cannot be used when Property is specified");
    }
    if (fileext != null) {
        throw new BuildException("Property and FileExt cannot co-exist.");
    }
}

private void validateVerifyPropertyConstraints() throws BuildException {
    isCondition = true;
    if (forceOverwrite) {
        throw new BuildException("VerifyProperty and ForceOverwrite cannot co-exist.");
    }
    if (isCondition && forceOverwrite) {
        throw new BuildException("ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void initializeMessageDigest() throws BuildException {
    try {
        messageDigest = (provider != null) 
            ? MessageDigest.getInstance(algorithm, provider) 
            : MessageDigest.getInstance(algorithm);
    } catch (NoSuchAlgorithmException | NoSuchProviderException e) {
        throw new BuildException(e, getLocation());
    }
    if (messageDigest == null) {
        throw new BuildException("Unable to create Message Digest", getLocation());
    }
}

private void setFileExtension() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
    } else if (fileext.trim().isEmpty()) {
        throw new BuildException("File extension when specified must not be an empty string");
    }
}

private void processResources() throws BuildException {
    if (resources != null) {
        for (Iterator i = resources.iterator(); i.hasNext();) {
            Resource resource = (Resource) i.next();
            File src = ((FileProvider) resource.as(FileProvider.class)).getFile();
            if (totalproperty != null || todir != null) {
                relativeFilePaths.put(src, resource.getName().replace(File.separatorChar, '/'));
            }
            addToIncludeFileMap(src);
        }
    }
}

private void processFile() throws BuildException {
    if (file != null) {
        if (totalproperty != null || todir != null) {
            relativeFilePaths.put(file, file.getName().replace(File.separatorChar, '/'));
        }
        addToIncludeFileMap(file);
    }
}

private void cleanup() {
    fileext = null;
    includeFileMap.clear();
}