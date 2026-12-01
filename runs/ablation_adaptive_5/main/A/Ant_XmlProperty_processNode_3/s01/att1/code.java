public Object processNode(Node node, String prefix, Object container) {
    AttributeResult attributes = processAttributes(node, prefix, container);
    TextResult text = extractText(node, hasSemanticValue(node));

    if (text.value != null) {
        String id = attributes.id;

        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }

        if (!text.value.trim().isEmpty() || text.emptyNode) {
            addProperty(prefix, text.value, id);
        }
    }

    return attributes.addedPath != null
            ? attributes.addedPath
            : attributes.id;
}

private AttributeResult processAttributes(
        Node node, String prefix, Object container) {

    AttributeResult result = new AttributeResult();

    if (!node.hasAttributes()) {
        return result;
    }

    NamedNodeMap attributes = node.getAttributes();
    result.id = findSemanticId(attributes);

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attribute = attributes.item(i);

        if (semanticAttributes) {
            processSemanticAttribute(
                    attribute, prefix, container, result);
        } else {
            addRegularAttribute(attribute, prefix);
        }
    }

    return result;
}

private String findSemanticId(NamedNodeMap attributes) {
    if (!semanticAttributes) {
        return null;
    }

    Node idAttribute = attributes.getNamedItem(ID);
    return idAttribute == null ? null : idAttribute.getNodeValue();
}

private void addRegularAttribute(Node attribute, String prefix) {
    addProperty(
            prefix + getAttributeName(attribute),
            getAttributeValue(attribute),
            null);
}

private void processSemanticAttribute(
        Node attribute,
        String prefix,
        Object container,
        AttributeResult result) {

    String name = attribute.getNodeName();
    String value = getAttributeValue(attribute);

    if (ID.equals(name)) {
        return;
    }

    Path containingPath = container instanceof Path
            ? (Path) container
            : null;

    if (containingPath != null && PATH.equals(name)) {
        containingPath.setPath(value);
        return;
    }

    if (containingPath != null && REF_ID.equals(name)) {
        containingPath.setPath(value);
        return;
    }

    if (containingPath != null && LOCATION.equals(name)) {
        containingPath.setLocation(resolveFile(value));
        return;
    }

    if (PATHID.equals(name)) {
        result.addedPath = createReferencedPath(value, container);
        return;
    }

    addProperty(
            prefix + getAttributeName(attribute),
            value,
            result.id);
}

private Path createReferencedPath(String referenceId, Object container) {
    if (container != null) {
        throw new BuildException(
                "XmlProperty does not support nested paths");
    }

    Path path = new Path(getProject());
    getProject().addReference(referenceId, path);
    return path;
}

private boolean hasSemanticValue(Node node) {
    if (!semanticAttributes
            || node.getNodeType() != Node.ELEMENT_NODE
            || !node.hasAttributes()) {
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

private TextResult extractText(
        Node node, boolean semanticEmptyOverride) {

    if (node.getNodeType() == Node.TEXT_NODE) {
        return new TextResult(getAttributeValue(node), false);
    }

    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return TextResult.NONE;
    }

    int childCount = node.getChildNodes().getLength();

    if (childCount == 1
            && node.getFirstChild().getNodeType()
                    == Node.CDATA_SECTION_NODE) {
        String value = node.getFirstChild().getNodeValue();
        boolean empty = value.isEmpty() && !semanticEmptyOverride;
        return new TextResult(value, empty);
    }

    if (semanticEmptyOverride) {
        return TextResult.NONE;
    }

    if (childCount == 0) {
        return TextResult.EMPTY;
    }

    if (childCount == 1
            && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && node.getFirstChild().getNodeValue().isEmpty()) {
        return TextResult.EMPTY;
    }

    return TextResult.NONE;
}

private static final class AttributeResult {
    private String id;
    private Path addedPath;
}

private static final class TextResult {
    private static final TextResult NONE = new TextResult(null, false);
    private static final TextResult EMPTY = new TextResult("", true);

    private final String value;
    private final boolean emptyNode;

    private TextResult(String value, boolean emptyNode) {
        this.value = value;
        this.emptyNode = emptyNode;
    }
}