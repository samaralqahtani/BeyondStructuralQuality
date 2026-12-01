private static class AttributeProcessingResult {
    private String id;
    private Path addedPath;
}

private static class NodeTextResult {
    private String text;
    private boolean empty;
}

public Object processNode(Node node, String prefix, Object container) {
    AttributeProcessingResult attributes =
        processAttributes(node, prefix, container);

    NodeTextResult nodeText = getNodeText(node);
    if (nodeText.text != null) {
        String id = getTextId(attributes.id, container);

        if (nodeText.text.trim().length() != 0 || nodeText.empty) {
            addProperty(prefix, nodeText.text, id);
        }
    }

    return attributes.addedPath != null
        ? attributes.addedPath
        : attributes.id;
}

private AttributeProcessingResult processAttributes(
        Node node, String prefix, Object container) {
    AttributeProcessingResult result = new AttributeProcessingResult();

    if (!node.hasAttributes()) {
        return result;
    }

    NamedNodeMap attributes = node.getAttributes();
    result.id = getSemanticId(attributes);

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);

        if (semanticAttributes) {
            processSemanticAttribute(
                attribute, prefix, container, result);
        } else {
            addRegularAttribute(attribute, prefix, null);
        }
    }

    return result;
}

private String getSemanticId(NamedNodeMap attributes) {
    if (!semanticAttributes) {
        return null;
    }

    Node idAttribute = attributes.getNamedItem(ID);
    return idAttribute == null ? null : idAttribute.getNodeValue();
}

private void processSemanticAttribute(
        Node attribute, String prefix, Object container,
        AttributeProcessingResult result) {
    String name = attribute.getNodeName();

    if (ID.equals(name)) {
        return;
    }

    String value = getAttributeValue(attribute);
    Path containingPath =
        container instanceof Path ? (Path) container : null;

    if (containingPath != null && PATH.equals(name)) {
        containingPath.setPath(value);
    } else if (containingPath != null && REF_ID.equals(name)) {
        containingPath.setPath(value);
    } else if (containingPath != null && LOCATION.equals(name)) {
        containingPath.setLocation(resolveFile(value));
    } else if (PATHID.equals(name)) {
        result.addedPath = createPath(value, container);
    } else {
        addRegularAttribute(attribute, prefix, result.id);
    }
}

private void addRegularAttribute(
        Node attribute, String prefix, String id) {
    String name = getAttributeName(attribute);
    String value = getAttributeValue(attribute);
    addProperty(prefix + name, value, id);
}

private Path createPath(String id, Object container) {
    if (container != null) {
        throw new BuildException(
            "XmlProperty does not support nested paths");
    }

    Path path = new Path(getProject());
    getProject().addReference(id, path);
    return path;
}

private NodeTextResult getNodeText(Node node) {
    NodeTextResult result = new NodeTextResult();

    if (node.getNodeType() == Node.TEXT_NODE) {
        result.text = getAttributeValue(node);
        return result;
    }

    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return result;
    }

    boolean semanticOverride = hasSemanticEmptyOverride(node);
    NodeList children = node.getChildNodes();

    if (isSingleCdataNode(children)) {
        result.text = node.getFirstChild().getNodeValue();
        result.empty = "".equals(result.text) && !semanticOverride;
    } else if (children.getLength() == 0 && !semanticOverride) {
        result.text = "";
        result.empty = true;
    } else if (isSingleEmptyTextNode(children) && !semanticOverride) {
        result.text = "";
        result.empty = true;
    }

    return result;
}

private boolean hasSemanticEmptyOverride(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return false;
    }

    NamedNodeMap attributes = node.getAttributes();
    return hasAttribute(attributes, VALUE)
        || hasAttribute(attributes, LOCATION)
        || hasAttribute(attributes, REF_ID)
        || hasAttribute(attributes, PATH)
        || hasAttribute(attributes, PATHID);
}

private boolean hasAttribute(NamedNodeMap attributes, String name) {
    return attributes.getNamedItem(name) != null;
}

private boolean isSingleCdataNode(NodeList children) {
    return children.getLength() == 1
        && children.item(0).getNodeType() == Node.CDATA_SECTION_NODE;
}

private boolean isSingleEmptyTextNode(NodeList children) {
    return children.getLength() == 1
        && children.item(0).getNodeType() == Node.TEXT_NODE
        && "".equals(children.item(0).getNodeValue());
}

private String getTextId(String id, Object container) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}