/**
private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;

    validateAttributes();

    try {
        messageDigest = createMessageDigest();

        if (messageDigest == null) {
            throw new BuildException("Unable to create Message Digest", getLocation());
        }

        if (fileext == null) {
            fileext = "." + algorithm;
        } else if (fileext.trim().length() == 0) {
            throw new BuildException("File extension when specified must not be an empty string");
        }

        processResources();

        return generateChecksums();
    } finally {
        fileext = savedFileExt;
        includeFileMap.clear();
    }
}

private void validateAttributes() throws BuildException {
    if (file == null && (resources == null || resources.size() == 0)) {
        throw new BuildException("Specify at least one source - a file or a resource collection.");
    }
    if (!(resources == null || resources.isFilesystemOnly())) {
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
    if (property != null && isMultipleResources()) {
        throw new BuildException("Multiple files cannot be used when Property is specified");
    }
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

private boolean isMultipleResources() {
    int ct = 0;
    if (resources != null) {
        ct += resources.size();
    }
    if (file != null) {
        ct++;
    }
    return ct > 1;
}

private MessageDigest createMessageDigest() throws BuildException {
    MessageDigest messageDigest = null;
    try {
        if (provider != null) {
            messageDigest = MessageDigest.getInstance(algorithm, provider);
        } else {
            messageDigest = MessageDigest.getInstance(algorithm);
        }
    } catch (NoSuchAlgorithmException | NoSuchProviderException e) {
        throw new BuildException(e, getLocation());
    }
    return messageDigest;
}

private void processResources() throws BuildException {
    if (resources != null) {
        for (Iterator i = resources.iterator(); i.hasNext();) {
            Resource r = (Resource) i.next();
            File src = ((FileProvider) r.as(FileProvider.class)).getFile();
            addFileToMap(src, r.getName());
        }
    }
    if (file != null) {
        addFileToMap(file, file.getName());
    }
}

private void addFileToMap(File file, String name) throws BuildException {
    if (totalproperty != null || todir != null) {
        relativeFilePaths.put(file, name.replace(File.separatorChar, '/'));
    }
    addToIncludeFileMap(file);
}