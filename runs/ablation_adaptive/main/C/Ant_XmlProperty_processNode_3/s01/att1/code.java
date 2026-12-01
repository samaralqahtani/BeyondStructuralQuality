public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = null;

    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        id = processNodeAttributes(node, prefix, container, nodeAttributes, id);
    }

    String nodeText = processNodeText(node);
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

private String processNodeAttributes(Node node, String prefix, Object container, NamedNodeMap nodeAttributes, String id) {
    Node idNode = nodeAttributes.getNamedItem(ID);
    id = semanticAttributes && idNode != null ? idNode.getNodeValue() : null;

    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        processAttributeNode(attributeNode, prefix, container, id);
    }
    return id;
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
    Path containingPath = ((container != null) && (container instanceof Path)) ? (Path) container : null;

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

private void processPathIdNode(String attributeValue, Object container) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
}

private String processNodeText(Node node) {
    String nodeText = null;
    if (node.getNodeType() == Node.TEXT_NODE) {
        nodeText = getAttributeValue(node);
    } else if (isElementNode(node)) {
        nodeText = processElementNode(node);
    }
    return nodeText;
}

private boolean isElementNode(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE;
}

private String processElementNode(Node node) {
    String nodeText = null;
    if (node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        nodeText = node.getFirstChild().getNodeValue();
    } else if (isEmptyNode(node)) {
        nodeText = "";
    }
    return nodeText;
}

private boolean isEmptyNode(Node node) {
    return node.getChildNodes().getLength() == 0 || (node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.TEXT_NODE && "".equals(node.getFirstChild().getNodeValue()));
}