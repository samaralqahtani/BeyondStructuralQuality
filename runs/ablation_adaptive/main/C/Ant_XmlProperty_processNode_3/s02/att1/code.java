public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = processNodeAttributes(node, prefix, container, addedPath);
    String nodeText = processNodeText(node, id, container);
    return (addedPath != null ? addedPath : id);
}

private String processNodeAttributes(Node node, String prefix, Object container, Object addedPath) {
    String id = null;
    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        Node idNode = nodeAttributes.getNamedItem(ID);
        id = semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
        for (int i = 0; i < nodeAttributes.getLength(); i++) {
            Node attributeNode = nodeAttributes.item(i);
            if (!semanticAttributes) {
                processNonSemanticAttribute(attributeNode, prefix);
            } else {
                addedPath = processSemanticAttribute(attributeNode, prefix, container, id, addedPath);
            }
        }
    }
    return id;
}

private void processNonSemanticAttribute(Node attributeNode, String prefix) {
    String attributeName = getAttributeName(attributeNode);
    String attributeValue = getAttributeValue(attributeNode);
    addProperty(prefix + attributeName, attributeValue, null);
}

private Object processSemanticAttribute(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = ((container != null) && (container instanceof Path)) ? (Path) container : null;
    if (nodeName.equals(ID)) {
        return addedPath;
    }
    if (containingPath != null && nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    } else if (nodeName.equals(PATHID)) {
        addedPath = processPathIdNode(attributeValue, container);
    } else {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, id);
    }
    return addedPath;
}

private Path processPathIdNode(String attributeValue, Object container) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
    return addedPath;
}

private String processNodeText(Node node, String id, Object container) {
    String nodeText = null;
    boolean emptyNode = false;
    boolean semanticEmptyOverride = checkSemanticEmptyOverride(node);
    if (node.getNodeType() == Node.TEXT_NODE) {
        nodeText = getAttributeValue(node);
    } else if (node.getNodeType() == Node.ELEMENT_NODE) {
        nodeText = processElementNode(node, semanticEmptyOverride);
        emptyNode = nodeText.isEmpty() && !semanticEmptyOverride;
    }
    if (nodeText != null) {
        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }
        if (!nodeText.trim().isEmpty() || emptyNode) {
            addProperty(prefix, nodeText, id);
        }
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
            || node.getAttributes().getNamedItem(PATH) != null
            || node.getAttributes().getNamedItem(PATHID) != null);
}

private String processElementNode(Node node, boolean semanticEmptyOverride) {
    String nodeText = null;
    if (node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        nodeText = node.getFirstChild().getNodeValue();
    } else if (node.getChildNodes().getLength() == 0 && !semanticEmptyOverride) {
        nodeText = "";
    } else if (node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue()) && !semanticEmptyOverride) {
        nodeText = "";
    }
    return nodeText;
}