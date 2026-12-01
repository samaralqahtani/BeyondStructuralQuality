public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder();
    graphBuilder.append("graph {\n");

    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextNodeId = 0;

    SetTerm weights = extractSetTerm(G, GraphTerm.Weights);
    SetTerm labels = extractSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    processNodes(G, graphBuilder, nodeMap, attributes);
    processEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm extractSetTerm(Term graph, Term key) {
    return graph.asTuple().containsKey(key) ? graph.get(key).asSet() : null;
}

private void processNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, Term attributes) {
    int[] nextNodeId = {0}; // Use array to allow modification inside lambda
    G.get(GraphTerm.Nodes).asCollection().forEach(node -> {
        Term nodeAttributes = attributes != null ? attributes.get(node) : null;
        int nodeId = ++nextNodeId[0];
        nodeMap.put(node, nodeId);

        String label = extractNodeLabel(node, nodeAttributes);
        String additionalAttributes = extractNodeAttributes(nodeAttributes);

        graphBuilder.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttributes));
    });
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
    appendAttribute(nodeAttributes, attributesBuilder, "pos", pos -> 
        String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    appendAttribute(nodeAttributes, attributesBuilder, "shape", shape -> 
        String.format(", shape=\"%s\"", shape.toString()));

    return attributesBuilder.toString();
}

private void appendAttribute(Term nodeAttributes, StringBuilder attributesBuilder, String key, Function<Term, String> formatter) {
    if (nodeAttributes.asCollection().containsKey(Term.sym(key))) {
        attributesBuilder.append(formatter.apply(nodeAttributes.get(Term.sym(key))));
    }
}

private void processEdges(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    G.get(GraphTerm.Edges).asCollection().forEach(edge -> {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term destination = edgeNodes.get(1);

        String edgeConfig = extractEdgeConfig(edge, weights, labels);
        graphBuilder.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(destination), edgeConfig));
    });
}

private String extractEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder configBuilder = new StringBuilder();

    String weightLabel = extractEdgeLabel(edge, weights);
    String additionalLabel = extractEdgeLabel(edge, labels);

    if (!weightLabel.isEmpty() || !additionalLabel.isEmpty()) {
        configBuilder.append("[label=\"");
        if (!weightLabel.isEmpty()) configBuilder.append(weightLabel);
        if (!weightLabel.isEmpty() && !additionalLabel.isEmpty()) configBuilder.append(", ");
        if (!additionalLabel.isEmpty()) configBuilder.append(additionalLabel);
        configBuilder.append("\"]");
    }

    return configBuilder.toString();
}

private String extractEdgeLabel(Term edge, SetTerm labelSet) {
    if (labelSet != null) {
        Term label = labelSet.get(edge);
        return label != null ? label.toString() : "";
    }
    return "";
}