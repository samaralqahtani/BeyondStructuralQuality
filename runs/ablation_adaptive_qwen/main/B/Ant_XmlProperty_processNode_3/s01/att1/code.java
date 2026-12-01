public Object processNode(Node node, String prefix, Object container) {
    Object addedPath = processAttributes(node, prefix, container);
    String id = extractIdFromNode(node);
    String nodeText = extractNodeText(node, id, container);
    
    if (nodeText != null) {
        String effectiveId = determineEffectiveId(id, container);
        if (shouldAddProperty(nodeText)) {
            addProperty(prefix, nodeText, effectiveId);
        }
    }
    
    return (addedPath != null ? addedPath : id);
}

private Object processAttributes(Node node, String prefix, Object container) {
    Object addedPath = null;
    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        for (int i = 0; i < nodeAttributes.getLength(); i++) {
            Node attributeNode = nodeAttributes.item(i);
            addedPath = processSingleAttribute(attributeNode, prefix, container, addedPath);
        }
    }
    return addedPath;
}

private Object processSingleAttribute(Node attributeNode, String prefix, Object container, Object addedPath) {
    if (!semanticAttributes) {
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
        return addedPath;
    }
    
    return processSemanticAttribute(attributeNode, prefix, container, addedPath);
}

private Object processSemanticAttribute(Node attributeNode, String prefix, Object container, Object addedPath) {
    String nodeName = attributeNode.getNodeName();
    String attributeValue = getAttributeValue(attributeNode);
    Path containingPath = getContainingPath(container);

    if (nodeName.equals(ID)) {
        return addedPath;
    }
    
    if (containingPath != null && nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (container instanceof Path && nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    } else if (nodeName.equals(PATHID)) {
        if (container != null) {
            throw new BuildException("XmlProperty does not support nested paths");
        }
        Path newPath = new Path(getProject());
        getProject().addReference(attributeValue, newPath);
        return newPath;
    } else {
        String attributeName = getAttributeName(attributeNode);
        String id = extractIdFromNode(attributeNode.getParentNode());
        addProperty(prefix + attributeName, attributeValue, id);
    }
    
    return addedPath;
}

private Path getContainingPath(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private String extractIdFromNode(Node node) {
    if (!node.hasAttributes() || !semanticAttributes) {
        return null;
    }
    
    Node idNode = node.getAttributes().getNamedItem(ID);
    return idNode != null ? idNode.getNodeValue() : null;
}

private String extractNodeText(Node node, String id, Object container) {
    switch (node.getNodeType()) {
        case Node.TEXT_NODE:
            return getAttributeValue(node);
            
        case Node.ELEMENT_NODE:
            return extractElementNodeText(node, id);
            
        default:
            return null;
    }
}

private String extractElementNodeText(Node node, String id) {
    NodeList children = node.getChildNodes();
    boolean semanticEmptyOverride = hasSemanticAttributes(node);
    
    if (children.getLength() == 1) {
        Node firstChild = children.item(0);
        if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
            String text = firstChild.getNodeValue();
            return ("".equals(text) && !semanticEmptyOverride) ? "" : text;
        } else if (firstChild.getNodeType() == Node.TEXT_NODE 
                   && "".equals(firstChild.getNodeValue()) 
                   && !semanticEmptyOverride) {
            return "";
        }
    } else if (children.getLength() == 0 && !semanticEmptyOverride) {
        return "";
    }
    
    return null;
}

private boolean hasSemanticAttributes(Node node) {
    if (!semanticAttributes || !node.hasAttributes()) {
        return false;
    }
    
    NamedNodeMap attrs = node.getAttributes();
    return attrs.getNamedItem(VALUE) != null
           || attrs.getNamedItem(LOCATION) != null
           || attrs.getNamedItem(REF_ID) != null
           || attrs.getNamedItem(PATH) != null
           || attrs.getNamedItem(PATHID) != null;
}

private String determineEffectiveId(String id, Object container) {
    if (semanticAttributes && id == null && container instanceof String) {
        return (String) container;
    }
    return id;
}

private boolean shouldAddProperty(String nodeText) {
    return nodeText.trim().length() != 0 || "".equals(nodeText);
}