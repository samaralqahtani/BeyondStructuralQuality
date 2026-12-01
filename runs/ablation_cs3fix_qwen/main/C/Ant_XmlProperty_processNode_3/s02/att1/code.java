public Object processNode (Node node, String prefix, Object container)
{
    Object addedPath = null;
    String id = null;

    if (node.hasAttributes()) {
        NamedNodeMap nodeAttributes = node.getAttributes();
        Node idNode = nodeAttributes.getNamedItem(ID);
        id = semanticAttributes && idNode != null ? idNode.getNodeValue() : null;

        if (!semanticAttributes) {
            processNonSemanticAttributes(nodeAttributes, prefix);
        } else {
            Path containingPath = getContainingPath(container);
            addedPath = processSemanticAttributes(nodeAttributes, containingPath, container, prefix);
        }
    }

    String nodeText = getNodeTextValue(node, semanticAttributes);
    boolean isEmptyNode = isEmptyNode(node, nodeText, semanticAttributes);

    if (nodeText != null) {
        if (semanticAttributes && id == null && container instanceof String) {
            id = (String) container;
        }
        if (nodeText.trim().length() != 0 || isEmptyNode) {
            addProperty(prefix, nodeText, id);
        }
    }

    return (addedPath != null ? addedPath : id);
}

private void processNonSemanticAttributes(NamedNodeMap nodeAttributes, String prefix) {
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        String attributeName = getAttributeName(attributeNode);
        String attributeValue = getAttributeValue(attributeNode);
        addProperty(prefix + attributeName, attributeValue, null);
    }
}

private Path getContainingPath(Object container) {
    return ((container != null) && (container instanceof Path)) ? (Path) container : null;
}

private Object processSemanticAttributes(NamedNodeMap nodeAttributes, Path containingPath, 
                                         Object container, String prefix) {
    Object addedPath = null;
    
    for (int i = 0; i < nodeAttributes.getLength(); i++) {
        Node attributeNode = nodeAttributes.item(i);
        String nodeName = attributeNode.getNodeName();
        String attributeValue = getAttributeValue(attributeNode);

        if (nodeName.equals(ID)) {
            continue;
        }
        
        if (containingPath != null) {
            processPathRelatedAttribute(containingPath, nodeName, attributeValue);
        } else if (nodeName.equals(PATHID)) {
            if (container != null) {
                throw new BuildException("XmlProperty does not support nested paths");
            }
            addedPath = new Path(getProject());
            getProject().addReference(attributeValue, addedPath);
        } else {
            String attributeName = getAttributeName(attributeNode);
            addProperty(prefix + attributeName, attributeValue, null);
        }
    }
    
    return addedPath;
}

private void processPathRelatedAttribute(Path containingPath, String nodeName, String attributeValue) {
    if (nodeName.equals(PATH)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(REF_ID)) {
        containingPath.setPath(attributeValue);
    } else if (nodeName.equals(LOCATION)) {
        containingPath.setLocation(resolveFile(attributeValue));
    }
}

private String getNodeTextValue(Node node, boolean semanticAttributes) {
    switch (node.getNodeType()) {
        case Node.TEXT_NODE:
            return getAttributeValue(node);
            
        case Node.ELEMENT_NODE:
            NodeList children = node.getChildNodes();
            if (children.getLength() == 1) {
                Node firstChild = node.getFirstChild();
                if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
                    return firstChild.getNodeValue();
                } else if (firstChild.getNodeType() == Node.TEXT_NODE 
                        && "".equals(firstChild.getNodeValue())) {
                    return "";
                }
            } else if (children.getLength() == 0) {
                return "";
            }
            break;
    }
    return null;
}

private boolean isEmptyNode(Node node, String nodeText, boolean semanticAttributes) {
    boolean semanticEmptyOverride = isSemanticEmptyOverride(node, semanticAttributes);
    
    if (node.getNodeType() == Node.ELEMENT_NODE) {
        NodeList children = node.getChildNodes();
        if (children.getLength() == 1) {
            Node firstChild = node.getFirstChild();
            if (firstChild.getNodeType() == Node.CDATA_SECTION_NODE) {
                return "".equals(nodeText) && !semanticEmptyOverride;
            } else if (firstChild.getNodeType() == Node.TEXT_NODE 
                    && "".equals(firstChild.getNodeValue())) {
                return !semanticEmptyOverride;
            }
        } else if (children.getLength() == 0) {
            return !semanticEmptyOverride;
        }
    }
    return false;
}

private boolean isSemanticEmptyOverride(Node node, boolean semanticAttributes) {
    if (node.getNodeType() == Node.ELEMENT_NODE
            && semanticAttributes
            && node.hasAttributes()) {
        NamedNodeMap attrs = node.getAttributes();
        return (attrs.getNamedItem(VALUE) != null
                || attrs.getNamedItem(LOCATION) != null
                || attrs.getNamedItem(REF_ID) != null
                || attrs.getNamedItem(PATH) != null
                || attrs.getNamedItem(PATHID) != null);
    }
    return false;
}