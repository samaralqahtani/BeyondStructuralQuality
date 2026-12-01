public void execute() throws BuildException {
    Resource resource = requireResource();
    log("Loading " + resource, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource, Project.MSG_VERBOSE);
        return;
    }

    try {
        Element rootElement = parse(resource).getDocumentElement();
        addedAttributes = new Hashtable();
        addRootProperties(rootElement);
    } catch (SAXException e) {
        throw new BuildException("Failed to load " + resource, getCause(e));
    } catch (ParserConfigurationException e) {
        throw new BuildException(e);
    } catch (IOException e) {
        throw new BuildException("Failed to load " + resource, e);
    }
}

private Resource requireResource() {
    Resource resource = getResource();
    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
    return resource;
}

private Document parse(Resource resource)
        throws ParserConfigurationException, SAXException, IOException {
    DocumentBuilder builder = createDocumentBuilder();
    FileProvider fileProvider = (FileProvider) resource.as(FileProvider.class);

    if (fileProvider != null) {
        return builder.parse(fileProvider.getFile());
    }

    try (InputStream input = resource.getInputStream()) {
        return builder.parse(input);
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

private void addRootProperties(Element rootElement) {
    if (keepRoot) {
        addNodeRecursively(rootElement, prefix, null);
        return;
    }

    NodeList children = rootElement.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
        addNodeRecursively(children.item(i), prefix, null);
    }
}

private Exception getCause(SAXException exception) {
    return exception.getException() == null
            ? exception
            : exception.getException();
}