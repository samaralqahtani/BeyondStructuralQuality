public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = extractIdAttribute(node);

    if (node.hasAttributes()) {
        processAttributes(node, prefix, container, id);
    }

    String nodeText = extractNodeText(node);
    boolean emptyNode = isEmptyNode(node, nodeText);

    if (nodeText != null) {
        id = updateIdForSemanticAttributes(container, id);
        if (nodeText.trim().length() != 0 || emptyNode) {
            addProperty(prefix, nodeText, id);
        }
    }

    return addedPath != null ? addedPath : id;
}

private String extractIdAttribute(Node node) {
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
        processSingleAttribute(attributeNode, prefix, container, id);
    }
}

private void processSingleAttribute(Node attributeNode, String prefix, Object container, String id) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);

    if (!semanticAttributes) {
        addProperty(prefix + getAttributeName(attributeNode), attributeValue, null);
        return;
    }

    if (isSpecialAttribute(nodeName, container, attributeValue)) {
        return;
    }

    addProperty(prefix + getAttributeName(attributeNode), attributeValue, id);
}

private boolean isSpecialAttribute(String nodeName, Object container, String attributeValue) {
    if (nodeName.equals(ID)) {
        return true;
    }

    if (container instanceof Path) {
        Path containingPath = (Path) container;
        switch (nodeName) {
            case PATH:
                containingPath.setPath(attributeValue);
                return true;
            case REF_ID:
                containingPath.setPath(attributeValue);
                return true;
            case LOCATION:
                containingPath.setLocation(resolveFile(attributeValue));
                return true;
        }
    }

    if (nodeName.equals(PATHID)) {
        handlePathId(attributeValue);
        return true;
    }

    return false;
}

private void handlePathId(String attributeValue) {
    if (addedPath != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
}

private String extractNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    }

    if (node.getNodeType() == Node.ELEMENT_NODE) {
        if (node.getChildNodes().getLength() == 1) {
            Node child = node.getFirstChild();
            if (child.getNodeType() == Node.CDATA_SECTION_NODE || child.getNodeType() == Node.TEXT_NODE) {
                return child.getNodeValue();
            }
        }
    }

    return null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    if (nodeText == null) {
        return false;
    }

    if (node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 0) {
        return true;
    }

    return "".equals(nodeText.trim());
}

private String updateIdForSemanticAttributes(Object container, String id) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}