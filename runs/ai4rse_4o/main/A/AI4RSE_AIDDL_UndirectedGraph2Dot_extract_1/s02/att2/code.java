public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder();
    graphBuilder.append("graph {\n");

    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextNodeId = 0;

    SetTerm weights = extractSetTerm(G, GraphTerm.Weights);
    SetTerm labels = extractSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    nextNodeId = processNodes(G, graphBuilder, nodeMap, nextNodeId, attributes);
    processEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm extractSetTerm(Term graph, Term key) {
    return graph.asTuple().containsKey(key) ? graph.get(key).asSet() : null;
}

private int processNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, int nextNodeId, Term attributes) {
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        Term nodeAttributes = attributes != null ? attributes.get(node) : null;
        int nodeId = ++nextNodeId;
        nodeMap.put(node, nodeId);

        String label = extractNodeLabel(node, nodeAttributes);
        String additionalAttributes = extractNodeAttributes(nodeAttributes);

        graphBuilder.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttributes));
    }
    return nextNodeId;
}

private String extractNodeLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes != null && nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        Term labelTerm = nodeAttributes.get(Term.sym("label"));
        return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
    }
    return node.toString();
}

private String extractNodeAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder attributesBuilder = new StringBuilder();

    appendPositionAttribute(nodeAttributes, attributesBuilder);
    appendShapeAttribute(nodeAttributes, attributesBuilder);

    return attributesBuilder.toString();
}

private void appendPositionAttribute(Term nodeAttributes, StringBuilder attributesBuilder) {
    if (nodeAttributes.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttributes.get(Term.sym("pos"));
        attributesBuilder.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
}

private void appendShapeAttribute(Term nodeAttributes, StringBuilder attributesBuilder) {
    if (nodeAttributes.asCollection().containsKey(Term.sym("shape"))) {
        attributesBuilder.append(String.format(", shape=\"%s\"", nodeAttributes.get(Term.sym("shape")).toString()));
    }
}

private void processEdges(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term destination = edgeNodes.get(1);

        String edgeConfig = extractEdgeConfig(edge, weights, labels);
        graphBuilder.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(destination), edgeConfig));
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