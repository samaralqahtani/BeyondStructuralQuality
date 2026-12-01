public void execute() throws BuildException {
    Resource r = getResource();

    if (r == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
    try {
        log("Loading " + src, Project.MSG_VERBOSE);
        if (r.isExists()) {
            processResource(r);
        } else {
            log("Unable to find property resource: " + r, Project.MSG_VERBOSE);
        }
    } catch (SAXException | ParserConfigurationException | IOException e) {
        handleException(e);
    }
}

private void processResource(Resource r) throws SAXException, IOException, ParserConfigurationException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);
    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());
    Document document = getDocument(builder, r);
    Element topElement = document.getDocumentElement();
    addedAttributes = new Hashtable();

    if (keepRoot) {
        addNodeRecursively(topElement, prefix, null);
    } else {
        processChildNodes(topElement);
    }
}

private Document getDocument(DocumentBuilder builder, Resource r) throws SAXException, IOException {
    FileProvider fp = (FileProvider) src.as(FileProvider.class);
    if (fp != null) {
        return builder.parse(fp.getFile());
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

private void handleException(Exception e) throws BuildException {
    Exception x = e instanceof SAXException && ((SAXException) e).getException() != null ? ((SAXException) e).getException() : e;
    throw new BuildException("Failed to load " + src, x);
}