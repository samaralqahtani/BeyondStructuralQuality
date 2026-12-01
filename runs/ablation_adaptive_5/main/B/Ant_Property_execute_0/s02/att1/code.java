public void execute() throws BuildException {
    validateConfiguration();
    addConfiguredValue();
    loadConfiguredSources();
    addConfiguredReference();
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

    if (name == null
            && url == null
            && file == null
            && resource == null
            && env == null) {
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

private void addConfiguredValue() {
    if (name == null || untypedValue == null) {
        return;
    }

    if (!relative) {
        addProperty(name, untypedValue);
        return;
    }

    try {
        File source = toFile(untypedValue);
        File base = basedir == null ? getProject().getBaseDir() : basedir;
        String relativePath = FileUtils.getRelativePath(base, source);
        relativePath = relativePath.replace('/', File.separatorChar);
        addProperty(name, relativePath);
    } catch (Exception e) {
        throw new BuildException(e, getLocation());
    }
}

private File toFile(Object source) {
    if (source instanceof File) {
        return (File) source;
    }
    return new File(source.toString());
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

private void addConfiguredReference() {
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
    Object referencedObject = ref.getReferencedObject(sourceProject);
    addProperty(name, referencedObject.toString());
}