public void execute() throws BuildException {
    Resource r = getResource();

    if (r == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }

    try {
        log("Loading " + src, Project.MSG_VERBOSE);

        if (r.isExists()) {
            Document document = createDocument(r);
            Element topElement = document.getDocumentElement();

            addedAttributes = new Hashtable();

            processNodes(topElement);
        } else {
            log("Unable to find property resource: " + r, Project.MSG_VERBOSE);
        }

    } catch (SAXException | IOException sxe) {
        handleException(sxe);
    } catch (ParserConfigurationException pce) {
        throw new BuildException(pce);
    }
}

private Document createDocument(Resource r) throws ParserConfigurationException, SAXException, IOException {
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

private void processNodes(Element topElement) {
    if (keepRoot) {
        addNodeRecursively(topElement, prefix, null);
    } else {
        NodeList topChildren = topElement.getChildNodes();
        int numChildren = topChildren.getLength();
        for (int i = 0; i < numChildren; i++) {
            addNodeRecursively(topChildren.item(i), prefix, null);
        }
    }
}

private void handleException(Exception e) throws BuildException {
    if (e instanceof SAXException && ((SAXException) e).getException() != null) {
        throw new BuildException("Failed to load " + src, ((SAXException) e).getException());
    } else {
        throw new BuildException("Failed to load " + src, e);
    }
}