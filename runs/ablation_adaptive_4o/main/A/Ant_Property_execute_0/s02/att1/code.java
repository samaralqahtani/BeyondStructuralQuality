public void execute() throws BuildException {
    validateProject();
    validateAttributes();
    handleNameAndValue();
    loadResources();
    handleReference();
}

private void validateProject() {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }
}

private void validateAttributes() {
    if (name != null) {
        validateNameAttributes();
    } else {
        validateNonNameAttributes();
    }
    validatePrefixUsage();
}

private void validateNameAttributes() {
    if (untypedValue == null && ref == null) {
        throw new BuildException("You must specify value, location or refid with the name attribute", getLocation());
    }
}

private void validateNonNameAttributes() {
    if (url == null && file == null && resource == null && env == null) {
        throw new BuildException("You must specify url, file, resource or environment when not using the name attribute", getLocation());
    }
}

private void validatePrefixUsage() {
    if (url == null && file == null && resource == null && prefix != null) {
        throw new BuildException("Prefix is only valid when loading from a url, file or resource", getLocation());
    }
}

private void handleNameAndValue() {
    if (name != null && untypedValue != null) {
        if (relative) {
            addRelativeProperty();
        } else {
            addProperty(name, untypedValue);
        }
    }
}

private void addRelativeProperty() {
    try {
        File from = untypedValue instanceof File ? (File) untypedValue : new File(untypedValue.toString());
        File to = basedir != null ? basedir : getProject().getBaseDir();
        String relPath = FileUtils.getRelativePath(to, from).replace('/', File.separatorChar);
        addProperty(name, relPath);
    } catch (Exception e) {
        throw new BuildException(e, getLocation());
    }
}

private void loadResources() {
    if (file != null) {
        loadFile(file);
    }
    if (url != null) {
        loadUrl(url);
    }
    if (resource != null) {
        loadResource(resource);
    }
    if (env != null) {
        loadEnvironment(env);
    }
}

private void handleReference() {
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