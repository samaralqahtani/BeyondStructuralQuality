public void execute() throws BuildException {
    Resource resource = getResource();
    validateResource(resource);

    log("Loading " + src, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource, Project.MSG_VERBOSE);
        return;
    }

    Element root = loadDocumentElement();
    addedAttributes = new Hashtable();
    addProperties(root);
}

private void validateResource(Resource resource) {
    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
}

private Element loadDocumentElement() {
    try {
        DocumentBuilder builder = createDocumentBuilder();
        return parseDocument(builder).getDocumentElement();
    } catch (SAXException exception) {
        throw new BuildException("Failed to load " + src, getSaxCause(exception));
    } catch (ParserConfigurationException exception) {
        throw new BuildException(exception);
    } catch (IOException exception) {
        throw new BuildException("Failed to load " + src, exception);
    }
}

private DocumentBuilder createDocumentBuilder()
        throws ParserConfigurationException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);

    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());
    return builder;
}

private Document parseDocument(DocumentBuilder builder)
        throws SAXException, IOException {
    FileProvider fileProvider = (FileProvider) src.as(FileProvider.class);
    if (fileProvider != null) {
        return builder.parse(fileProvider.getFile());
    }

    return builder.parse(src.getInputStream());
}

private Exception getSaxCause(SAXException exception) {
    return exception.getException() != null
            ? exception.getException()
            : exception;
}

private void addProperties(Element root) {
    if (keepRoot) {
        addNodeRecursively(root, prefix, null);
        return;
    }

    NodeList children = root.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
        addNodeRecursively(children.item(i), prefix, null);
    }
}