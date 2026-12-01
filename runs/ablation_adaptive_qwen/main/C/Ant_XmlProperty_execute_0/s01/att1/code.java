public void execute() throws BuildException {
    Resource r = getResource();
    
    if (r == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
    
    try {
        processResource(r);
    } catch (SAXException sxe) {
        handleSAXException(sxe);
    } catch (ParserConfigurationException pce) {
        throw new BuildException(pce);
    } catch (IOException ioe) {
        throw new BuildException("Failed to load " + src, ioe);
    }
}

private void processResource(Resource r) throws SAXException, IOException, ParserConfigurationException {
    log("Loading " + src, Project.MSG_VERBOSE);
    
    if (!r.isExists()) {
        log("Unable to find property resource: " + r, Project.MSG_VERBOSE);
        return;
    }
    
    Document document = parseDocument(r);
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

private Document parseDocument(Resource r) throws SAXException, IOException, ParserConfigurationException {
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

private void processChildNodes(Element topElement) {
    NodeList topChildren = topElement.getChildNodes();
    int numChildren = topChildren.getLength();
    for (int i = 0; i < numChildren; i++) {
        addNodeRecursively(topChildren.item(i), prefix, null);
    }
}

private void handleSAXException(SAXException sxe) {
    Exception x = sxe;
    if (sxe.getException() != null) {
        x = sxe.getException();
    }
    throw new BuildException("Failed to load " + src, x);
}