private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;

    validateSources();
    validatePropertyConfiguration();
    validateExecutionMode();
    initializeMessageDigest();
    initializeFileExtension();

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

private void validatePropertyConfiguration() throws BuildException {
    if (property != null && fileext != null) {
        throw new BuildException(
            "Property and FileExt cannot co-exist.");
    }

    if (property == null) {
        return;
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
    int count = file == null ? 0 : 1;
    if (resources != null) {
        count += resources.size();
    }
    return count;
}

private void validateExecutionMode() throws BuildException {
    if (verifyProperty != null) {
        isCondition = true;
        if (forceOverwrite) {
            throw new BuildException(
                "VerifyProperty and ForceOverwrite cannot co-exist.");
        }
    }

    if (isCondition && forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void initializeMessageDigest() throws BuildException {
    messageDigest = null;

    try {
        if (provider == null) {
            messageDigest = MessageDigest.getInstance(algorithm);
        } else {
            messageDigest = MessageDigest.getInstance(algorithm, provider);
        }
    } catch (NoSuchAlgorithmException ex) {
        throw new BuildException(ex, getLocation());
    } catch (NoSuchProviderException ex) {
        throw new BuildException(ex, getLocation());
    }

    if (messageDigest == null) {
        throw new BuildException(
            "Unable to create Message Digest", getLocation());
    }
}

private void initializeFileExtension() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
        return;
    }

    if (fileext.trim().length() == 0) {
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

        addSource(
            source,
            resource.getName().replace(File.separatorChar, '/'));
    }
}

private void addFileToIncludeFileMap() throws BuildException {
    if (file != null) {
        addSource(
            file,
            file.getName().replace(File.separatorChar, '/'));
    }
}

private void addSource(File source, String relativePath)
    throws BuildException {

    if (totalproperty != null || todir != null) {
        relativeFilePaths.put(source, relativePath);
    }
    addToIncludeFileMap(source);
}