public Object processNode(Node node, String prefix, Object container) {
    String id = getId(node);
    if (node.hasAttributes()) {
        processAttributes(node, prefix, container, id);
    }
    String nodeText = getNodeText(node, id, container);
    if (nodeText != null) {
        addProperty(prefix, nodeText, id);
    }
    return getReturnObject(node, id, container);
}

private String getId(Node node) {
    if (node.hasAttributes()) {
        Node idNode = node.getAttributes().getNamedItem(ID);
        return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
    }
    return null;
}

private void processAttributes(Node node, String prefix, Object container, String id) {
    NamedNodeMap nodeAttributes = node.getAttributes();
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        if (!semanticAttributes) {
            addProperty(prefix + getAttributeName(attributeNode), getAttributeValue(attributeNode), null);
        } else {
            processSemanticAttribute(attributeNode, prefix, container, id);
        }
    }
}

private void processSemanticAttribute(Node attributeNode, String prefix, Object container, String id) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = container instanceof Path ? (Path) container : null;

    if (nodeName.equals(ID)) {
        return;
    }
    if (containingPath != null && nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && (nodeName.equals(REF_ID) || nodeName.equals(LOCATION))) {
        processPathAttribute(nodeName, attributeValue, containingPath);
    } else if (nodeName.equals(PATHID)) {
        processPathIdAttribute(attributeValue, container);
    } else {
        addProperty(prefix + getAttributeName(attributeNode), attributeValue, id);
    }
}

private void processPathAttribute(String nodeName, String attributeValue, Path containingPath) {
    if (nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    }
}

private void processPathIdAttribute(String attributeValue, Object container) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path addedPath = new Path(getProject());
    getProject().addReference(attributeValue, addedPath);
}

private String getNodeText(Node node, String id, Object container) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    } else if (node.getNodeType() == Node.ELEMENT_NODE) {
        return getElementNodeText(node, id, container);
    }
    return null;
}

private String getElementNodeText(Node node, String id, Object container) {
    boolean semanticEmptyOverride = checkSemanticEmptyOverride(node);
    if (node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        return processCDataNode(node, semanticEmptyOverride);
    } else if (node.getChildNodes().getLength() == 0 && !semanticEmptyOverride) {
        return "";
    } else if (node.getChildNodes().getLength() == 1 && node.getFirstChild().getNodeType() == Node.TEXT_NODE
            && "".equals(node.getFirstChild().getNodeValue()) && !semanticEmptyOverride) {
        return "";
    }
    return null;
}

private boolean checkSemanticEmptyOverride(Node node) {
    return semanticAttributes && node.hasAttributes() && (node.getAttributes().getNamedItem(VALUE) != null
            || node.getAttributes().getNamedItem(LOCATION) != null
            || node.getAttributes().getNamedItem(REF_ID) != null
            || node.getAttributes().getNamedItem(PATH) != null
            || node.getAttributes().getNamedItem(PATHID) != null);
}

private String processCDataNode(Node node, boolean semanticEmptyOverride) {
    String nodeText = node.getFirstChild().getNodeValue();
    if ("".equals(nodeText) && !semanticEmptyOverride) {
        return "";
    }
    return nodeText;
}

private Object getReturnObject(Node node, String id, Object container) {
    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        Node pathIdNode = nodeAttributes.getNamedItem(PATHID);
        if (pathIdNode != null) {
            return getProject().getReference(pathIdNode.getNodeValue());
        }
    }
    return id;
}