public void execute() throws BuildException {
    validateConfiguration();
    
    if (shouldLoadPropertyValue()) {
        loadPropertyValue();
    } else if (shouldLoadReferenceValue()) {
        loadReferenceValue();
    } else {
        loadFromSource();
    }
}

private void validateConfiguration() throws BuildException {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }

    if (name != null) {
        validateNamedPropertyConfiguration();
    } else {
        validateUnnamedPropertyConfiguration();
    }

    if (isPrefixInvalid()) {
        throw new BuildException("Prefix is only valid when loading from "
                                 + "a url, file or resource", getLocation());
    }
}

private void validateNamedPropertyConfiguration() throws BuildException {
    if (untypedValue == null && ref == null) {
        throw new BuildException("You must specify value, location or "
                                 + "refid with the name attribute",
                                 getLocation());
    }
}

private void validateUnnamedPropertyConfiguration() throws BuildException {
    if (url == null && file == null && resource == null && env == null) {
        throw new BuildException("You must specify url, file, resource or "
                                 + "environment when not using the "
                                 + "name attribute", getLocation());
    }
}

private boolean isPrefixInvalid() {
    return url == null && file == null && resource == null && prefix != null;
}

private boolean shouldLoadPropertyValue() {
    return name != null && untypedValue != null;
}

private boolean shouldLoadReferenceValue() {
    return name != null && ref != null;
}

private void loadPropertyValue() throws BuildException {
    if (relative) {
        loadRelativePropertyValue();
    } else {
        addProperty(name, untypedValue);
    }
}

private void loadRelativePropertyValue() throws BuildException {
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

private void loadReferenceValue() throws BuildException {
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

private void loadFromSource() throws BuildException {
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