public String extract(Term G) {
    StringBuilder sB = new StringBuilder();
    sB.append("graph {\n");
    
    Map<Term, Integer> nodeMap = new HashMap<>();
    Term attributes = G.get(GraphTerm.Attributes);
    
    appendNodes(G, sB, nodeMap, attributes);
    appendEdges(G, sB, nodeMap);
    
    sB.append("}");
    return sB.toString();
}

private void appendNodes(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, Term attributes) {
    int nodeId = 0;
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        nodeId++;
        nodeMap.put(node, nodeId);
        
        String label = getNodeLabel(node, attributes);
        String additionalAttrs = getNodeAdditionalAttributes(node, attributes);
        
        sB.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttrs));
    }
}

private String getNodeLabel(Term node, Term attributes) {
    Term nodeAtts = attributes.get(node);
    if (nodeAtts == null) {
        return node.toString();
    }
    
    if (!nodeAtts.asCollection().containsKey(Term.sym("label"))) {
        return node.toString();
    }
    
    Term labelTerm = nodeAtts.get(Term.sym("label"));
    return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
}

private String getNodeAdditionalAttributes(Term node, Term attributes) {
    Term nodeAtts = attributes.get(node);
    if (nodeAtts == null) {
        return "";
    }
    
    StringBuilder additional = new StringBuilder();
    
    if (nodeAtts.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAtts.get(Term.sym("pos"));
        additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
    
    if (nodeAtts.asCollection().containsKey(Term.sym("shape"))) {
        additional.append(String.format(", shape=\"%s\"", nodeAtts.get(Term.sym("shape")).toString()));
    }
    
    return additional.toString();
}

private void appendEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
    SetTerm weights = G.asTuple().containsKey(GraphTerm.Weights) ? 
                     G.get(GraphTerm.Weights).asSet() : null;
    SetTerm labels = G.asTuple().containsKey(GraphTerm.Labels) ? 
                     G.get(GraphTerm.Labels).asSet() : null;
    
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);
        
        String edgeConfig = getEdgeConfiguration(edge, weights, labels);
        sB.append(String.format("  n%d -- n%d%s;\n", 
                               nodeMap.get(source), 
                               nodeMap.get(dest), 
                               edgeConfig));
    }
}

private String getEdgeConfiguration(Term edge, SetTerm weights, SetTerm labels) {
    String labelStr = buildEdgeLabelString(edge, weights, labels);
    if (labelStr.isEmpty()) {
        return "";
    }
    
    return "[" + String.format("label=\"%s\"", labelStr) + "]";
}

private String buildEdgeLabelString(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder labelBuilder = new StringBuilder();
    
    if (weights != null) {
        Term weight = weights.get(edge);
        if (weight != null) {
            labelBuilder.append(weight.toString());
        }
    }
    
    if (labels != null) {
        Term label = labels.get(edge);
        if (label != null) {
            if (labelBuilder.length() > 0) {
                labelBuilder.append(", ");
            }
            labelBuilder.append(label.toString());
        }
    }
    
    return labelBuilder.toString();
}