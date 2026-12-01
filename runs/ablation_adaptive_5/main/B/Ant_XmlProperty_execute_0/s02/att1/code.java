public void execute() throws BuildException {
    Resource resource = getResource();

    if (resource == null) {
        throw new BuildException("XmlProperty task requires a source resource");
    }

    log("Loading " + resource, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource,
            Project.MSG_VERBOSE);
        return;
    }

    try {
        Document document = parseResource(resource);
        addedAttributes = new Hashtable();
        addDocumentNodes(document.getDocumentElement());
    } catch (SAXException e) {
        throw new BuildException("Failed to load " + resource,
                                 getNestedException(e));
    } catch (ParserConfigurationException e) {
        throw new BuildException(e);
    } catch (IOException e) {
        throw new BuildException("Failed to load " + resource, e);
    }
}

private Document parseResource(Resource resource)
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

private void addDocumentNodes(Element rootElement) {
    if (keepRoot) {
        addNodeRecursively(rootElement, prefix, null);
        return;
    }

    NodeList children = rootElement.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
        addNodeRecursively(children.item(i), prefix, null);
    }
}

private Exception getNestedException(SAXException exception) {
    Exception nestedException = exception.getException();
    return nestedException == null ? exception : nestedException;
}