public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = extractId(node);

    if (node.hasAttributes()) {
        addedPath = processAttributes(node, prefix, container, id);
    }

    String nodeText = extractNodeText(node);
    boolean emptyNode = isEmptyNode(node, nodeText);

    if (nodeText != null) {
        id = updateIdForTextNode(container, id);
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
        return addedPath; // ID already processed
    }

    if (container instanceof Path) {
        Path containingPath = (Path) container;
        if (nodeName.equals(PATH)) {
            containingPath.setPath(attributeValue);
        } else if (nodeName.equals(REF_ID)) {
            containingPath.setPath(attributeValue);
        } else if (nodeName.equals(LOCATION)) {
            containingPath.setLocation(resolveFile(attributeValue));
        }
    } else if (nodeName.equals(PATHID)) {
        if (container != null) {
            throw new BuildException("XmlProperty does not support nested paths");
        }
        addedPath = new Path(getProject());
        getProject().addReference(attributeValue, addedPath);
    } else {
        addProperty(prefix + getAttributeName(attributeNode), attributeValue, id);
    }

    return addedPath;
}

private String extractNodeText(Node node) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    }

    if (node.getNodeType() == Node.ELEMENT_NODE) {
        if (node.getChildNodes().getLength() == 1) {
            Node child = node.getFirstChild();
            if (child.getNodeType() == Node.CDATA_SECTION_NODE) {
                return child.getNodeValue();
            } else if (child.getNodeType() == Node.TEXT_NODE) {
                return child.getNodeValue();
            }
        } else if (node.getChildNodes().getLength() == 0) {
            return "";
        }
    }

    return null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    if (nodeText == null || nodeText.trim().length() > 0) {
        return false;
    }

    if (semanticAttributes && node.hasAttributes()) {
        NamedNodeMap attributes = node.getAttributes();
        return attributes.getNamedItem(VALUE) == null &&
               attributes.getNamedItem(LOCATION) == null &&
               attributes.getNamedItem(REF_ID) == null &&
               attributes.getNamedItem(PATH) == null &&
               attributes.getNamedItem(PATHID) == null;
    }

    return true;
}

private String updateIdForTextNode(Object container, String id) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}

private boolean shouldAddProperty(String nodeText, boolean emptyNode) {
    return nodeText.trim().length() != 0 || emptyNode;
}