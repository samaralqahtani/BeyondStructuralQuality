public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder();
    graphBuilder.append("graph {\n");

    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFreeNodeId = 0;

    SetTerm weights = extractSetTerm(G, GraphTerm.Weights);
    SetTerm labels = extractSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    processNodes(G, graphBuilder, nodeMap, nextFreeNodeId, attributes);
    processEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm extractSetTerm(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private void processNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, int nextFreeNodeId, Term attributes) {
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        Term nodeAttributes = attributes.get(node);
        int nodeId = ++nextFreeNodeId;
        nodeMap.put(node, nodeId);

        String label = extractNodeLabel(node, nodeAttributes);
        String additionalAttributes = extractNodeAdditionalAttributes(nodeAttributes);

        graphBuilder.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttributes));
    }
}

private String extractNodeLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes != null && nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        Term labelTerm = nodeAttributes.get(Term.sym("label"));
        return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
    }
    return node.toString();
}

private String extractNodeAdditionalAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder additionalAttributes = new StringBuilder();

    if (nodeAttributes.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttributes.get(Term.sym("pos"));
        additionalAttributes.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }

    if (nodeAttributes.asCollection().containsKey(Term.sym("shape"))) {
        additionalAttributes.append(String.format(", shape=\"%s\"", nodeAttributes.get(Term.sym("shape")).toString()));
    }

    return additionalAttributes.toString();
}

private void processEdges(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);

        String edgeConfig = extractEdgeConfig(edge, weights, labels);
        graphBuilder.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), edgeConfig));
    }
}

private String extractEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder configBuilder = new StringBuilder();

    String weightLabel = extractEdgeWeightLabel(edge, weights);
    String additionalLabel = extractEdgeAdditionalLabel(edge, labels);

    if (!weightLabel.isEmpty() || !additionalLabel.isEmpty()) {
        configBuilder.append("[label=\"");
        if (!weightLabel.isEmpty()) configBuilder.append(weightLabel);
        if (!weightLabel.isEmpty() && !additionalLabel.isEmpty()) configBuilder.append(", ");
        if (!additionalLabel.isEmpty()) configBuilder.append(additionalLabel);
        configBuilder.append("\"]");
    }

    return configBuilder.toString();
}

private String extractEdgeWeightLabel(Term edge, SetTerm weights) {
    if (weights != null) {
        Term weight = weights.get(edge);
        return weight != null ? weight.toString() : "";
    }
    return "";
}

private String extractEdgeAdditionalLabel(Term edge, SetTerm labels) {
    if (labels != null) {
        Term label = labels.get(edge);
        return label != null ? label.toString() : "";
    }
    return "";
}