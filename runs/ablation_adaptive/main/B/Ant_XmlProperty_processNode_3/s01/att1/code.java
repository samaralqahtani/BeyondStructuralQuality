public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = getNodeId(node);

    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        for (int i = 0; i < nodeAttributes.getLength(); i++) {
            Node attributeNode = nodeAttributes.item(i);
            processAttributeNode(attributeNode, prefix, container, id);
        }
    }

    String nodeText = getNodeText(node);
    if (nodeText != null) {
        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }
        if (nodeText.trim().length() != 0 || isEmptyNode(node)) {
            addProperty(prefix, nodeText, id);
        }
    }
    return (addedPath != null ? addedPath : id);
}

private String getNodeId(Node node) {
    if (node.hasAttributes()) {
        Node idNode = node.getAttributes().getNamedItem(ID);
        return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
    }
    return null;
}

private void processAttributeNode(Node attributeNode, String prefix, Object container, String id) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
    } else {
        processSemanticAttributeNode(attributeNode, prefix, container, id);
    }
}

private void processSemanticAttributeNode(Node attributeNode, String prefix, Object container, String id) {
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
        processPathIdNode(attributeValue, container);
    } else {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, id);
    }
}

private Path getContainingPath(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private void processPathIdNode(String attributeValue, Object container) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
}

private String getNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    } else if (node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 1
            && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        return node.getFirstChild().getNodeValue();
    } else if (isEmptyNode(node)) {
        return "";
    }
    return null;
}

private boolean isEmptyNode(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 0
            && !isSemanticEmptyOverride(node) || node.getNodeType() == Node.ELEMENT_NODE
            && node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue()) && !isSemanticEmptyOverride(node);
}

private boolean isSemanticEmptyOverride(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE && semanticAttributes && node.hasAttributes()
            && (node.getAttributes().getNamedItem(VALUE) != null || node.getAttributes().getNamedItem(LOCATION) != null
                    || node.getAttributes().getNamedItem(REF_ID) != null
                    || node.getAttributes().getNamedItem(PATH) != null
                    || node.getAttributes().getNamedItem(PATHID) != null);
}