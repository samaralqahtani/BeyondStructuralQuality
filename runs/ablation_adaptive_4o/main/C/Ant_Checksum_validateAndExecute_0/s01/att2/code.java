private boolean validateAndExecute() throws BuildException {
    validateInputs();
    initializeMessageDigest();
    setFileExtension();

    try {
        processResourcesAndFile();
        return generateChecksums();
    } finally {
        cleanup();
    }
}

private void validateInputs() throws BuildException {
    if (file == null && (resources == null || resources.size() == 0)) {
        throw new BuildException("Specify at least one source - a file or a resource collection.");
    }
    if (resources != null && !resources.isFilesystemOnly()) {
        throw new BuildException("Can only calculate checksums for file-based resources.");
    }
    if (file != null && file.exists() && file.isDirectory()) {
        throw new BuildException("Checksum cannot be generated for directories");
    }
    if (file != null && totalproperty != null) {
        throw new BuildException("File and Totalproperty cannot co-exist.");
    }
    if (property != null && fileext != null) {
        throw new BuildException("Property and FileExt cannot co-exist.");
    }
    validatePropertyUsage();
    validateForceOverwrite();
}

private void validatePropertyUsage() throws BuildException {
    if (property != null) {
        if (forceOverwrite) {
            throw new BuildException("ForceOverwrite cannot be used when Property is specified");
        }
        int sourceCount = (resources != null ? resources.size() : 0) + (file != null ? 1 : 0);
        if (sourceCount > 1) {
            throw new BuildException("Multiple files cannot be used when Property is specified");
        }
    }
}

private void validateForceOverwrite() throws BuildException {
    if (verifyProperty != null) {
        isCondition = true;
    }
    if (verifyProperty != null && forceOverwrite) {
        throw new BuildException("VerifyProperty and ForceOverwrite cannot co-exist.");
    }
    if (isCondition && forceOverwrite) {
        throw new BuildException("ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void initializeMessageDigest() throws BuildException {
    try {
        if (provider != null) {
            messageDigest = MessageDigest.getInstance(algorithm, provider);
        } else {
            messageDigest = MessageDigest.getInstance(algorithm);
        }
    } catch (NoSuchAlgorithmException e) {
        throw new BuildException(e, getLocation());
    } catch (NoSuchProviderException e) {
        throw new BuildException(e, getLocation());
    }

    if (messageDigest == null) {
        throw new BuildException("Unable to create Message Digest", getLocation());
    }
}

private void setFileExtension() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
    } else if (fileext.trim().length() == 0) {
        throw new BuildException("File extension when specified must not be an empty string");
    }
}

private void processResourcesAndFile() throws BuildException {
    if (resources != null) {
        processResources();
    }
    if (file != null) {
        processFile();
    }
}

private void processResources() throws BuildException {
    for (Iterator i = resources.iterator(); i.hasNext();) {
        Resource resource = (Resource) i.next();
        File src = ((FileProvider) resource.as(FileProvider.class)).getFile();
        if (totalproperty != null || todir != null) {
            relativeFilePaths.put(src, resource.getName().replace(File.separatorChar, '/'));
        }
        addToIncludeFileMap(src);
    }
}

private void processFile() throws BuildException {
    if (totalproperty != null || todir != null) {
        relativeFilePaths.put(file, file.getName().replace(File.separatorChar, '/'));
    }
    addToIncludeFileMap(file);
}

private void cleanup() {
    fileext = null;
    includeFileMap.clear();
}