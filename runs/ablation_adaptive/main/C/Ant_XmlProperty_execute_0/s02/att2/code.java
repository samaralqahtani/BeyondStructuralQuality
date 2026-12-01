public void execute() throws BuildException {
    Resource r = getResource();

    if (r == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }
    if (!r.isExists()) {
        log("Unable to find property resource: " + r, Project.MSG_VERBOSE);
        return;
    }

    try {
        log("Loading " + src, Project.MSG_VERBOSE);
        Document document = parseResource(r);
        Element topElement = document.getDocumentElement();

        addedAttributes = new Hashtable();

        if (keepRoot) {
            addNodeRecursively(topElement, prefix, null);
        } else {
            processChildNodes(topElement);
        }
    } catch (SAXException e) {
        throw new BuildException("Failed to load " + src, e);
    } catch (ParserConfigurationException e) {
        throw new BuildException("Failed to load " + src, e);
    } catch (IOException e) {
        throw new BuildException("Failed to load " + src, e);
    }
}

private Document parseResource(Resource r) throws SAXException, ParserConfigurationException, IOException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);
    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());
    Document document;
    FileProvider fp = (FileProvider) src.as(FileProvider.class);
    if (fp != null) {
        document = builder.parse(fp.getFile());
    } else {
        document = builder.parse(src.getInputStream());
    }
    return document;
}

private void processChildNodes(Element topElement) {
    NodeList topChildren = topElement.getChildNodes();
    int numChildren = topChildren.getLength();
    for (int i = 0; i < numChildren; i++) {
        addNodeRecursively(topChildren.item(i), prefix, null);
    }
}