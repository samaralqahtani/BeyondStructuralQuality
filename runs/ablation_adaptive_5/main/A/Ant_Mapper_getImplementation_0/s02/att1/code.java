public FileNameMapper getImplementation() throws BuildException {
    if (isReference()) {
        return getReferencedImplementation();
    }

    validateConfiguration();

    return container != null ? container : createImplementation();
}

private FileNameMapper getReferencedImplementation() throws BuildException {
    dieOnCircularReference();

    Reference reference = getRefid();
    Object referencedObject = reference.getReferencedObject(getProject());

    if (referencedObject instanceof FileNameMapper) {
        return (FileNameMapper) referencedObject;
    }

    if (referencedObject instanceof Mapper) {
        return ((Mapper) referencedObject).getImplementation();
    }

    throw new BuildException(
        getTypeName(referencedObject)
            + " at reference '"
            + reference.getRefId()
            + "' is not a valid mapper reference."
    );
}

private String getTypeName(Object value) {
    return value == null ? "null" : value.getClass().getName();
}

private void validateConfiguration() throws BuildException {
    if (type == null && classname == null && container == null) {
        throw new BuildException(
            "nested mapper or one of the attributes type or classname is required"
        );
    }

    if (type != null && classname != null) {
        throw new BuildException(
            "must not specify both type and classname attribute"
        );
    }
}

private FileNameMapper createImplementation() throws BuildException {
    try {
        FileNameMapper mapper = (FileNameMapper) getImplementationClass()
            .getDeclaredConstructor()
            .newInstance();

        Project project = getProject();
        if (project != null) {
            project.setProjectReference(mapper);
        }

        mapper.setFrom(from);
        mapper.setTo(to);
        return mapper;
    } catch (BuildException exception) {
        throw exception;
    } catch (Throwable exception) {
        throw new BuildException(exception);
    }
}