public Object processNode(Node node, String prefix, Object container) {
    String id = getSemanticId(node);
    Object addedPath = processAttributes(node, prefix, container, id);

    addTextProperty(node, prefix, container, id);

    return addedPath != null ? addedPath : id;
}

private String getSemanticId(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return null;
    }

    Node idNode = node.getAttributes().getNamedItem(ID);
    return idNode == null ? null : idNode.getNodeValue();
}

private Object processAttributes(Node node, String prefix,
                                 Object container, String id) {
    if (!node.hasAttributes()) {
        return null;
    }

    NamedNodeMap attributes = node.getAttributes();
    Object addedPath = null;

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);

        if (semanticAttributes) {
            Object path = processSemanticAttribute(
                attribute, prefix, container, id);
            if (path != null) {
                addedPath = path;
            }
        } else {
            addRegularAttribute(attribute, prefix, null);
        }
    }

    return addedPath;
}

private void addRegularAttribute(Node attribute, String prefix, String id) {
    String attributeName = getAttributeName(attribute);
    String attributeValue = getAttributeValue(attribute);
    addProperty(prefix + attributeName, attributeValue, id);
}

private Object processSemanticAttribute(Node attribute, String prefix,
                                        Object container, String id) {
    String name = attribute.getNodeName();
    String value = getAttributeValue(attribute);

    if (ID.equals(name)) {
        return null;
    }

    if (container instanceof Path) {
        if (PATH.equals(name) || REF_ID.equals(name)) {
            ((Path) container).setPath(value);
            return null;
        }

        if (LOCATION.equals(name)) {
            ((Path) container).setLocation(resolveFile(value));
            return null;
        }
    }

    if (PATHID.equals(name)) {
        return createPath(value, container);
    }

    addRegularAttribute(attribute, prefix, id);
    return null;
}

private Path createPath(String referenceId, Object container) {
    if (container != null) {
        throw new BuildException(
            "XmlProperty does not support nested paths");
    }

    Path path = new Path(getProject());
    getProject().addReference(referenceId, path);
    return path;
}

private void addTextProperty(Node node, String prefix,
                             Object container, String id) {
    boolean semanticEmptyOverride = hasSemanticEmptyOverride(node);
    String nodeText = getNodeText(node, semanticEmptyOverride);

    if (nodeText == null) {
        return;
    }

    if (semanticAttributes && id == null && container instanceof String) {
        id = (String) container;
    }

    if (nodeText.trim().length() != 0
            || isEmptyNode(node, semanticEmptyOverride)) {
        addProperty(prefix, nodeText, id);
    }
}

private boolean hasSemanticEmptyOverride(Node node) {
    if (!semanticAttributes
            || node.getNodeType() != Node.ELEMENT_NODE
            || !node.hasAttributes()) {
        return false;
    }

    NamedNodeMap attributes = node.getAttributes();
    return attributes.getNamedItem(VALUE) != null
        || attributes.getNamedItem(LOCATION) != null
        || attributes.getNamedItem(REF_ID) != null
        || attributes.getNamedItem(PATH) != null
        || attributes.getNamedItem(PATHID) != null;
}

private String getNodeText(Node node, boolean semanticEmptyOverride) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    }

    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return null;
    }

    NodeList children = node.getChildNodes();
    int childCount = children.getLength();

    if (childCount == 1
            && node.getFirstChild().getNodeType()
                    == Node.CDATA_SECTION_NODE) {
        return node.getFirstChild().getNodeValue();
    }

    if (!semanticEmptyOverride && childCount == 0) {
        return "";
    }

    if (!semanticEmptyOverride
            && childCount == 1
            && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue())) {
        return "";
    }

    return null;
}

private boolean isEmptyNode(Node node, boolean semanticEmptyOverride) {
    if (semanticEmptyOverride
            || node.getNodeType() != Node.ELEMENT_NODE) {
        return false;
    }

    NodeList children = node.getChildNodes();
    int childCount = children.getLength();

    if (childCount == 0) {
        return true;
    }

    if (childCount != 1) {
        return false;
    }

    Node child = node.getFirstChild();
    int childType = child.getNodeType();

    return (childType == Node.CDATA_SECTION_NODE
            || childType == Node.TEXT_NODE)
        && "".equals(child.getNodeValue());
}