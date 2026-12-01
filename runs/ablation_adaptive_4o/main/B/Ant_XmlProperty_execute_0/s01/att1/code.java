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
        Document document = parseDocument(resource);
        Element topElement = document.getDocumentElement();

        addedAttributes = new Hashtable();

        if (keepRoot) {
            addNodeRecursively(topElement, prefix, null);
        } else {
            processChildNodes(topElement);
        }
    } catch (SAXException | ParserConfigurationException | IOException e) {
        handleParsingException(e);
    }
}

private Document parseDocument(Resource resource) throws ParserConfigurationException, SAXException, IOException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);

    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());

    FileProvider fileProvider = (FileProvider) src.as(FileProvider.class);
    if (fileProvider != null) {
        return builder.parse(fileProvider.getFile());
    } else {
        return builder.parse(src.getInputStream());
    }
}

private void processChildNodes(Element topElement) {
    NodeList topChildren = topElement.getChildNodes();
    int numChildren = topChildren.getLength();
    for (int i = 0; i < numChildren; i++) {
        addNodeRecursively(topChildren.item(i), prefix, null);
    }
}

private void handleParsingException(Exception e) throws BuildException {
    if (e instanceof SAXException) {
        SAXException sxe = (SAXException) e;
        Exception nestedException = sxe.getException() != null ? sxe.getException() : sxe;
        throw new BuildException("Failed to load " + src, nestedException);
    } else if (e instanceof ParserConfigurationException) {
        throw new BuildException(e);
    } else if (e instanceof IOException) {
        throw new BuildException("Failed to load " + src, e);
    }
}