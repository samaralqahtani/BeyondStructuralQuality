public Object processNode(Node node, String prefix, Object container) {
    AttributeResult attributes = processAttributes(node, prefix, container);
    TextResult text = extractText(node);

    if (text.value != null && (text.hasNonWhitespaceContent() || text.emptyNode)) {
        String id = attributes.id;

        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }

        addProperty(prefix, text.value, id);
    }

    return attributes.addedPath != null
            ? attributes.addedPath
            : attributes.id;
}

private AttributeResult processAttributes(
        Node node, String prefix, Object container) {
    if (!node.hasAttributes()) {
        return new AttributeResult(null, null);
    }

    NamedNodeMap attributes = node.getAttributes();
    String id = getSemanticId(attributes);
    Path addedPath = null;

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);

        if (!semanticAttributes) {
            addStandardAttribute(prefix, attribute);
            continue;
        }

        Path path = processSemanticAttribute(
                attribute, prefix, container, id);

        if (path != null) {
            addedPath = path;
        }
    }

    return new AttributeResult(id, addedPath);
}

private String getSemanticId(NamedNodeMap attributes) {
    if (!semanticAttributes) {
        return null;
    }

    Node idAttribute = attributes.getNamedItem(ID);
    return idAttribute == null ? null : idAttribute.getNodeValue();
}

private void addStandardAttribute(String prefix, Node attribute) {
    addProperty(
            prefix + getAttributeName(attribute),
            getAttributeValue(attribute),
            null);
}

private Path processSemanticAttribute(
        Node attribute, String prefix, Object container, String id) {
    String name = attribute.getNodeName();
    String value = getAttributeValue(attribute);

    if (ID.equals(name)) {
        return null;
    }

    Path containingPath = container instanceof Path
            ? (Path) container
            : null;

    if (containingPath != null && PATH.equals(name)) {
        containingPath.setPath(value);
    } else if (containingPath != null && REF_ID.equals(name)) {
        containingPath.setPath(value);
    } else if (containingPath != null && LOCATION.equals(name)) {
        containingPath.setLocation(resolveFile(value));
    } else if (PATHID.equals(name)) {
        return createPath(value, container);
    } else {
        addProperty(prefix + getAttributeName(attribute), value, id);
    }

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

private TextResult extractText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return new TextResult(getAttributeValue(node), false);
    }

    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return TextResult.NONE;
    }

    boolean semanticEmptyOverride = hasSemanticValueAttribute(node);
    int childCount = node.getChildNodes().getLength();

    if (childCount == 1
            && node.getFirstChild().getNodeType()
                    == Node.CDATA_SECTION_NODE) {
        String value = node.getFirstChild().getNodeValue();
        boolean empty = "".equals(value) && !semanticEmptyOverride;
        return new TextResult(value, empty);
    }

    if (childCount == 0 && !semanticEmptyOverride) {
        return new TextResult("", true);
    }

    if (childCount == 1
            && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue())
            && !semanticEmptyOverride) {
        return new TextResult("", true);
    }

    return TextResult.NONE;
}

private boolean hasSemanticValueAttribute(Node node) {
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

private static final class AttributeResult {
    private final String id;
    private final Path addedPath;

    private AttributeResult(String id, Path addedPath) {
        this.id = id;
        this.addedPath = addedPath;
    }
}

private static final class TextResult {
    private static final TextResult NONE = new TextResult(null, false);

    private final String value;
    private final boolean emptyNode;

    private TextResult(String value, boolean emptyNode) {
        this.value = value;
        this.emptyNode = emptyNode;
    }

    private boolean hasNonWhitespaceContent() {
        return value.trim().length() != 0;
    }
}