public void execute() throws BuildException {
    Resource r = getResource();

    if (r == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }

    try {
        log("Loading " + src, Project.MSG_VERBOSE);

        if (!r.isExists()) {
            log("Unable to find property resource: " + r, Project.MSG_VERBOSE);
            return;
        }

        Document document = parseDocument(r);
        Element topElement = document.getDocumentElement();

        addedAttributes = new Hashtable();

        if (keepRoot) {
            addNodeRecursively(topElement, prefix, null);
        } else {
            addNodesRecursivelyFromChildren(topElement);
        }

    } catch (SAXException | IOException | ParserConfigurationException e) {
        handleException(e);
    }
}

private Document parseDocument(Resource r) throws ParserConfigurationException, SAXException, IOException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);
    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());

    FileProvider fp = (FileProvider) src.as(FileProvider.class);
    if (fp != null) {
        return builder.parse(fp.getFile());
    } else {
        return builder.parse(src.getInputStream());
    }
}

private void addNodesRecursivelyFromChildren(Element topElement) {
    NodeList topChildren = topElement.getChildNodes();
    int numChildren = topChildren.getLength();
    for (int i = 0; i < numChildren; i++) {
        addNodeRecursively(topChildren.item(i), prefix, null);
    }
}

private void handleException(Exception e) throws BuildException {
    if (e instanceof SAXException) {
        Exception x = ((SAXException) e).getException() != null ? ((SAXException) e).getException() : e;
        throw new BuildException("Failed to load " + src, x);
    } else if (e instanceof ParserConfigurationException) {
        throw new BuildException(e);
    } else if (e instanceof IOException) {
        throw new BuildException("Failed to load " + src, e);
    }
}