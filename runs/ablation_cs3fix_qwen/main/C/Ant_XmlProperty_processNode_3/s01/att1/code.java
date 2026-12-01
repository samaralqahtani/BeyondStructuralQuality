public Object processNode (Node node, String prefix, Object container)
{
    Object result = processAttributes(node, prefix, container);
    
    String nodeText = extractNodeText(node);
    boolean isEmptyNode = isEmptyNode(node, nodeText);
    boolean semanticEmptyOverride = checkSemanticEmptyOverride(node);
    
    if (nodeText != null) {
        String id = getIdForTextNode(node, container);
        if (shouldAddProperty(nodeText, isEmptyNode)) {
            addProperty(prefix, nodeText, id);
        }
    }
    
    return getResultObject(result, node, container);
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
        addedPath = processAttribute(attributeNode, prefix, container, id, addedPath);
    }
    
    return addedPath;
}

private Object processAttribute(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
        return addedPath;
    }
    
    return processSemanticAttribute(attributeNode, prefix, container, id, addedPath);
}

private Object processSemanticAttribute(Node attributeNode, String prefix, Object container, String id, Object addedPath) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = getPathFromContainer(container);

    if (nodeName.equals(ID)) {
        return addedPath; // ID already handled
    }
    
    if (containingPath != null && nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    } else if (nodeName.equals(PATHID)) {
        return createNewPath(attributeValue);
    } else {
        String attributeName = getAttributeName(attributeNode);
        addProperty(prefix + attributeName, attributeValue, id);
    }
    
    return addedPath;
}

private Path getPathFromContainer(Object container) {
    return (container instanceof Path) ? (Path) container : null;
}

private Object createNewPath(String attributeValue) {
    if (getProject().getReference(attributeValue) != null) {
        throw new BuildException("XmlProperty does not support nested paths");
    }
    Path newPath = new Path(getProject());
    getProject().addReference(attributeValue, newPath);
    return newPath;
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
    
    if (children.getLength() == 1) {
        Node firstChild = node.getFirstChild();
        if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
            return firstChild.getNodeValue();
        } else if (firstChild.getNodeType() == Node.TEXT_NODE) {
            return firstChild.getNodeValue();
        }
    } else if (children.getLength() == 0) {
        return "";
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
        Node firstChild = node.getFirstChild();
        return (firstChild.getNodeType() == Node.TEXT_NODE || 
                firstChild.getNodeType() == Node.CDATA_SECTION_NODE) &&
               "".equals(firstChild.getNodeValue());
    }
    
    return false;
}

private boolean checkSemanticEmptyOverride(Node node) {
    if (node.getNodeType() != Node.ELEMENT_NODE || !semanticAttributes || !node.hasAttributes()) {
        return false;
    }
    
    NamedNodeMap attributes = node.getAttributes();
    return attributes.getNamedItem(VALUE) != null ||
           attributes.getNamedItem(LOCATION) != null ||
           attributes.getNamedItem(REF_ID) != null ||
           attributes.getNamedItem(PATH) != null ||
           attributes.getNamedItem(PATHID) != null;
}

private String getIdForTextNode(Node node, Object container) {
    String id = null;
    
    if (semanticAttributes && node.hasAttributes()) {
        Node idNode = node.getAttributes().getNamedItem(ID);
        id = idNode != null ? idNode.getNodeValue() : null;
    }
    
    if (semanticAttributes && id == null && container instanceof String) {
        id = (String) container;
    }
    
    return id;
}

private boolean shouldAddProperty(String nodeText, boolean isEmptyNode) {
    return nodeText.trim().length() != 0 || isEmptyNode;
}

private Object getResultObject(Object addedPath, Node node, Object container) {
    if (addedPath != null) {
        return addedPath;
    }
    
    if (semanticAttributes && node.hasAttributes()) {
        Node idNode = node.getAttributes().getNamedItem(ID);
        if (idNode != null) {
            return idNode.getNodeValue();
        }
    }
    
    return container instanceof String ? container : null;
}