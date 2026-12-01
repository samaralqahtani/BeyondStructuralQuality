public void execute() throws BuildException {
    validateProject();
    validateAttributes();

    if (name != null && untypedValue != null) {
        handleNameAndValue();
    }

    loadResources();

    if (name != null && ref != null) {
        handleReference();
    }
}

private void validateProject() {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }
}

private void validateAttributes() throws BuildException {
    if (name != null) {
        validateNameAttributes();
    } else {
        validateNonNameAttributes();
    }

    if (url == null && file == null && resource == null && prefix != null) {
        throw new BuildException("Prefix is only valid when loading from a url, file or resource", getLocation());
    }
}

private void validateNameAttributes() throws BuildException {
    if (untypedValue == null && ref == null) {
        throw new BuildException("You must specify value, location or refid with the name attribute", getLocation());
    }
}

private void validateNonNameAttributes() throws BuildException {
    if (url == null && file == null && resource == null && env == null) {
        throw new BuildException("You must specify url, file, resource or environment when not using the name attribute", getLocation());
    }
}

private void handleNameAndValue() throws BuildException {
    if (relative) {
        addRelativeProperty();
    } else {
        addProperty(name, untypedValue);
    }
}

private void addRelativeProperty() throws BuildException {
    try {
        File from = untypedValue instanceof File ? (File) untypedValue : new File(untypedValue.toString());
        File to = basedir != null ? basedir : getProject().getBaseDir();
        String relPath = FileUtils.getRelativePath(to, from).replace('/', File.separatorChar);
        addProperty(name, relPath);
    } catch (Exception e) {
        throw new BuildException(e, getLocation());
    }
}

private void loadResources() throws BuildException {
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

private void handleReference() throws BuildException {
    try {
        addProperty(name, ref.getReferencedObject(getProject()).toString());
    } catch (BuildException be) {
        if (fallback != null) {
            addProperty(name, ref.getReferencedObject(fallback).toString());
        } else {
            throw be;
        }
    }
}