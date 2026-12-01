public void execute() throws BuildException {
    Resource resource = getResource();

    if (resource == null) {
        throw new BuildException(
            "XmlProperty task requires a source resource");
    }

    log("Loading " + src, Project.MSG_VERBOSE);

    if (!resource.isExists()) {
        log("Unable to find property resource: " + resource,
            Project.MSG_VERBOSE);
        return;
    }

    try {
        Document document = parse(resource);
        addedAttributes = new Hashtable();
        addDocumentNodes(document.getDocumentElement());
    } catch (SAXException e) {
        throw new BuildException("Failed to load " + src,
                                 getSAXExceptionCause(e));
    } catch (ParserConfigurationException e) {
        throw new BuildException(e);
    } catch (IOException e) {
        throw new BuildException("Failed to load " + src, e);
    }
}

private Document parse(Resource resource)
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

private void addDocumentNodes(Element root) {
    if (keepRoot) {
        addNodeRecursively(root, prefix, null);
        return;
    }

    NodeList children = root.getChildNodes();
    for (int i = 0; i < children.getLength(); i++) {
        addNodeRecursively(children.item(i), prefix, null);
    }
}

private Exception getSAXExceptionCause(SAXException exception) {
    Exception cause = exception.getException();
    return cause == null ? exception : cause;
}