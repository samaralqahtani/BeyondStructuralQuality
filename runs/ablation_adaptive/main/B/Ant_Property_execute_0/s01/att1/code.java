public void execute() throws BuildException {
    validateProject();
    validateNameAndValue();
    validateUrlFileResourcePrefix();
    addPropertyFromValue();
    loadPropertiesFromFile();
    loadPropertiesFromUrl();
    loadPropertiesFromResource();
    loadPropertiesFromEnvironment();
    addPropertyFromRef();
}

private void validateProject() throws IllegalStateException {
    if (getProject() == null) {
        throw new IllegalStateException("project has not been set");
    }
}

private void validateNameAndValue() throws BuildException {
    if (name != null && untypedValue == null && ref == null) {
        throw new BuildException("You must specify value, location or refid with the name attribute", getLocation());
    } else if (name == null && url == null && file == null && resource == null && env == null) {
        throw new BuildException("You must specify url, file, resource or environment when not using the name attribute", getLocation());
    }
}

private void validateUrlFileResourcePrefix() throws BuildException {
    if (url == null && file == null && resource == null && prefix != null) {
        throw new BuildException("Prefix is only valid when loading from a url, file or resource", getLocation());
    }
}

private void addPropertyFromValue() throws BuildException {
    if (name != null && untypedValue != null) {
        if (relative) {
            try {
                File from = untypedValue instanceof File ? (File) untypedValue : new File(untypedValue.toString());
                File to = basedir != null ? basedir : getProject().getBaseDir();
                String relPath = FileUtils.getRelativePath(to, from);
                relPath = relPath.replace('/', File.separatorChar);
                addProperty(name, relPath);
            } catch (Exception e) {
                throw new BuildException(e, getLocation());
            }
        } else {
            addProperty(name, untypedValue);
        }
    }
}

private void loadPropertiesFromFile() {
    if (file != null) {
        loadFile(file);
    }
}

private void loadPropertiesFromUrl() {
    if (url != null) {
        loadUrl(url);
    }
}

private void loadPropertiesFromResource() {
    if (resource != null) {
        loadResource(resource);
    }
}

private void loadPropertiesFromEnvironment() {
    if (env != null) {
        loadEnvironment(env);
    }
}

private void addPropertyFromRef() throws BuildException {
    if ((name != null) && (ref != null)) {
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
}