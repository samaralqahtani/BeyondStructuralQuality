public void execute() throws BuildException {
    Resource resource = getResource();

    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }

    log("Loading " + src, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource,
            Project.MSG_VERBOSE);
        return;
    }

    try {
        processDocument(loadDocument(resource));
    } catch (SAXException e) {
        throw new BuildException("Failed to load " + src,
                                 getNestedException(e));
    } catch (ParserConfigurationException e) {
        throw new BuildException(e);
    } catch (IOException e) {
        throw new BuildException("Failed to load " + src, e);
    }
}

private Document loadDocument(Resource resource)
        throws ParserConfigurationException, SAXException, IOException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setValidating(validate);
    factory.setNamespaceAware(false);

    DocumentBuilder builder = factory.newDocumentBuilder();
    builder.setEntityResolver(getEntityResolver());

    FileProvider fileProvider =
        (FileProvider) resource.as(FileProvider.class);

    if (fileProvider != null) {
        return builder.parse(fileProvider.getFile());
    }
    return builder.parse(resource.getInputStream());
}

private void processDocument(Document document) {
    Element root = document.getDocumentElement();

    // Properties added by this task may override one another, but they must
    // not override properties created elsewhere.
    addedAttributes = new Hashtable();

    if (keepRoot) {
        addNodeRecursively(root, prefix, null);
    } else {
        processChildren(root);
    }
}

private void processChildren(Node parent) {
    NodeList children = parent.getChildNodes();
    int childCount = children.getLength();

    for (int i = 0; i < childCount; i++) {
        addNodeRecursively(children.item(i), prefix, null);
    }
}

private Exception getNestedException(SAXException exception) {
    Exception nestedException = exception.getException();
    return nestedException == null ? exception : nestedException;
}