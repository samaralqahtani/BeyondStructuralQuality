public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder("graph {\n");
    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFreeNodeId = 0;

    SetTerm weights = getOptionalSetTerm(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    processNodes(G, graphBuilder, nodeMap, attributes, nextFreeNodeId);
    processEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm getOptionalSetTerm(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private void processNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, Term attributes, int nextFreeNodeId) {
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        Term nodeAttributes = attributes.get(node);
        int nodeId = ++nextFreeNodeId;
        nodeMap.put(node, nodeId);

        String label = getNodeLabel(node, nodeAttributes);
        String additionalAttributes = getNodeAdditionalAttributes(nodeAttributes);

        graphBuilder.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttributes));
    }
}

private String getNodeLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes != null && nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        Term labelTerm = nodeAttributes.get(Term.sym("label"));
        return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
    }
    return node.toString();
}

private String getNodeAdditionalAttributes(Term nodeAttributes) {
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

        String edgeConfig = getEdgeConfig(edge, weights, labels);
        graphBuilder.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), edgeConfig));
    }
}

private String getEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder configBuilder = new StringBuilder();

    String weightLabel = getEdgeWeightLabel(edge, weights);
    String additionalLabel = getEdgeAdditionalLabel(edge, labels);

    if (!weightLabel.isEmpty()) {
        configBuilder.append(String.format("label=\"%s", weightLabel));
        if (!additionalLabel.isEmpty()) {
            configBuilder.append(", ").append(additionalLabel);
        }
        configBuilder.append("\"");
    } else if (!additionalLabel.isEmpty()) {
        configBuilder.append(String.format("label=\"%s\"", additionalLabel));
    }

    return configBuilder.length() > 0 ? "[" + configBuilder + "]" : "";
}

private String getEdgeWeightLabel(Term edge, SetTerm weights) {
    if (weights != null) {
        Term weight = weights.get(edge);
        return weight != null ? weight.toString() : "";
    }
    return "";
}

private String getEdgeAdditionalLabel(Term edge, SetTerm labels) {
    if (labels != null) {
        Term label = labels.get(edge);
        return label != null ? label.toString() : "";
    }
    return "";
}