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
        sB.append(buildNodeDefinition(node, attributes, nextFree));
    }
    
    return nodeMap;
}

private String buildNodeDefinition(Term node, Term attributes, int nodeId) {
    Term nodeAtts = attributes.get(node);
    String label = getNodeLabel(node, nodeAtts);
    String additionalAttrs = getAdditionalNodeAttributes(nodeAtts);
    return String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttrs);
}

private String getNodeLabel(Term node, Term nodeAtts) {
    if (nodeAtts == null || !nodeAtts.asCollection().containsKey(Term.sym("label"))) {
        return node.toString();
    }
    
    Term labelTerm = nodeAtts.get(Term.sym("label"));
    return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
}

private String getAdditionalNodeAttributes(Term nodeAtts) {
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

private void processEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
    SetTerm weights = G.asTuple().containsKey(GraphTerm.Weights) ? 
                     G.get(GraphTerm.Weights).asSet() : null;
    SetTerm labels = G.asTuple().containsKey(GraphTerm.Labels) ? 
                     G.get(GraphTerm.Labels).asSet() : null;
    
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeList = Term.list(edge.getSetCopy());
        Term source = edgeList.get(0);
        Term dest = edgeList.get(1);
        
        String edgeConfig = buildEdgeConfiguration(edge, weights, labels);
        sB.append(String.format("  n%d -- n%d%s;\n", 
                  nodeMap.get(source), nodeMap.get(dest), edgeConfig));
    }
}

private String buildEdgeConfiguration(Term edge, SetTerm weights, SetTerm labels) {
    String labelStr = buildEdgeLabel(edge, weights, labels);
    return labelStr.isEmpty() ? "" : String.format("[%s]", labelStr);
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
        if (label != null) {
            if (labelBuilder.length() > 0) {
                labelBuilder.append(", ");
            }
            labelBuilder.append(label.toString());
        }
    }
    
    return labelBuilder.toString();
}