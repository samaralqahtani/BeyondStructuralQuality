public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = processNodeAttributes(node, prefix, container, addedPath);
    String nodeText = processNodeText(node, id, prefix, container);
    return (addedPath != null ? addedPath : id);
}

private String processNodeAttributes(Node node, String prefix, Object container, Object addedPath) {
    String id = null;
    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        id = getIdFromAttributes(nodeAttributes);
        processEachAttribute(nodeAttributes, prefix, container, id, addedPath);
    }
    return id;
}

private String getIdFromAttributes(NamedNodeMap nodeAttributes) {
    Node idNode = nodeAttributes.getNamedItem(ID);
    return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
}

private void processEachAttribute(NamedNodeMap nodeAttributes, String prefix, Object container, String id, Object addedPath) {
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        if (!semanticAttributes) {
            addNonSemanticAttribute(attributeNode, prefix);
        } else {
            processSemanticAttribute(attributeNode, prefix, container, id, addedPath);
        }
    }
}

private void addNonSemanticAttribute(Node attributeNode, String prefix) {
    String attributeName = getAttributeName(attributeNode);
    String attributeValue = getAttributeValue(attributeNode);
    addProperty(prefix + attributeName, attributeValue, null);
}

private void processSemanticAttribute(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = getContainingPath(container);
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
        processPathIdNode(container, attributeValue, addedPath);
    } else {
        addArbitraryAttribute(attributeNode, prefix, id);
    }
}

private Path getContainingPath(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private void processPathIdNode(Object container, String attributeValue, Object addedPath) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
}

private void addArbitraryAttribute(Node attributeNode, String prefix, String id) {
    String attributeName = getAttributeName(attributeNode);
    addProperty(prefix + attributeName, attributeValue, id);
}

private String processNodeText(Node node, String id, String prefix, Object container) {
    String nodeText = null;
    boolean emptyNode = false;
    boolean semanticEmptyOverride = checkSemanticEmptyOverride(node);
    if (node.getNodeType() == Node.TEXT_NODE) {
        nodeText = getAttributeValue(node);
    } else if (node.getNodeType() == Node.ELEMENT_NODE) {
        nodeText = processElementNode(node, semanticEmptyOverride);
    }
    if (nodeText != null) {
        addNodeTextProperty(nodeText, id, prefix, container, emptyNode);
    }
    return nodeText;
}

private boolean checkSemanticEmptyOverride(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE
            && semanticAttributes
            && node.hasAttributes()
            && (node.getAttributes().getNamedItem(VALUE) != null
            || node.getAttributes().getNamedItem(LOCATION) != null
            || node.getAttributes().getNamedItem(REF_ID) != null
            || node.getAttributes().getNamedItem(PATH) != null || node.getAttributes()
            .getNamedItem(PATHID) != null);
}

private String processElementNode(Node node, boolean semanticEmptyOverride) {
    String nodeText = null;
    boolean emptyNode = false;
    if (node.getChildNodes().getLength() == 1
            && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        nodeText = node.getFirstChild().getNodeValue();
        emptyNode = "".equals(nodeText) && !semanticEmptyOverride;
    } else if (node.getChildNodes().getLength() == 0
            && !semanticEmptyOverride) {
        nodeText = "";
        emptyNode = true;
    } else if (node.getChildNodes().getLength() == 1
            && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue())
            && !semanticEmptyOverride) {
        nodeText = "";
        emptyNode = true;
    }
    return nodeText;
}

private void addNodeTextProperty(String nodeText, String id, String prefix, Object container, boolean emptyNode) {
    if (semanticAttributes && id == null && container instanceof String) {
        id = (String) container;
    }
    if (nodeText.trim().length() != 0 || emptyNode) {
        addProperty(prefix, nodeText, id);
    }
}