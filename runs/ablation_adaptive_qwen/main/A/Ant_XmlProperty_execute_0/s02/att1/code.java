public void execute() throws BuildException {
    Resource resource = getResource();
    validateResource(resource);
    
    try {
        processResource(resource);
    } catch (SAXException sxe) {
        handleSAXException(sxe);
    } catch (ParserConfigurationException pce) {
        throw new BuildException(pce);
    } catch (IOException ioe) {
        throw new BuildException("Failed to load " + src, ioe);
    }
}

private void validateResource(Resource resource) {
    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
}

private void processResource(Resource resource) throws SAXException, ParserConfigurationException, IOException {
    log("Loading " + src, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource, Project.MSG_VERBOSE);
        return;
    }

    Document document = parseDocument(resource);
    Element topElement = document.getDocumentElement();

    // Keep a hashtable of attributes added by this task.
    // This task is allow to override its own properties
    // but not other properties.  So we need to keep track
    // of which properties we've added.
    addedAttributes = new Hashtable();

    if (keepRoot) {
        addNodeRecursively(topElement, prefix, null);
    } else {
        processChildNodes(topElement);
    }
}

private Document parseDocument(Resource resource) throws SAXException, ParserConfigurationException, IOException {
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