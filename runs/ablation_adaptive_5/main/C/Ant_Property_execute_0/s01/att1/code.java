public void execute() throws BuildException {
    validateConfiguration();
    setConfiguredValue();
    loadConfiguredSources();
    setReferencedValue();
}

private void validateConfiguration() {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }

    if (name != null && untypedValue == null && ref == null) {
        throw new BuildException(
            "You must specify value, location or refid with the name attribute",
            getLocation());
    }

    if (name == null && !hasConfiguredSource()) {
        throw new BuildException(
            "You must specify url, file, resource or environment when not "
            + "using the name attribute",
            getLocation());
    }

    if (prefix != null && url == null && file == null && resource == null) {
        throw new BuildException(
            "Prefix is only valid when loading from a url, file or resource",
            getLocation());
    }
}

private boolean hasConfiguredSource() {
    return url != null || file != null || resource != null || env != null;
}

private void setConfiguredValue() {
    if (name == null || untypedValue == null) {
        return;
    }

    if (relative) {
        addRelativeProperty();
    } else {
        addProperty(name, untypedValue);
    }
}

private void addRelativeProperty() {
    try {
        File from = untypedValue instanceof File
            ? (File) untypedValue
            : new File(untypedValue.toString());
        File to = basedir != null ? basedir : getProject().getBaseDir();
        String relativePath = FileUtils.getRelativePath(to, from);
        relativePath = relativePath.replace('/', File.separatorChar);
        addProperty(name, relativePath);
    } catch (Exception e) {
        throw new BuildException(e, getLocation());
    }
}

private void loadConfiguredSources() {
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

private void setReferencedValue() {
    if (name == null || ref == null) {
        return;
    }

    try {
        addReferencedProperty(getProject());
    } catch (BuildException e) {
        if (fallback == null) {
            throw e;
        }
        addReferencedProperty(fallback);
    }
}

private void addReferencedProperty(Project sourceProject) {
    addProperty(name, ref.getReferencedObject(sourceProject).toString());
}