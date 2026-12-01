private boolean validateAndExecute() throws BuildException {
    String savedFileExt = fileext;
    
    try {
        validateInputs();
        initializeMessageDigest();
        validateFileExtension();
        populateFileMaps();
        return generateChecksums();
    } finally {
        fileext = savedFileExt;
        includeFileMap.clear();
    }
}

private void validateInputs() throws BuildException {
    if (file == null && (resources == null || resources.size() == 0)) {
        throw new BuildException(
            "Specify at least one source - a file or a resource collection.");
    }
    
    if (!(resources == null || resources.isFilesystemOnly())) {
        throw new BuildException("Can only calculate checksums for file-based resources.");
    }
    
    if (file != null && file.exists() && file.isDirectory()) {
        throw new BuildException("Checksum cannot be generated for directories");
    }
    
    validatePropertyCombinations();
}

private void validatePropertyCombinations() throws BuildException {
    if (file != null && totalproperty != null) {
        throw new BuildException("File and Totalproperty cannot co-exist.");
    }
    
    if (property != null && fileext != null) {
        throw new BuildException("Property and FileExt cannot co-exist.");
    }
    
    if (property != null) {
        validatePropertyUsage();
    }
    
    if (verifyProperty != null) {
        isCondition = true;
    }
    
    if (verifyProperty != null && forceOverwrite) {
        throw new BuildException("VerifyProperty and ForceOverwrite cannot co-exist.");
    }
    
    if (isCondition && forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when conditions are being used.");
    }
}

private void validatePropertyUsage() throws BuildException {
    if (forceOverwrite) {
        throw new BuildException(
            "ForceOverwrite cannot be used when Property is specified");
    }
    
    int count = 0;
    if (resources != null) {
        count += resources.size();
    }
    if (file != null) {
        count++;
    }
    
    if (count > 1) {
        throw new BuildException(
            "Multiple files cannot be used when Property is specified");
    }
}

private void initializeMessageDigest() throws BuildException {
    messageDigest = null;
    
    if (provider != null) {
        try {
            messageDigest = MessageDigest.getInstance(algorithm, provider);
        } catch (NoSuchAlgorithmException | NoSuchProviderException e) {
            throw new BuildException(e, getLocation());
        }
    } else {
        try {
            messageDigest = MessageDigest.getInstance(algorithm);
        } catch (NoSuchAlgorithmException e) {
            throw new BuildException(e, getLocation());
        }
    }
    
    if (messageDigest == null) {
        throw new BuildException("Unable to create Message Digest", getLocation());
    }
}

private void validateFileExtension() throws BuildException {
    if (fileext == null) {
        fileext = "." + algorithm;
    } else if (fileext.trim().length() == 0) {
        throw new BuildException("File extension when specified must not be an empty string");
    }
}

private void populateFileMaps() {
    if (resources != null) {
        for (Iterator i = resources.iterator(); i.hasNext();) {
            Resource r = (Resource) i.next();
            File src = ((FileProvider) r.as(FileProvider.class)).getFile();
            
            if (totalproperty != null || todir != null) {
                // Use '/' to calculate digest based on file name.
                // This is required in order to get the same result
                // on different platforms.
                relativeFilePaths.put(src, r.getName().replace(File.separatorChar, '/'));
            }
            addToIncludeFileMap(src);
        }
    }
    
    if (file != null) {
        if (totalproperty != null || todir != null) {
            relativeFilePaths.put(
                file, file.getName().replace(File.separatorChar, '/'));
        }
        addToIncludeFileMap(file);
    }
}