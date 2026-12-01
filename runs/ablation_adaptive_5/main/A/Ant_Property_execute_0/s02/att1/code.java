public void execute() throws BuildException {
    validateConfiguration();

    addNamedValue();
    loadConfiguredSources();
    addReferencedValue();
}

private void validateConfiguration() {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }

    if (name != null) {
        validateNamedProperty();
    } else {
        validatePropertySource();
    }

    if (prefix != null && !hasLoadableSource()) {
        throw new BuildException(
                "Prefix is only valid when loading from a url, file or resource",
                getLocation());
    }
}

private void validateNamedProperty() {
    if (untypedValue == null && ref == null) {
        throw new BuildException(
                "You must specify value, location or refid with the name attribute",
                getLocation());
    }
}

private void validatePropertySource() {
    if (!hasLoadableSource() && env == null) {
        throw new BuildException(
                "You must specify url, file, resource or environment when not "
                        + "using the name attribute",
                getLocation());
    }
}

private boolean hasLoadableSource() {
    return url != null || file != null || resource != null;
}

private void addNamedValue() {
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
        File source = untypedValue instanceof File
                ? (File) untypedValue
                : new File(untypedValue.toString());
        File target = basedir != null ? basedir : getProject().getBaseDir();
        String relativePath = FileUtils.getRelativePath(target, source)
                .replace('/', File.separatorChar);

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

private void addReferencedValue() {
    if (name == null || ref == null) {
        return;
    }

    try {
        addProperty(name, ref.getReferencedObject(getProject()).toString());
    } catch (BuildException exception) {
        if (fallback == null) {
            throw exception;
        }
        addProperty(name, ref.getReferencedObject(fallback).toString());
    }
}