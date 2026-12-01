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
        String nodeDefinition = buildNodeDefinition(node, attributes, nextFree);
        sB.append(nodeDefinition);
    }
    
    return nodeMap;
}

private String buildNodeDefinition(Term node, Term attributes, int nodeId) {
    Term nodeAttrs = attributes.get(node);
    String label = getNodeLabel(node, nodeAttrs);
    String additionalAttrs = getNodeAttributes(nodeAttrs);
    return String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttrs);
}

private String getNodeLabel(Term node, Term nodeAttrs) {
    if (nodeAttrs == null || !nodeAttrs.asCollection().containsKey(Term.sym("label"))) {
        return node.toString();
    }
    
    Term labelTerm = nodeAttrs.get(Term.sym("label"));
    return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
}

private String getNodeAttributes(Term nodeAttrs) {
    if (nodeAttrs == null) {
        return "";
    }
    
    StringBuilder attrs = new StringBuilder();
    
    if (nodeAttrs.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttrs.get(Term.sym("pos"));
        attrs.append(String.format(", pos=\"%d,%d!\"", 
            pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
    
    if (nodeAttrs.asCollection().containsKey(Term.sym("shape"))) {
        attrs.append(String.format(", shape=\"%s\"", 
            nodeAttrs.get(Term.sym("shape")).toString()));
    }
    
    return attrs.toString();
}

private void processEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap) {
    SetTerm weights = getOptionalSet(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSet(G, GraphTerm.Labels);
    
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        String edgeDefinition = buildEdgeDefinition(edge, weights, labels, nodeMap);
        sB.append(edgeDefinition);
    }
}

private SetTerm getOptionalSet(Term G, String key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private String buildEdgeDefinition(Term edge, SetTerm weights, SetTerm labels, Map<Term, Integer> nodeMap) {
    ListTerm edgeNodes = Term.list(edge.getSetCopy());
    Term source = edgeNodes.get(0);
    Term dest = edgeNodes.get(1);
    
    String label = buildEdgeLabel(edge, weights, labels);
    String config = label.isEmpty() ? "" : String.format("[label=\"%s\"]", label);
    
    return String.format("  n%d -- n%d%s;\n", 
        nodeMap.get(source), nodeMap.get(dest), config);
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