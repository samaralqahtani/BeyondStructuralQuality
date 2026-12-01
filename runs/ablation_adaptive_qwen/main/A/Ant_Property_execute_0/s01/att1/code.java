public void execute() throws BuildException {
    validateConfiguration();
    executePropertyOperations();
}

private void validateConfiguration() {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }

    validateNameAttributeRequirements();
    validateSourceRequirements();
    validatePrefixUsage();
}

private void validateNameAttributeRequirements() {
    if (name != null) {
        if (untypedValue == null && ref == null) {
            throw new BuildException("You must specify value, location or "
                                     + "refid with the name attribute",
                                     getLocation());
        }
    } else {
        if (url == null && file == null && resource == null && env == null) {
            throw new BuildException("You must specify url, file, resource or "
                                     + "environment when not using the "
                                     + "name attribute", getLocation());
        }
    }
}

private void validateSourceRequirements() {
    boolean hasSource = url != null || file != null || resource != null || env != null;
    if (!hasSource && name == null) {
        throw new BuildException("No source specified", getLocation());
    }
}

private void validatePrefixUsage() {
    if (url == null && file == null && resource == null && prefix != null) {
        throw new BuildException("Prefix is only valid when loading from "
                                 + "a url, file or resource", getLocation());
    }
}

private void executePropertyOperations() {
    handleNameWithValue();
    loadFromFile();
    loadFromUrl();
    loadFromResource();
    loadFromEnvironment();
    handleNameWithReference();
}

private void handleNameWithValue() {
    if (name != null && untypedValue != null) {
        if (relative) {
            handleRelativePath();
        } else {
            addProperty(name, untypedValue);
        }
    }
}

private void handleRelativePath() {
    try {
        File from = untypedValue instanceof File ? (File)untypedValue : new File(untypedValue.toString());
        File to = basedir != null ? basedir : getProject().getBaseDir();
        String relPath = FileUtils.getRelativePath(to, from);
        relPath = relPath.replace('/', File.separatorChar);
        addProperty(name, relPath);
    } catch (Exception e) {
        throw new BuildException(e, getLocation());
    }
}

private void loadFromFile() {
    if (file != null) {
        loadFile(file);
    }
}

private void loadFromUrl() {
    if (url != null) {
        loadUrl(url);
    }
}

private void loadFromResource() {
    if (resource != null) {
        loadResource(resource);
    }
}

private void loadFromEnvironment() {
    if (env != null) {
        loadEnvironment(env);
    }
}

private void handleNameWithReference() {
    if (name != null && ref != null) {
        try {
            addProperty(name, ref.getReferencedObject(getProject()).toString());
        } catch (BuildException be) {
            handleReferenceFallback(be);
        }
    }
}

private void handleReferenceFallback(BuildException be) {
    if (fallback != null) {
        addProperty(name, ref.getReferencedObject(fallback).toString());
    } else {
        throw be;
    }
}