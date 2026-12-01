public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = processAttributes(node, prefix, container);
    
    String nodeId = getNodeId(node);
    String nodeText = getNodeText(node, nodeId);
    boolean isEmptyNode = isEmptyNode(node, nodeText);
    
    if (nodeText != null) {
        String id = determineId(semanticAttributes, nodeId, container);
        if (shouldAddProperty(nodeText, isEmptyNode)) {
            addProperty(prefix, nodeText, id);
        }
    }
    
    return (addedPath != null ? addedPath : nodeId);
}

private Object processAttributes(Node node, String prefix, Object container) {
    Object addedPath = null;
    String nodeId = null;
    
    if (!node.hasAttributes()) {
        return null;
    }
    
    NamedNodeMap nodeAttributes = node.getAttributes();
    nodeId = getNodeIdFromAttributes(nodeAttributes);
    
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        addedPath = processAttribute(attributeNode, prefix, container, nodeId, addedPath);
    }
    
    return addedPath;
}

private String getNodeIdFromAttributes(NamedNodeMap nodeAttributes) {
    Node idNode = nodeAttributes.getNamedItem(ID);
    return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
}

private Object processAttribute(Node attributeNode, String prefix, Object container, 
                                String nodeId, Object addedPath) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
        return addedPath;
    }
    
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    
    if (nodeName.equals(ID)) {
        return addedPath;
    }
    
    Path containingPath = getContainingPath(container);
    
    if (isPathAttribute(containingPath, nodeName)) {
        handlePathAttribute(containingPath, nodeName, attributeValue);
    } else if (nodeName.equals(PATHID)) {
        return handlePathIdAttribute(attributeValue, container);
    } else {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, nodeId);
    }
    
    return addedPath;
}

private Path getContainingPath(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private boolean isPathAttribute(Path containingPath, String nodeName) {
    return containingPath != null && 
           (nodeName.equals(PATH) || nodeName.equals(REF_ID) || nodeName.equals(LOCATION));
}

private void handlePathAttribute(Path containingPath, String nodeName, String attributeValue) {
    if (nodeName.equals(PATH) || nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    }
}

private Object handlePathIdAttribute(String attributeValue, Object container) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path newPath = new Path(getProject());
    getProject().addReference(attributeValue, newPath);
    return newPath;
}

private String getNodeId(Node node) {
    if (!node.hasAttributes()) {
        return null;
    }
    
    Node idNode = node.getAttributes().getNamedItem(ID);
    return semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
}

private String getNodeText(Node node, String nodeId) {
    switch (node.getNodeType()) {
        case Node.TEXT_NODE:
            return getAttributeValue(node);
            
        case Node.ELEMENT_NODE:
            return getElementNodeText(node, nodeId);
            
        default:
            return null;
    }
}

private String getElementNodeText(Node node, String nodeId) {
    NodeList childNodes = node.getChildNodes();
    
    if (childNodes.getLength() == 1) {
        Node firstChild = node.getFirstChild();
        if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
            return firstChild.getNodeValue();
        } else if (firstChild.getNodeType() == Node.TEXT_NODE) {
            return firstChild.getNodeValue();
        }
    } else if (childNodes.getLength() == 0) {
        return "";
    }
    
    return null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    boolean semanticEmptyOverride = hasSemanticAttributes(node);
    
    if (node.getNodeType() == Node.ELEMENT_NODE
            && node.getChildNodes().getLength() == 1
            && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE) {
        return "".equals(nodeText) && !semanticEmptyOverride;
    } else if (node.getNodeType() == Node.ELEMENT_NODE
               && node.getChildNodes().getLength() == 0
               && !semanticEmptyOverride) {
        return true;
    } else if (node.getNodeType() == Node.ELEMENT_NODE
               && node.getChildNodes().getLength() == 1
               && node.getFirstChild().getNodeType() == Node.TEXT_NODE
               && "".equals(node.getFirstChild().getNodeValue())
               && !semanticEmptyOverride) {
        return true;
    }
    
    return false;
}

private boolean hasSemanticAttributes(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return false;
    }
    
    NamedNodeMap attributes = node.getAttributes();
    return attributes.getNamedItem(VALUE) != null
            || attributes.getNamedItem(LOCATION) != null
            || attributes.getNamedItem(REF_ID) != null
            || attributes.getNamedItem(PATH) != null
            || attributes.getNamedItem(PATHID) != null;
}

private String determineId(boolean semanticAttributes, String nodeId, Object container) {
    if (semanticAttributes && nodeId == null && container instanceof String) {
        return (String) container;
    }
    return nodeId;
}

private boolean shouldAddProperty(String nodeText, boolean isEmptyNode) {
    return nodeText.trim().length() != 0 || isEmptyNode;
}