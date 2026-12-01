private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;

    validateSources();
    validatePropertyConfiguration();
    configureCondition();
    validateOverwriteConfiguration();
    initializeMessageDigest();
    configureFileExtension();

    try {
        collectFiles();
        return generateChecksums();
    } finally {
        fileext = savedFileExt;
        includeFileMap.clear();
    }
}

private void validateSources() throws BuildException {
    if (file == null && (resources == null || resources.size() == 0)) {
        throw new BuildException(
            "Specify at least one source - a file or a resource collection.");
    }

    if (resources != null && !resources.isFilesystemOnly()) {
        throw new BuildException(
            "Can only calculate checksums for file-based resources.");
    }

    if (file != null && file.exists() && file.isDirectory()) {
        throw new BuildException(
            "Checksum cannot be generated for directories");
    }

    if (file != null && totalproperty != null) {
        throw new BuildException(
            "File and Totalproperty cannot co-exist.");
    }
}

private void validatePropertyConfiguration() throws BuildException {
    if (property == null) {
        return;
    }

    if (fileext != null) {
        throw new BuildException(
            "Property and FileExt cannot co-exist.");
    }

    if (forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when Property is specified");
    }

    if (getSourceCount() > 1) {
        throw new BuildException(
            "Multiple files cannot be used when Property is specified");
    }
}

private int getSourceCount() {
    int count = resources == null ? 0 : resources.size();
    return file == null ? count : count + 1;
}

private void configureCondition() {
    if (verifyProperty != null) {
        isCondition = true;
    }
}

private void validateOverwriteConfiguration() throws BuildException {
    if (verifyProperty != null && forceOverwrite) {
        throw new BuildException(
            "VerifyProperty and ForceOverwrite cannot co-exist.");
    }

    if (isCondition && forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void initializeMessageDigest() throws BuildException {
    messageDigest = null;

    try {
        messageDigest = provider == null
            ? MessageDigest.getInstance(algorithm)
            : MessageDigest.getInstance(algorithm, provider);
    } catch (NoSuchAlgorithmException e) {
        throw new BuildException(e, getLocation());
    } catch (NoSuchProviderException e) {
        throw new BuildException(e, getLocation());
    }

    if (messageDigest == null) {
        throw new BuildException(
            "Unable to create Message Digest", getLocation());
    }
}

private void configureFileExtension() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
        return;
    }

    if (fileext.trim().length() == 0) {
        throw new BuildException(
            "File extension when specified must not be an empty string");
    }
}

private void collectFiles() throws BuildException {
    if (resources != null) {
        for (Iterator i = resources.iterator(); i.hasNext();) {
            Resource resource = (Resource) i.next();
            FileProvider provider =
                (FileProvider) resource.as(FileProvider.class);
            addFile(provider.getFile(), resource.getName());
        }
    }

    if (file != null) {
        addFile(file, file.getName());
    }
}

private void addFile(File source, String relativePath)
        throws BuildException {
    if (totalproperty != null || todir != null) {
        relativeFilePaths.put(
            source,
            relativePath.replace(File.separatorChar, '/'));
    }

    addToIncludeFileMap(source);
}