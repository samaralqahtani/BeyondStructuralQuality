private static class NodeResult {
    private String id;
    private Object addedPath;
}

private static class TextResult {
    private String text;
    private boolean empty;
}

public Object processNode(Node node, String prefix, Object container) {
    NodeResult result = processAttributes(node, prefix, container);
    TextResult textResult = getNodeText(node);

    if (textResult.text != null) {
        String id = result.id;

        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }

        if (textResult.text.trim().length() != 0 || textResult.empty) {
            addProperty(prefix, textResult.text, id);
        }
    }

    return result.addedPath != null ? result.addedPath : result.id;
}

private NodeResult processAttributes(Node node, String prefix,
                                     Object container) {
    NodeResult result = new NodeResult();

    if (!node.hasAttributes()) {
        return result;
    }

    NamedNodeMap attributes = node.getAttributes();
    result.id = getSemanticId(attributes);

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);

        if (semanticAttributes) {
            processSemanticAttribute(attribute, prefix, container, result);
        } else {
            addProperty(prefix + getAttributeName(attribute),
                        getAttributeValue(attribute), null);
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

private void processSemanticAttribute(Node attribute, String prefix,
                                      Object container, NodeResult result) {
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
        addProperty(prefix + getAttributeName(attribute), value, result.id);
    }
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

private TextResult getNodeText(Node node) {
    TextResult result = new TextResult();

    if (node.getNodeType() == Node.TEXT_NODE) {
        result.text = getAttributeValue(node);
        return result;
    }

    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return result;
    }

    boolean semanticOverride = hasSemanticEmptyOverride(node);
    NodeList children = node.getChildNodes();
    int childCount = children.getLength();

    if (childCount == 1
            && node.getFirstChild().getNodeType()
               == Node.CDATA_SECTION_NODE) {
        result.text = node.getFirstChild().getNodeValue();
        result.empty = "".equals(result.text) && !semanticOverride;
    } else if (childCount == 0 && !semanticOverride) {
        result.text = "";
        result.empty = true;
    } else if (childCount == 1
            && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue())
            && !semanticOverride) {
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
    return attributes.getNamedItem(VALUE) != null
        || attributes.getNamedItem(LOCATION) != null
        || attributes.getNamedItem(REF_ID) != null
        || attributes.getNamedItem(PATH) != null
        || attributes.getNamedItem(PATHID) != null;
}