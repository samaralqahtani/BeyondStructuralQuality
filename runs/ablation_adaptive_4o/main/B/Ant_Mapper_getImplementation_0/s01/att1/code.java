public FileNameMapper getImplementation() throws BuildException {
    if (isReference()) {
        return resolveReference();
    }

    validateAttributes();

    if (container != null) {
        return container;
    }

    if (type != null) {
        return createTypeBasedMapper();
    }

    return createClassBasedMapper();
}

private FileNameMapper resolveReference() throws BuildException {
    dieOnCircularReference();
    Reference r = getRefid();
    Object o = r.getReferencedObject(getProject());

    if (o instanceof FileNameMapper) {
        return (FileNameMapper) o;
    }
    if (o instanceof Mapper) {
        return ((Mapper) o).getImplementation();
    }

    String od = o == null ? "null" : o.getClass().getName();
    throw new BuildException(od + " at reference '" + r.getRefId() + "' is not a valid mapper reference.");
}

private void validateAttributes() throws BuildException {
    if (type == null && classname == null && container == null) {
        throw new BuildException("nested mapper or one of the attributes type or classname is required");
    }

    if (type != null && classname != null) {
        throw new BuildException("must not specify both type and classname attribute");
    }
}

private FileNameMapper createTypeBasedMapper() throws BuildException {
    try {
        FileNameMapper mapper = (FileNameMapper) getImplementationClass().newInstance();
        configureMapper(mapper);
        return mapper;
    } catch (BuildException be) {
        throw be;
    } catch (Throwable t) {
        throw new BuildException(t);
    }
}

private FileNameMapper createClassBasedMapper() throws BuildException {
    try {
        FileNameMapper mapper = (FileNameMapper) getImplementationClass().newInstance();
        configureMapper(mapper);
        return mapper;
    } catch (BuildException be) {
        throw be;
    } catch (Throwable t) {
        throw new BuildException(t);
    }
}

private void configureMapper(FileNameMapper mapper) {
    final Project p = getProject();
    if (p != null) {
        p.setProjectReference(mapper);
    }
    mapper.setFrom(from);
    mapper.setTo(to);
}