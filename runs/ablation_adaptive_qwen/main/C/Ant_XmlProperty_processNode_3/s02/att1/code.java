public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = processNodeAttributes(node, prefix, container);
    
    String nodeId = getNodeSemanticId(node);
    
    String nodeText = extractNodeText(node, nodeId);
    boolean isEmptyNode = isNodeEmpty(node, nodeText);
    
    if (nodeText != null) {
        String effectiveId = determineEffectiveId(nodeId, container);
        if (shouldAddProperty(nodeText, isEmptyNode)) {
            addProperty(prefix, nodeText, effectiveId);
        }
    }
    
    return (addedPath != null ? addedPath : nodeId);
}

private Object processNodeAttributes(Node node, String prefix, Object container) {
    Object addedPath = null;
    String nodeId = null;

    if (!node.hasAttributes()) {
        return null;
    }

    NamedNodeMap nodeAttributes = node.getAttributes();
    nodeId = getNodeSemanticId(node);

    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        processAttribute(attributeNode, prefix, container, nodeId);
        
        if (isPathIdAttribute(attributeNode)) {
            addedPath = createAndRegisterPath(attributeNode);
        }
    }
    
    return addedPath;
}

private String getNodeSemanticId(Node node) {
    if (!node.hasAttributes() || !semanticAttributes) {
        return null;
    }
    
    Node idNode = node.getAttributes().getNamedItem(ID);
    return idNode != null ? idNode.getNodeValue() : null;
}

private void processAttribute(Node attributeNode, String prefix, Object container, String nodeId) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
        return;
    }

    String nodeName = attributeNode.getNodeName();
    if (nodeName.equals(ID)) {
        return; // ID is handled separately
    }

    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = getContainingPath(container);

    if (isPathAttributeInPathContainer(nodeName, containingPath)) {
        containingPath.setPath(attributeValue);
    } else if (isRefIdAttributeInPathContainer(nodeName, container)) {
        containingPath.setPath(attributeValue);
    } else if (isLocationAttributeInPathContainer(nodeName, container)) {
        containingPath.setLocation(resolveFile(attributeValue));
    } else if (!isPathIdAttribute(attributeNode)) {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, nodeId);
    }
}

private boolean isPathAttributeInPathContainer(String nodeName, Path containingPath) {
    return containingPath != null && nodeName.equals(PATH);
}

private boolean isRefIdAttributeInPathContainer(String nodeName, Object container) {
    return container instanceof Path && nodeName.equals(REF_ID);
}

private boolean isLocationAttributeInPathContainer(String nodeName, Object container) {
    return container instanceof Path && nodeName.equals(LOCATION);
}

private boolean isPathIdAttribute(Node attributeNode) {
    return semanticAttributes && attributeNode.getNodeName().equals(PATHID);
}

private Path getContainingPath(Object container) {
    return (container instanceof Path) ? (Path) container : null;
}

private Object createAndRegisterPath(Node attributeNode) {
    String attributeValue = getAttributeValue(attributeNode);
    Path newPath = new Path(getProject());
    getProject().addReference(attributeValue, newPath);
    return newPath;
}

private String extractNodeText(Node node, String nodeId) {
    switch (node.getNodeType()) {
        case Node.TEXT_NODE:
            return getAttributeValue(node);
            
        case Node.ELEMENT_NODE:
            return extractElementNodeText(node, nodeId);
            
        default:
            return null;
    }
}

private String extractElementNodeText(Node node, String nodeId) {
    NodeList children = node.getChildNodes();
    
    if (children.getLength() == 1) {
        Node child = node.getFirstChild();
        if (child.getNodeType() == Node.CDATA_SECTION_NODE) {
            return child.getNodeValue();
        } else if (child.getNodeType() == Node.TEXT_NODE) {
            return child.getNodeValue();
        }
    } else if (children.getLength() == 0) {
        return "";
    }
    
    return null;
}

private boolean isNodeEmpty(Node node, String nodeText) {
    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return false;
    }
    
    boolean semanticOverride = hasSemanticOverride(node);
    
    if (nodeText == null) {
        return false;
    }
    
    NodeList children = node.getChildNodes();
    if (children.getLength() == 1) {
        Node child = node.getFirstChild();
        return (child.getNodeType() == Node.CDATA_SECTION_NODE || 
                child.getNodeType() == Node.TEXT_NODE) &&
               "".equals(child.getNodeValue()) && 
               !semanticOverride;
    } else if (children.getLength() == 0) {
        return !semanticOverride;
    }
    
    return false;
}

private boolean hasSemanticOverride(Node node) {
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

private String determineEffectiveId(String nodeId, Object container) {
    if (semanticAttributes && nodeId == null && container instanceof String) {
        return (String) container;
    }
    return nodeId;
}

private boolean shouldAddProperty(String nodeText, boolean isEmptyNode) {
    return nodeText.trim().length() != 0 || isEmptyNode;
}