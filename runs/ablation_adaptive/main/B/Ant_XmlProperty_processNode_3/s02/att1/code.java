public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = processNodeAttributes(node, prefix, container, addedPath);

    String nodeText = processNodeText(node, id, container);
    if (nodeText != null) {
        addProperty(prefix, nodeText, id);
    }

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
            processAttributeNode(attributeNode, prefix, container, id, addedPath);
        }
    }
    return id;
}

private void processAttributeNode(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
    } else {
        processSemanticAttributeNode(attributeNode, prefix, container, id, addedPath);
    }
}

private void processSemanticAttributeNode(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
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
        if (container != null) {
            throw new BuildException("XmlProperty does not support nested paths");
        }
        addedPath = new Path(getProject());
        getProject().addReference(attributeValue, addedPath);
    } else {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, id);
    }
}

private String processNodeText(Node node, String id, Object container) {
    String nodeText = null;
    boolean emptyNode = false;
    boolean semanticEmptyOverride = false;

    if (node.getNodeType() == Node.ELEMENT_NODE && semanticAttributes && node.hasAttributes() && isSemanticEmptyOverride(node)) {
        semanticEmptyOverride = true;
    }

    if (node.getNodeType() == Node.TEXT_NODE) {
        nodeText = getAttributeValue(node);
    } else if (node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        nodeText = node.getFirstChild().getNodeValue();
        emptyNode = "".equals(nodeText) && !semanticEmptyOverride;
    } else if (node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 0 && !semanticEmptyOverride) {
        nodeText = "";
        emptyNode = true;
    } else if (node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.TEXT_NODE && "".equals(node.getFirstChild().getNodeValue()) && !semanticEmptyOverride) {
        nodeText = "";
        emptyNode = true;
    }

    if (semanticAttributes && id == null && container instanceof String) {
        id = (String) container;
    }

    if (nodeText != null && (nodeText.trim().length() != 0 || emptyNode)) {
        return nodeText;
    }

    return null;
}

private boolean isSemanticEmptyOverride(Node node) {
    return node.getAttributes().getNamedItem(VALUE) != null || node.getAttributes().getNamedItem(LOCATION) != null || node.getAttributes().getNamedItem(REF_ID) != null || node.getAttributes().getNamedItem(PATH) != null || node.getAttributes().getNamedItem(PATHID) != null;
}