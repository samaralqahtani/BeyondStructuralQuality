public Object processNode(Node node, String prefix, Object container) {
    String id = extractIdAttribute(node);
    Object addedPath = null;

    if (node.hasAttributes()) {
        addedPath = processAttributes(node, prefix, container, id);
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

private Object processAttributes(Node node, String prefix, Object container, String id) {
    NamedNodeMap nodeAttributes = node.getAttributes();
    Object addedPath = null;

    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        String nodeName = attributeNode.getNodeName();
        String attributeValue = getAttributeValue(attributeNode);

        if (!semanticAttributes) {
            addProperty(prefix + getAttributeName(attributeNode), attributeValue, null);
        } else {
            addedPath = handleSemanticAttributes(nodeName, attributeValue, container, prefix, id, addedPath);
        }
    }

    return addedPath;
}

private Object handleSemanticAttributes(String nodeName, String attributeValue, Object container, String prefix, String id, Object addedPath) {
    if (nodeName.equals(ID)) {
        return addedPath; // ID is already processed
    }

    if (container instanceof Path) {
        handlePathAttributes(nodeName, attributeValue, (Path) container);
    } else if (nodeName.equals(PATHID)) {
        addedPath = handlePathIdAttribute(attributeValue, addedPath);
    } else {
        addProperty(prefix + getAttributeName(nodeName), attributeValue, id);
    }

    return addedPath;
}

private void handlePathAttributes(String nodeName, String attributeValue, Path containingPath) {
    if (nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    }
}

private Object handlePathIdAttribute(String attributeValue, Object addedPath) {
    if (addedPath != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path newPath = new Path(getProject());
    getProject().addReference(attributeValue, newPath);
    return newPath;
}

private String extractNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    }

    if (node.getNodeType() == Node.ELEMENT_NODE) {
        if (node.getChildNodes().getLength() == 1) {
            Node childNode = node.getFirstChild();
            if (childNode.getNodeType() == Node.CDATA_SECTION_NODE) {
                return childNode.getNodeValue();
            } else if (childNode.getNodeType() == Node.TEXT_NODE) {
                return childNode.getNodeValue();
            }
        }
    }

    return null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    if (nodeText == null) {
        return false;
    }

    if (node.getNodeType() == Node.ELEMENT_NODE) {
        boolean semanticEmptyOverride = hasSemanticAttributes(node);
        if (node.getChildNodes().getLength() == 0 && !semanticEmptyOverride) {
            return true;
        }
        if (node.getChildNodes().getLength() == 1 && "".equals(nodeText) && !semanticEmptyOverride) {
            return true;
        }
    }

    return false;
}

private boolean hasSemanticAttributes(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return false;
    }

    NamedNodeMap attributes = node.getAttributes();
    return attributes.getNamedItem(VALUE) != null ||
           attributes.getNamedItem(LOCATION) != null ||
           attributes.getNamedItem(REF_ID) != null ||
           attributes.getNamedItem(PATH) != null ||
           attributes.getNamedItem(PATHID) != null;
}

private String updateIdForSemanticAttributes(Object container, String id) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}