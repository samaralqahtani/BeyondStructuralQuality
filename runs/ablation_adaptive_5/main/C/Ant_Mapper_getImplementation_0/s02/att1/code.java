public FileNameMapper getImplementation() throws BuildException {
    if (isReference()) {
        return getReferencedImplementation();
    }

    if (container != null) {
        return container;
    }

    validateImplementationDefinition();
    return createImplementation();
}

private FileNameMapper getReferencedImplementation() throws BuildException {
    dieOnCircularReference();

    Reference reference = getRefid();
    Object referencedObject =
        reference.getReferencedObject(getProject());

    if (referencedObject instanceof FileNameMapper) {
        return (FileNameMapper) referencedObject;
    }

    if (referencedObject instanceof Mapper) {
        return ((Mapper) referencedObject).getImplementation();
    }

    String className = referencedObject == null
        ? "null"
        : referencedObject.getClass().getName();

    throw new BuildException(className + " at reference '"
        + reference.getRefId()
        + "' is not a valid mapper reference.");
}

private void validateImplementationDefinition() throws BuildException {
    if (type == null && classname == null) {
        throw new BuildException(
            "nested mapper or one of the attributes type or classname "
            + "is required");
    }

    if (type != null && classname != null) {
        throw new BuildException(
            "must not specify both type and classname attribute");
    }
}

private FileNameMapper createImplementation() throws BuildException {
    try {
        FileNameMapper mapper =
            (FileNameMapper) getImplementationClass().newInstance();

        Project currentProject = getProject();
        if (currentProject != null) {
            currentProject.setProjectReference(mapper);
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