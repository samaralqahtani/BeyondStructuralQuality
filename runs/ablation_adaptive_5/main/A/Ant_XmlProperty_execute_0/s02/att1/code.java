public void execute() throws BuildException {
    Resource resource = getResource();
    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }

    log("Loading " + src, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource, Project.MSG_VERBOSE);
        return;
    }

    try {
        processDocument(loadDocument());
    } catch (SAXException e) {
        throw new BuildException("Failed to load " + src, getUnderlyingException(e));
    } catch (ParserConfigurationException e) {
        throw new BuildException(e);
    } catch (IOException e) {
        throw new BuildException("Failed to load " + src, e);
    }
}

private Document loadDocument()
        throws ParserConfigurationException, SAXException, IOException {
    DocumentBuilder builder = createDocumentBuilder();
    FileProvider fileProvider = (FileProvider) src.as(FileProvider.class);

    if (fileProvider != null) {
        return builder.parse(fileProvider.getFile());
    }

    try (java.io.InputStream input = src.getInputStream()) {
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

private void processDocument(Document document) {
    Element root = document.getDocumentElement();
    addedAttributes = new Hashtable();

    if (keepRoot) {
        addNodeRecursively(root, prefix, null);
        return;
    }

    addChildNodes(root);
}

private void addChildNodes(Element element) {
    NodeList children = element.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
        addNodeRecursively(children.item(i), prefix, null);
    }
}

private Exception getUnderlyingException(SAXException exception) {
    return exception.getException() != null
            ? exception.getException()
            : exception;
}