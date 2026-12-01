public void execute() throws BuildException {
    Resource resource = getResource();
    validateResource(resource);
    
    if (!resource.isExists()) {
        handleMissingResource(resource);
        return;
    }
    
    try {
        log("Loading " + src, Project.MSG_VERBOSE);
        processResource(resource);
    } catch (SAXException sxe) {
        handleSAXException(sxe);
    } catch (ParserConfigurationException pce) {
        throw new BuildException(pce);
    } catch (IOException ioe) {
        throw new BuildException("Failed to load " + src, ioe);
    }
}

private void validateResource(Resource resource) throws BuildException {
    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
}

private void handleMissingResource(Resource resource) {
    log("Unable to find property resource: " + resource, Project.MSG_VERBOSE);
}

private void processResource(Resource resource) throws ParserConfigurationException, SAXException, IOException {
    Document document = parseDocument(resource);
    Element topElement = document.getDocumentElement();
    
    addedAttributes = new Hashtable();
    
    if (keepRoot) {
        addNodeRecursively(topElement, prefix, null);
    } else {
        processChildNodes(topElement);
    }
}

private Document parseDocument(Resource resource) throws ParserConfigurationException, SAXException, IOException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);
    
    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());
    
    FileProvider fileProvider = (FileProvider) resource.as(FileProvider.class);
    if (fileProvider != null) {
        return builder.parse(fileProvider.getFile());
    } else {
        return builder.parse(resource.getInputStream());
    }
}

private void processChildNodes(Element topElement) {
    NodeList topChildren = topElement.getChildNodes();
    int numChildren = topChildren.getLength();
    for (int i = 0; i < numChildren; i++) {
        addNodeRecursively(topChildren.item(i), prefix, null);
    }
}

private void handleSAXException(SAXException sxe) {
    Exception exception = sxe.getException() != null ? sxe.getException() : sxe;
    throw new BuildException("Failed to load " + src, exception);
}