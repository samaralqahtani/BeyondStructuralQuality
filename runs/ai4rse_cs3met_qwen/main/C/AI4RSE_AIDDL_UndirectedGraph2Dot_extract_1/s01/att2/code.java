public String extract(Term G) {
    StringBuilder sB = new StringBuilder();
    sB.append("graph {\n");
    
    Map<Term, Integer> nodeMap = processNodes(G, sB);
    processEdges(G, sB, nodeMap);
    
    sB.append("}");
    return sB.toString();
}

private Map<Term, Integer> processNodes(Term G, StringBuilder sB) {
    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFree = 0;
    Term attributes = G.get(GraphTerm.Attributes);
    
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        nextFree++;
        nodeMap.put(node, nextFree);
        sB.append(createNodeDeclaration(node, attributes.get(node), nextFree));
    }
    
    return nodeMap;
}

private String createNodeDeclaration(Term node, Term nodeAttributes, int nodeId) {
    StringBuilder additionalAttrs = new StringBuilder();
    String label = getNodeLabel(node, nodeAttributes);
    
    appendPositionIfPresent(nodeAttributes, additionalAttrs);
    appendShapeIfPresent(nodeAttributes, additionalAttrs);
    
    return String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttrs.toString());
}

private String getNodeLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes == null) {
        return node.toString();
    }
    
    if (!nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        return node.toString();
    }
    
    Term labelTerm = nodeAttributes.get(Term.sym("label"));
    return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
}

private void appendPositionIfPresent(Term nodeAttributes, StringBuilder additional) {
    if (nodeAttributes == null) {
        return;
    }
    
    if (nodeAttributes.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttributes.get(Term.sym("pos"));
        additional.append(String.format(", pos=\"%d,%d!\"", 
            pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
}

private void appendShapeIfPresent(Term nodeAttributes, StringBuilder additional) {
    if (nodeAttributes == null) {
        return;
    }
    
    if (nodeAttributes.asCollection().containsKey(Term.sym("shape"))) {
        additional.append(String.format(", shape=\"%s\"", 
            nodeAttributes.get(Term.sym("shape")).toString()));
    }
}

private void processEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
    SetTerm weights = getOptionalSet(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSet(G, GraphTerm.Labels);
    
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);
        
        String edgeConfig = createEdgeConfiguration(edge, weights, labels);
        sB.append(String.format("  n%d -- n%d%s;\n", 
            nodeMap.get(source), nodeMap.get(dest), edgeConfig));
    }
}

private SetTerm getOptionalSet(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private String createEdgeConfiguration(Term edge, SetTerm weights, SetTerm labels) {
    String label = buildEdgeLabel(edge, weights, labels);
    return label.isEmpty() ? "" : String.format("[label=\"%s\"]", label);
}

private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder labelBuilder = new StringBuilder();
    
    if (weights != null) {
        Term weight = weights.get(edge);
        if (weight != null) {
            labelBuilder.append(weight.toString());
        }
    }
    
    if (labels != null) {
        Term label = labels.get(edge);
        if (label != null && !label.equals(CommonTerm.NIL)) {
            if (labelBuilder.length() > 0) {
                labelBuilder.append(", ");
            }
            labelBuilder.append(label.toString());
        }
    }
    
    return labelBuilder.toString();
}