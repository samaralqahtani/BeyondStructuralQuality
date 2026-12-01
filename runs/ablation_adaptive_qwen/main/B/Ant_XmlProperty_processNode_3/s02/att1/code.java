public Object processNode (Node node, String prefix, Object container)
{
    Object result = processAttributes(node, prefix, container);
    
    String nodeText = extractNodeText(node);
    boolean isEmptyNode = isEmptyNode(node, nodeText);
    boolean semanticEmptyOverride = checkSemanticEmptyOverride(node);
    
    if (nodeText != null) {
        String id = getIdForTextProcessing(node, container);
        if (shouldAddProperty(nodeText, isEmptyNode)) {
            addProperty(prefix, nodeText, id);
        }
    }
    
    return getResultForChildren(result, node, isEmptyNode, semanticEmptyOverride);
}

private Object processAttributes(Node node, String prefix, Object container) {
    Object addedPath = null;
    String id = null;

    if (!node.hasAttributes()) {
        return null;
    }

    NamedNodeMap nodeAttributes = node.getAttributes();
    Node idNode = nodeAttributes.getNamedItem(ID);
    id = semanticAttributes && idNode != null ? idNode.getNodeValue() : null;

    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        processAttribute(attributeNode, prefix, container, addedPath, id);
    }
    
    return addedPath;
}

private void processAttribute(Node attributeNode, String prefix, Object container, Object addedPath, String id) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
    } else {
        processSemanticAttribute(attributeNode, prefix, container, id);
    }
}

private void processSemanticAttribute(Node attributeNode, String prefix, Object container, String id) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = getPathFromContainer(container);

    if (nodeName.equals(ID)) {
        return; // ID already processed
    }
    
    if (isPathRelatedAttributeInPathContainer(containingPath, nodeName)) {
        handlePathRelatedAttribute(containingPath, nodeName, attributeValue);
    } else if (nodeName.equals(PATHID)) {
        handlePathIdAttribute(attributeValue, container);
    } else {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, id);
    }
}

private Path getPathFromContainer(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private boolean isPathRelatedAttributeInPathContainer(Path containingPath, String nodeName) {
    return containingPath != null && 
           (nodeName.equals(PATH) || nodeName.equals(REF_ID) || nodeName.equals(LOCATION));
}

private void handlePathRelatedAttribute(Path containingPath, String nodeName, String attributeValue) {
    if (nodeName.equals(PATH) || nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    }
}

private void handlePathIdAttribute(String attributeValue, Object container) {
    if (container != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    // Note: This creates a side effect - consider refactoring
    getProject().addReference(attributeValue, new Path(getProject()));
}

private String extractNodeText(Node node) {
    switch (node.getNodeType()) {
        case Node.TEXT_NODE:
            return getAttributeValue(node);
        case Node.ELEMENT_NODE:
            return extractElementNodeText(node);
        default:
            return null;
    }
}

private String extractElementNodeText(Node node) {
    NodeList children = node.getChildNodes();
    if (children.getLength() != 1) {
        return null;
    }
    
    Node child = children.item(0);
    if (child.getNodeType() == Node.CDATA_SECTION_NODE) {
        return child.getNodeValue();
    } else if (child.getNodeType() == Node.TEXT_NODE) {
        return child.getNodeValue();
    }
    
    return null;
}

private boolean isEmptyNode(Node node, String nodeText) {
    if (node.getNodeType() != Node.ELEMENT_NODE) {
        return false;
    }
    
    NodeList children = node.getChildNodes();
    if (children.getLength() == 0) {
        return true;
    }
    
    if (children.getLength() == 1) {
        Node child = children.item(0);
        return (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) 
               && "".equals(child.getNodeValue());
    }
    
    return false;
}

private boolean checkSemanticEmptyOverride(Node node) {
    if (node.getNodeType() != Node.ELEMENT_NODE || !semanticAttributes || !node.hasAttributes()) {
        return false;
    }
    
    NamedNodeMap attrs = node.getAttributes();
    return attrs.getNamedItem(VALUE) != null
           || attrs.getNamedItem(LOCATION) != null
           || attrs.getNamedItem(REF_ID) != null
           || attrs.getNamedItem(PATH) != null
           || attrs.getNamedItem(PATHID) != null;
}

private String getIdForTextProcessing(Node node, Object container) {
    String id = null;
    if (node.hasAttributes()) {
        Node idNode = node.getAttributes().getNamedItem(ID);
        id = semanticAttributes && idNode != null ? idNode.getNodeValue() : null;
    }
    
    if (semanticAttributes && id == null && container instanceof String) {
        id = (String) container;
    }
    
    return id;
}

private boolean shouldAddProperty(String nodeText, boolean isEmptyNode) {
    return nodeText.trim().length() != 0 || isEmptyNode;
}

private Object getResultForChildren(Object addedPath, Node node, boolean isEmptyNode, boolean semanticEmptyOverride) {
    if (addedPath != null) {
        return addedPath;
    }
    
    if (semanticAttributes && node.hasAttributes()) {
        Node idNode = node.getAttributes().getNamedItem(ID);
        if (idNode != null) {
            return idNode.getNodeValue();
        }
    }
    
    if (isEmptyNode && !semanticEmptyOverride) {
        return "";
    }
    
    return null;
}