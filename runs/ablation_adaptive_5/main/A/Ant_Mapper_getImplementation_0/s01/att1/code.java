public FileNameMapper getImplementation() throws BuildException {
    if (isReference()) {
        return getReferencedImplementation();
    }

    validateConfiguration();

    return container != null ? container : createImplementation();
}

private FileNameMapper getReferencedImplementation() {
    dieOnCircularReference();

    Reference reference = getRefid();
    Object referencedObject = reference.getReferencedObject(getProject());

    if (referencedObject instanceof FileNameMapper) {
        return (FileNameMapper) referencedObject;
    }
    if (referencedObject instanceof Mapper) {
        return ((Mapper) referencedObject).getImplementation();
    }

    String typeName = referencedObject == null
        ? "null"
        : referencedObject.getClass().getName();

    throw new BuildException(
        typeName + " at reference '" + reference.getRefId()
            + "' is not a valid mapper reference.");
}

private void validateConfiguration() {
    if (type == null && classname == null && container == null) {
        throw new BuildException(
            "nested mapper or one of the attributes type or classname is required");
    }

    if (container == null && type != null && classname != null) {
        throw new BuildException(
            "must not specify both type and classname attribute");
    }
}

private FileNameMapper createImplementation() {
    try {
        FileNameMapper mapper = (FileNameMapper) getImplementationClass()
            .getDeclaredConstructor()
            .newInstance();

        configureMapper(mapper);
        return mapper;
    } catch (BuildException exception) {
        throw exception;
    } catch (Throwable exception) {
        throw new BuildException(exception);
    }
}

private void configureMapper(FileNameMapper mapper) {
    Project project = getProject();
    if (project != null) {
        project.setProjectReference(mapper);
    }

    mapper.setFrom(from);
    mapper.setTo(to);
}