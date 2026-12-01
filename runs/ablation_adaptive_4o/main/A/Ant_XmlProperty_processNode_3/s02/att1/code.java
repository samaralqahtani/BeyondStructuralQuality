public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = extractIdAttribute(node);

    if (node.hasAttributes()) {
        processAttributes(node, prefix, container, id);
    }

    String nodeText = extractNodeText(node);
    boolean emptyNode = isEmptyNode(node, nodeText);

    if (nodeText != null) {
        id = updateIdIfNecessary(container, id);
        if (shouldAddProperty(nodeText, emptyNode)) {
            addProperty(prefix, nodeText, id);
        }
    }

    return addedPath != null ? addedPath : id;
}

private String extractIdAttribute(Node node) {
    if (!node.hasAttributes()) return null;

    Node idNode = node.getAttributes().getNamedItem(ID);
    return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
}

private void processAttributes(Node node, String prefix, Object container, String id) {
    NamedNodeMap attributes = node.getAttributes();

    for (int i = 0; i < attributes.getLength(); i++) {
        Node attributeNode = attributes.item(i);
        String nodeName = attributeNode.getNodeName();
        String attributeValue = getAttributeValue(attributeNode);

        if (!semanticAttributes) {
            addProperty(prefix + getAttributeName(attributeNode), attributeValue, null);
        } else {
            handleSemanticAttributes(nodeName, attributeValue, container, prefix, id, attributeNode);
        }
    }
}

private void handleSemanticAttributes(String nodeName, String attributeValue, Object container, String prefix, String id, Node attributeNode) {
    if (nodeName.equals(ID)) return;

    if (container instanceof Path) {
        Path containingPath = (Path) container;
        handlePathAttributes(nodeName, attributeValue, containingPath);
    } else if (nodeName.equals(PATHID)) {
        handlePathIdAttribute(attributeValue);
    } else {
        addProperty(prefix + getAttributeName(attributeNode), attributeValue, id);
    }
}

private void handlePathAttributes(String nodeName, String attributeValue, Path containingPath) {
    switch (nodeName) {
        case PATH:
        case REF_ID:
            containingPath.setPath(attributeValue);
            break;
        case LOCATION:
            containingPath.setLocation(resolveFile(attributeValue));
            break;
    }
}

private void handlePathIdAttribute(String attributeValue) {
    if (container != null) {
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
            Node firstChild = node.getFirstChild();
            if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
                return firstChild.getNodeValue();
            }
            if (firstChild.getNodeType() == Node.TEXT_NODE) {
                return firstChild.getNodeValue();
            }
        }
        if (node.getChildNodes().getLength() == 0) {
            return "";
        }
    }
    return null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    if (nodeText == null || nodeText.trim().isEmpty()) {
        return node.getNodeType() == Node.ELEMENT_NODE && node.getChildNodes().getLength() == 0;
    }
    return false;
}

private String updateIdIfNecessary(Object container, String id) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}

private boolean shouldAddProperty(String nodeText, boolean emptyNode) {
    return nodeText.trim().length() != 0 || emptyNode;
}