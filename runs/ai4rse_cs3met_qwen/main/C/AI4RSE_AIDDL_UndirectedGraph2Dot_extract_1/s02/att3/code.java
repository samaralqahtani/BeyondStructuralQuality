public String extract(Term G) {
    StringBuilder sB = new StringBuilder();
    sB.append("graph {\n");
    Map<Term, Integer> nodeMap = new HashMap<>();
    
    SetTerm weights = getWeights(G);
    SetTerm labels = getLabels(G);
    Term attributes = G.get(GraphTerm.Attributes);
    
    processNodes(sB, G, attributes, nodeMap);
    processEdges(sB, G, nodeMap, weights, labels);
    
    sB.append("}");
    return sB.toString();
}

private SetTerm getWeights(Term G) {
    return G.asTuple().containsKey(GraphTerm.Weights) ? 
           G.get(GraphTerm.Weights).asSet() : null;
}

private SetTerm getLabels(Term G) {
    return G.asTuple().containsKey(GraphTerm.Labels) ? 
           G.get(GraphTerm.Labels).asSet() : null;
}

private void processNodes(StringBuilder sB, Term G, Term attributes, Map<Term, Integer> nodeMap) {
    int nextId = 0;
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        nextId++;
        nodeMap.put(node, nextId);
        sB.append(createNodeDefinition(node, attributes.get(node), nextId));
    }
}

private String createNodeDefinition(Term node, Term nodeAttributes, int id) {
    String label = getNodeLabel(node, nodeAttributes);
    String additionalAttributes = getNodeAdditionalAttributes(nodeAttributes);
    return String.format("  n%d [label=\"%s\"%s];\n", id, label, additionalAttributes);
}

private String getNodeLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes == null || !nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        return node.toString();
    }
    
    Term labelTerm = nodeAttributes.get(Term.sym("label"));
    return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
}

private String getNodeAdditionalAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) {
        return "";
    }
    
    StringBuilder attributes = new StringBuilder();
    
    if (nodeAttributes.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttributes.get(Term.sym("pos"));
        attributes.append(String.format(", pos=\"%d,%d!\"", 
                      pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
    
    if (nodeAttributes.asCollection().containsKey(Term.sym("shape"))) {
        attributes.append(String.format(", shape=\"%s\"", 
                      nodeAttributes.get(Term.sym("shape")).toString()));
    }
    
    return attributes.toString();
}

private void processEdges(StringBuilder sB, Term G, Map<Term, Integer> nodeMap, 
                         SetTerm weights, SetTerm labels) {
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);
        
        sB.append(createEdgeDefinition(source, dest, edge, nodeMap, weights, labels));
    }
}

private String createEdgeDefinition(Term source, Term dest, Term edge, 
                                   Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    String config = createEdgeConfiguration(edge, weights, labels);
    return String.format("  n%d -- n%d%s;\n", 
                        nodeMap.get(source), nodeMap.get(dest), config);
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
        if (label != null) {
            if (labelBuilder.length() > 0) {
                labelBuilder.append(", ");
            }
            labelBuilder.append(label.toString());
        }
    }
    
    return labelBuilder.toString();
}