public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = extractIdAttribute(node);
    
    if (node.hasAttributes()) {
        processAttributes(node, prefix, container, id);
    }
    
    String nodeText = extractNodeText(node, container);
    boolean isEmptyNode = is_empty_node(node, container);
    
    if (nodeText != null) {
        String effectiveId = determineEffectiveId(semanticAttributes, id, container);
        if (shouldAddProperty(nodeText, isEmptyNode)) {
            addProperty(prefix, nodeText, effectiveId);
        }
    }
    
    return (addedPath != null ? addedPath : id);
}

private String extractIdAttribute(Node node) {
    if (!node.hasAttributes()) {
        return null;
    }
    
    Node idNode = node.getAttributes().getNamedItem(ID);
    return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
}

private void processAttributes(Node node, String prefix, Object container, String id) {
    NamedNodeMap nodeAttributes = node.getAttributes();
    
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        
        if (!semanticAttributes) {
            handleNonSemanticAttribute(prefix, attributeNode);
        } else {
            handleSemanticAttribute(attributeNode, container, prefix, id);
        }
    }
}

private void handleNonSemanticAttribute(String prefix, Node attributeNode) {
    String attributeName = getAttributeName(attributeNode);
    String attributeValue = getAttributeValue(attributeNode);
    addProperty(prefix + attributeName, attributeValue, null);
}

private void handleSemanticAttribute(Node attributeNode, Object container, 
                                   String prefix, String id) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    
    if (nodeName.equals(ID)) {
        return; // Already handled
    }
    
    if (container instanceof Path) {
        handlePathContainerAttribute((Path) container, nodeName, attributeValue);
    } else if (nodeName.equals(PATHID)) {
        handlePathIdAttribute(container, attributeValue);
    } else {
        handleGenericAttribute(prefix, attributeNode, id);
    }
}

private void handlePathContainerAttribute(Path containingPath, String nodeName, 
                                        String attributeValue) {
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

private void handlePathIdAttribute(Object container, String attributeValue) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path newPath = new Path(getProject());
    getProject().addReference(attributeValue, newPath);
}

private void handleGenericAttribute(String prefix, Node attributeNode, String id) {
    String attributeName = getAttributeName(attributeNode);
    String attributeValue = getAttributeValue(attributeNode);
    addProperty(prefix + attributeName, attributeValue, id);
}

private String extractNodeText(Node node, Object container) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    }
    
    if (node.getNodeType() == Node.ELEMENT_NODE) {
        return extractElementNodeText(node, container);
    }
    
    return null;
}

private String extractElementNodeText(Node node, Object container) {
    boolean semanticEmptyOverride = hasSemanticAttributes(node);
    
    if (node.getChildNodes().getLength() == 1) {
        Node firstChild = node.getFirstChild();
        if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
            return firstChild.getNodeValue();
        }
        if (firstChild.getNodeType() == Node.TEXT_NODE && 
            "".equals(firstChild.getNodeValue()) && !semanticEmptyOverride) {
            return "";
        }
    }
    
    if (node.getChildNodes().getLength() == 0 && !semanticEmptyOverride) {
        return "";
    }
    
    return null;
}

private boolean hasSemanticAttributes(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return false;
    }
    
    NamedNodeMap attrs = node.getAttributes();
    return attrs.getNamedItem(VALUE) != null ||
           attrs.getNamedItem(LOCATION) != null ||
           attrs.getNamedItem(REF_ID) != null ||
           attrs.getNamedItem(PATH) != null ||
           attrs.getNamedItem(PATHID) != null;
}

private boolean is_empty_node(Node node, Object container) {
    boolean semanticEmptyOverride = hasSemanticAttributes(node);
    
    if (node.getNodeType() == Node.ELEMENT_NODE &&
        node.getFirstChild() != null &&
        node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        return "".equals(node.getFirstChild().getNodeValue()) && !semanticEmptyOverride;
    }
    
    if (node.getNodeType() == Node.ELEMENT_NODE &&
        node.getChildNodes().getLength() == 0) {
        return !semanticEmptyOverride;
    }
    
    if (node.getNodeType() == Node.ELEMENT_NODE &&
        node.getChildNodes().getLength() == 1 &&
        node.getFirstChild().getNodeType() == Node.TEXT_NODE &&
        "".equals(node.getFirstChild().getNodeValue())) {
        return !semanticEmptyOverride;
    }
    
    return false;
}

private String determineEffectiveId(boolean semanticAttributes, String id, Object container) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}

private boolean shouldAddProperty(String nodeText, boolean isEmptyNode) {
    return nodeText.trim().length() != 0 || isEmptyNode;
}