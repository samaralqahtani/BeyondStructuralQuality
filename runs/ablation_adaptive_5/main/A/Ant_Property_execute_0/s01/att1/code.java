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

    if (name != null && untypedValue == null && ref == null) {
        throw new BuildException(
            "You must specify value, location or refid with the name attribute",
            getLocation()
        );
    }

    if (name == null && !hasConfiguredSource()) {
        throw new BuildException(
            "You must specify url, file, resource or environment when not "
                + "using the name attribute",
            getLocation()
        );
    }

    if (prefix != null && !hasPrefixCompatibleSource()) {
        throw new BuildException(
            "Prefix is only valid when loading from a url, file or resource",
            getLocation()
        );
    }
}

private boolean hasConfiguredSource() {
    return url != null || file != null || resource != null || env != null;
}

private boolean hasPrefixCompatibleSource() {
    return url != null || file != null || resource != null;
}

private void addNamedValue() {
    if (name == null || untypedValue == null) {
        return;
    }

    if (!relative) {
        addProperty(name, untypedValue);
        return;
    }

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