private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;

    validateSources();
    validateOptions();

    messageDigest = createMessageDigest();
    configureFileExtension();

    try {
        addResourcesToIncludeFileMap();
        addFileToIncludeFileMap();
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

private void validateOptions() throws BuildException {
    if (property != null && fileext != null) {
        throw new BuildException(
            "Property and FileExt cannot co-exist.");
    }

    if (property != null) {
        validatePropertyOptions();
    }

    if (verifyProperty != null) {
        isCondition = true;
    }

    if (verifyProperty != null && forceOverwrite) {
        throw new BuildException(
            "VerifyProperty and ForceOverwrite cannot co-exist.");
    }

    if (isCondition && forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void validatePropertyOptions() throws BuildException {
    if (forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when Property is specified");
    }

    int sourceCount = file == null ? 0 : 1;
    if (resources != null) {
        sourceCount += resources.size();
    }

    if (sourceCount > 1) {
        throw new BuildException(
            "Multiple files cannot be used when Property is specified");
    }
}

private MessageDigest createMessageDigest() throws BuildException {
    MessageDigest digest;

    try {
        if (provider == null) {
            digest = MessageDigest.getInstance(algorithm);
        } else {
            digest = MessageDigest.getInstance(algorithm, provider);
        }
    } catch (NoSuchAlgorithmException e) {
        throw new BuildException(e, getLocation());
    } catch (NoSuchProviderException e) {
        throw new BuildException(e, getLocation());
    }

    if (digest == null) {
        throw new BuildException(
            "Unable to create Message Digest", getLocation());
    }

    return digest;
}

private void configureFileExtension() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
    } else if (fileext.trim().length() == 0) {
        throw new BuildException(
            "File extension when specified must not be an empty string");
    }
}

private void addResourcesToIncludeFileMap() throws BuildException {
    if (resources == null) {
        return;
    }

    for (Iterator iterator = resources.iterator(); iterator.hasNext();) {
        Resource resource = (Resource) iterator.next();
        FileProvider provider =
            (FileProvider) resource.as(FileProvider.class);
        File source = provider.getFile();

        if (requiresRelativeFilePath()) {
            storeRelativeFilePath(source, resource.getName());
        }

        addToIncludeFileMap(source);
    }
}

private void addFileToIncludeFileMap() throws BuildException {
    if (file == null) {
        return;
    }

    if (requiresRelativeFilePath()) {
        storeRelativeFilePath(file, file.getName());
    }

    addToIncludeFileMap(file);
}

private boolean requiresRelativeFilePath() {
    return totalproperty != null || todir != null;
}

private void storeRelativeFilePath(File source, String path) {
    relativeFilePaths.put(
        source, path.replace(File.separatorChar, '/'));
}