public Object processNode(Node node, String prefix, Object container) {
    String id = getSemanticId(node);
    Object addedPath = processAttributes(node, prefix, container, id);
    NodeText nodeText = getNodeText(node);

    if (nodeText.value != null) {
        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }
        if (nodeText.value.trim().length() != 0 || nodeText.empty) {
            addProperty(prefix, nodeText.value, id);
        }
    }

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

    Object addedPath = null;
    NamedNodeMap attributes = node.getAttributes();

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);

        if (!semanticAttributes) {
            addOrdinaryAttribute(attribute, prefix, null);
        } else {
            Object path = processSemanticAttribute(
                attribute, prefix, container, id);
            if (path != null) {
                addedPath = path;
            }
        }
    }

    return addedPath;
}

private void addOrdinaryAttribute(Node attribute, String prefix, String id) {
    addProperty(prefix + getAttributeName(attribute),
                getAttributeValue(attribute), id);
}

private Object processSemanticAttribute(Node attribute, String prefix,
                                        Object container, String id) {
    String name = attribute.getNodeName();
    String value = getAttributeValue(attribute);

    if (name.equals(ID)) {
        return null;
    }

    if (container instanceof Path) {
        Path containingPath = (Path) container;

        if (name.equals(PATH) || name.equals(REF_ID)) {
            containingPath.setPath(value);
            return null;
        }

        if (name.equals(LOCATION)) {
            containingPath.setLocation(resolveFile(value));
            return null;
        }
    }

    if (name.equals(PATHID)) {
        return createPath(value, container);
    }

    addOrdinaryAttribute(attribute, prefix, id);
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

private NodeText getNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return new NodeText(getAttributeValue(node), false);
    }

    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return NodeText.NONE;
    }

    boolean semanticOverride = hasSemanticEmptyOverride(node);
    NodeList children = node.getChildNodes();
    int childCount = children.getLength();

    if (childCount == 1
            && node.getFirstChild().getNodeType()
                == Node.CDATA_SECTION_NODE) {
        String value = node.getFirstChild().getNodeValue();
        return new NodeText(
            value, "".equals(value) && !semanticOverride);
    }

    if (!semanticOverride && childCount == 0) {
        return new NodeText("", true);
    }

    if (!semanticOverride && childCount == 1
            && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue())) {
        return new NodeText("", true);
    }

    return NodeText.NONE;
}

private boolean hasSemanticEmptyOverride(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return false;
    }

    NamedNodeMap attributes = node.getAttributes();
    return attributes.getNamedItem(VALUE) != null
        || attributes.getNamedItem(LOCATION) != null
        || attributes.getNamedItem(REF_ID) != null
        || attributes.getNamedItem(PATH) != null
        || attributes.getNamedItem(PATHID) != null;
}

private static final class NodeText {
    private static final NodeText NONE = new NodeText(null, false);

    private final String value;
    private final boolean empty;

    private NodeText(String value, boolean empty) {
        this.value = value;
        this.empty = empty;
    }
}