public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = processAttributes(node, prefix, container);
    String id = getIdFromNode(node);
    
    String nodeText = extractNodeText(node, container);
    boolean isEmptyNode = isEmptyNode(node, container);
    
    if (nodeText != null) {
        if (shouldUseContainerAsId(semanticAttributes, id, container)) {
            id = (String) container;
        }
        if (nodeText.trim().length() != 0 || isEmptyNode) {
            addProperty(prefix, nodeText, id);
        }
    }
    
    return addedPath != null ? addedPath : id;
}

private Object processAttributes(Node node, String prefix, Object container) {
    Object addedPath = null;
    if (!node.hasAttributes()) {
        return addedPath;
    }

    NamedNodeMap nodeAttributes = node.getAttributes();
    
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        String nodeName = attributeNode.getNodeName();
        String attributeValue = getAttributeValue(attributeNode);
        
        if (nodeName.equals(ID)) {
            continue; // ID handled separately
        }
        
        if (!semanticAttributes) {
            String attributeName = getAttributeName(attributeNode);
            addProperty(prefix + attributeName, attributeValue, null);
        } else {
            addedPath = processSemanticAttribute(nodeName, attributeValue, container, node);
        }
    }
    
    return addedPath;
}

private Object processSemanticAttribute(String nodeName, String attributeValue, Object container, Node node) {
    Path containingPath = getContainingPath(container);
    
    if (containingPath != null && nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
        return null;
    } else if (container instanceof Path && nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
        return null;
    } else if (container instanceof Path && nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
        return null;
    } else if (nodeName.equals(PATHID)) {
        if (container != null) {
            throw new BuildException("XmlProperty does not support nested paths");
        }
        Path newPath = new Path(getProject());
        getProject().addReference(attributeValue, newPath);
        return newPath;
    } else {
        String attributeName = getAttributeName(node.getAttributes().getNamedItem(nodeName));
        String id = getIdFromNode(node);
        addProperty(attributeName, attributeValue, id);
        return null;
    }
}

private String getIdFromNode(Node node) {
    if (!node.hasAttributes() || !semanticAttributes) {
        return null;
    }
    
    Node idNode = node.getAttributes().getNamedItem(ID);
    return idNode != null ? idNode.getNodeValue() : null;
}

private Path getContainingPath(Object container) {
    return (container instanceof Path) ? (Path) container : null;
}

private String extractNodeText(Node node, Object container) {
    if (node.getNodeType() == Node.TEXT_NODE) {
        return getAttributeValue(node);
    } else if (isCDATAElement(node)) {
        return node.getFirstChild().getNodeValue();
    } else if (isEmptyElement(node, container)) {
        return "";
    } else if (isWhitespaceOnlyElement(node, container)) {
        return "";
    }
    return null;
}

private boolean isCDATAElement(Node node) {
    return node.getNodeType() == Node.ELEMENT_NODE
            && node.getChildNodes().getLength() == 1
            && node.getFirstChild().getNodeType() == Node.CDATA_SECTION_NODE;
}

private boolean isEmptyElement(Node node, Object container) {
    return node.getNodeType() == Node.ELEMENT_NODE
           && node.getChildNodes().getLength() == 0
           && !hasSemanticAttributes(node, container);
}

private boolean isWhitespaceOnlyElement(Node node, Object container) {
    return node.getNodeType() == Node.ELEMENT_NODE
           && node.getChildNodes().getLength() == 1
           && node.getFirstChild().getNodeType() == Node.TEXT_NODE
           && "".equals(node.getFirstChild().getNodeValue())
           && !hasSemanticAttributes(node, container);
}

private boolean hasSemanticAttributes(Node node, Object container) {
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

private boolean isEmptyNode(Node node, Object container) {
    boolean semanticEmptyOverride = hasSemanticAttributes(node, container);
    
    if (isCDATAElement(node) && "".equals(node.getFirstChild().getNodeValue()) && !semanticEmptyOverride) {
        return true;
    }
    if (isEmptyElement(node, container)) {
        return true;
    }
    if (isWhitespaceOnlyElement(node, container)) {
        return true;
    }
    return false;
}

private boolean shouldUseContainerAsId(boolean semanticAttributes, String id, Object container) {
    return semanticAttributes && id == null && container instanceof String;
}