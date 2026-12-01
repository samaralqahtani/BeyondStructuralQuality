public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = processNodeAttributes(node, prefix, container, addedPath);
    processNodeText(node, prefix, id, container);
    return (addedPath != null ? addedPath : id);
}

private String processNodeAttributes(Node node, String prefix, Object container, Object addedPath) {
    String id = null;
    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        id = processIdAttribute(nodeAttributes);
        processOtherAttributes(nodeAttributes, prefix, container, id, addedPath);
    }
    return id;
}

private String processIdAttribute(NamedNodeMap nodeAttributes) {
    Node idNode = nodeAttributes.getNamedItem(ID);
    return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
}

private void processOtherAttributes(NamedNodeMap nodeAttributes, String prefix, Object container, String id, Object addedPath) {
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        if (!semanticAttributes) {
            processNonSemanticAttribute(attributeNode, prefix);
        } else {
            processSemanticAttribute(attributeNode, prefix, container, id, addedPath);
        }
    }
}

private void processNonSemanticAttribute(Node attributeNode, String prefix) {
    String attributeName = getAttributeName(attributeNode);
    String attributeValue = getAttributeValue(attributeNode);
    addProperty(prefix + attributeName, attributeValue, null);
}

private void processSemanticAttribute(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = getContainingPath(container);
    processSpecialAttribute(nodeName, attributeValue, containingPath, prefix, attributeNode, id, addedPath);
}

private Path getContainingPath(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private void processSpecialAttribute(String nodeName, String attributeValue, Path containingPath, String prefix, Node attributeNode, String id, Object addedPath) {
    if (nodeName.equals(ID)) {
        return;
    }
    if (containingPath != null && nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    } else if (nodeName.equals(PATHID)) {
        processPathIdAttribute(attributeValue, addedPath);
    } else {
        processArbitraryAttribute(attributeNode, prefix, id);
    }
}

private void processPathIdAttribute(String attributeValue, Object addedPath) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
}

private void processArbitraryAttribute(Node attributeNode, String prefix, String id) {
    String attributeName = getAttributeName(attributeNode);
    addProperty(prefix + attributeName, attributeValue, id);
}

private void processNodeText(Node node, String prefix, String id, Object container) {
    String nodeText = getNodeText(node);
    if (nodeText != null) {
        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }
        if (nodeText.trim().length() != 0 || isEmptyNode(node)) {
            addProperty(prefix, nodeText, id);
        }
    }
}

private String getNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    } else if (isCDataNode(node)) {
        return node.getFirstChild().getNodeValue();
    } else if (isEmptyElementNode(node)) {
        return "";
    } else if (isEmptyTextNode(node)) {
        return "";
    }
    return null;
}

private boolean isCDataNode(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE;
}

private boolean isEmptyElementNode(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 0 && !isSemanticEmptyOverride(node);
}

private boolean isEmptyTextNode(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.TEXT_NODE && "".equals(node.getFirstChild().getNodeValue()) && !isSemanticEmptyOverride(node);
}

private boolean isSemanticEmptyOverride(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE && semanticAttributes && node.hasAttributes() && (node.getAttributes().getNamedItem(VALUE) != null || node.getAttributes().getNamedItem(LOCATION) != null || node.getAttributes().getNamedItem(REF_ID) != null || node.getAttributes().getNamedItem(PATH) != null || node.getAttributes().getNamedItem(PATHID) != null);
}

private boolean isEmptyNode(Node node) {
    return "".equals(nodeText) && !isSemanticEmptyOverride(node);
}