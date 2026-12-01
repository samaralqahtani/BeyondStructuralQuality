public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = extractId(node);

    if (node.hasAttributes()) {
        processAttributes(node, prefix, container, id);
    }

    String nodeText = extractNodeText(node);
    boolean emptyNode = isEmptyNode(node, nodeText);

    if (nodeText != null) {
        id = resolveIdForTextNode(container, id);
        if (shouldAddProperty(nodeText, emptyNode)) {
            addProperty(prefix, nodeText, id);
        }
    }

    return addedPath != null ? addedPath : id;
}

private String extractId(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return null;
    }
    Node idNode = node.getAttributes().getNamedItem(ID);
    return idNode != null ? idNode.getNodeValue() : null;
}

private void processAttributes(Node node, String prefix, Object container, String id) {
    NamedNodeMap nodeAttributes = node.getAttributes();

    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        String nodeName = attributeNode.getNodeName();
        String attributeValue = getAttributeValue(attributeNode);

        if (!semanticAttributes) {
            addProperty(prefix + getAttributeName(attributeNode), attributeValue, null);
        } else {
            processSemanticAttribute(nodeName, attributeValue, container, prefix, id);
        }
    }
}

private void processSemanticAttribute(String nodeName, String attributeValue, Object container, String prefix, String id) {
    Path containingPath = container instanceof Path ? (Path) container : null;

    switch (nodeName) {
        case ID:
            // ID is already processed.
            break;
        case PATH:
            if (containingPath != null) containingPath.setPath(attributeValue);
            break;
        case REF_ID:
            if (containingPath != null) containingPath.setPath(attributeValue);
            break;
        case LOCATION:
            if (containingPath != null) containingPath.setLocation(resolveFile(attributeValue));
            break;
        case PATHID:
            if (container != null) throw new BuildException("XmlProperty does not support nested paths");
            addedPath = new Path(getProject());
            getProject().addReference(attributeValue, addedPath);
            break;
        default:
            addProperty(prefix + getAttributeName(attributeNode), attributeValue, id);
            break;
    }
}

private String extractNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    }
    if (node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 1) {
        Node child = node.getFirstChild();
        if (child.getNodeType() == Node.CDATA_SECTION_NODE || child.getNodeType() == Node.TEXT_NODE) {
            return child.getNodeValue();
        }
    }
    return node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 0 ? "" : null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    if (nodeText == null || semanticAttributes && hasSemanticAttributes(node)) {
        return false;
    }
    return "".equals(nodeText);
}

private boolean hasSemanticAttributes(Node node) {
    NamedNodeMap attributes = node.getAttributes();
    return attributes.getNamedItem(VALUE) != null ||
           attributes.getNamedItem(LOCATION) != null ||
           attributes.getNamedItem(REF_ID) != null ||
           attributes.getNamedItem(PATH) != null ||
           attributes.getNamedItem(PATHID) != null;
}

private String resolveIdForTextNode(Object container, String id) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}

private boolean shouldAddProperty(String nodeText, boolean emptyNode) {
    return nodeText.trim().length() != 0 || emptyNode;
}