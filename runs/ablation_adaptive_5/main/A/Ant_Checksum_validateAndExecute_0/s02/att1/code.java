private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;

    validateConfiguration();
    messageDigest = createMessageDigest();
    configureFileExtension();

    try {
        collectResources();
        collectFile();
        return generateChecksums();
    } finally {
        fileext = savedFileExt;
        includeFileMap.clear();
    }
}

private void validateConfiguration() throws BuildException {
    validateSources();
    validateResourceTypes();
    validateFile();
    validatePropertyOptions();

    if (verifyProperty != null) {
        isCondition = true;
    }

    validateExecutionOptions();
}

private void validateSources() throws BuildException {
    if (file == null && (resources == null || resources.size() == 0)) {
        throw new BuildException(
            "Specify at least one source - a file or a resource collection.");
    }
}

private void validateResourceTypes() throws BuildException {
    if (resources != null && !resources.isFilesystemOnly()) {
        throw new BuildException(
            "Can only calculate checksums for file-based resources.");
    }
}

private void validateFile() throws BuildException {
    if (file != null && file.exists() && file.isDirectory()) {
        throw new BuildException(
            "Checksum cannot be generated for directories");
    }

    if (file != null && totalproperty != null) {
        throw new BuildException(
            "File and Totalproperty cannot co-exist.");
    }
}

private void validatePropertyOptions() throws BuildException {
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

private void validateExecutionOptions() throws BuildException {
    if (verifyProperty != null && forceOverwrite) {
        throw new BuildException(
            "VerifyProperty and ForceOverwrite cannot co-exist.");
    }

    if (isCondition && forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when conditions are being used.");
    }
}

private MessageDigest createMessageDigest() throws BuildException {
    try {
        MessageDigest digest = provider == null
            ? MessageDigest.getInstance(algorithm)
            : MessageDigest.getInstance(algorithm, provider);

        if (digest == null) {
            throw new BuildException(
                "Unable to create Message Digest", getLocation());
        }
        return digest;
    } catch (NoSuchAlgorithmException e) {
        throw new BuildException(e, getLocation());
    } catch (NoSuchProviderException e) {
        throw new BuildException(e, getLocation());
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

private void collectResources() throws BuildException {
    if (resources == null) {
        return;
    }

    for (Iterator i = resources.iterator(); i.hasNext();) {
        Resource resource = (Resource) i.next();
        FileProvider provider =
            (FileProvider) resource.as(FileProvider.class);
        addSource(provider.getFile(), resource.getName());
    }
}

private void collectFile() throws BuildException {
    if (file != null) {
        addSource(file, file.getName());
    }
}

private void addSource(File source, String sourceName)
        throws BuildException {
    if (totalproperty != null || todir != null) {
        relativeFilePaths.put(
            source, sourceName.replace(File.separatorChar, '/'));
    }
    addToIncludeFileMap(source);
}