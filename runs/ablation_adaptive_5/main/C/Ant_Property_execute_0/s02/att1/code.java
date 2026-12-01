public void execute() throws BuildException {
    validateConfiguration();
    addConfiguredValue();
    loadConfiguredSources();
    addReferencedValue();
}

private void validateConfiguration() {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }

    if (name != null) {
        if (untypedValue == null && ref == null) {
            throw new BuildException(
                "You must specify value, location or refid with the name attribute",
                getLocation());
        }
    } else if (!hasPropertySource()) {
        throw new BuildException(
            "You must specify url, file, resource or environment when not "
            + "using the name attribute",
            getLocation());
    }

    if (prefix != null && !hasPrefixCompatibleSource()) {
        throw new BuildException(
            "Prefix is only valid when loading from a url, file or resource",
            getLocation());
    }
}

private boolean hasPropertySource() {
    return url != null || file != null || resource != null || env != null;
}

private boolean hasPrefixCompatibleSource() {
    return url != null || file != null || resource != null;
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
        addProperty(name, getRelativeValue());
    } catch (Exception e) {
        throw new BuildException(e, getLocation());
    }
}

private String getRelativeValue() throws Exception {
    File from;
    if (untypedValue instanceof File) {
        from = (File) untypedValue;
    } else {
        from = new File(untypedValue.toString());
    }

    File to = basedir;
    if (to == null) {
        to = getProject().getBaseDir();
    }

    String relativePath = FileUtils.getRelativePath(to, from);
    return relativePath.replace('/', File.separatorChar);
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
        addReferencedValue(getProject());
    } catch (BuildException e) {
        if (fallback == null) {
            throw e;
        }
        addReferencedValue(fallback);
    }
}

private void addReferencedValue(Project sourceProject) {
    Object referencedObject = ref.getReferencedObject(sourceProject);
    addProperty(name, referencedObject.toString());
}