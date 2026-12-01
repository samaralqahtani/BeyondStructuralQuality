public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder();
    graphBuilder.append("graph {\n");

    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFreeId = 0;

    SetTerm weights = getOptionalSet(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSet(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    nextFreeId = processNodes(G, graphBuilder, nodeMap, nextFreeId, attributes);
    processEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm getOptionalSet(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private int processNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, int nextFreeId, Term attributes) {
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        Term nodeAttributes = attributes != null ? attributes.get(node) : null;
        int nodeId = ++nextFreeId;
        nodeMap.put(node, nodeId);

        String label = extractLabel(node, nodeAttributes);
        String additionalAttributes = extractNodeAttributes(nodeAttributes);

        graphBuilder.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttributes));
    }
    return nextFreeId;
}

private String extractLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes != null && nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        Term labelTerm = nodeAttributes.get(Term.sym("label"));
        return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
    }
    return node.toString();
}

private String extractNodeAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder attributesBuilder = new StringBuilder();

    appendAttribute(attributesBuilder, nodeAttributes, "pos", pos -> {
        Term position = pos.get(Term.sym("pos"));
        return String.format(", pos=\"%d,%d!\"", position.get(0).getIntValue(), position.get(1).getIntValue());
    });

    appendAttribute(attributesBuilder, nodeAttributes, "shape", shape -> {
        return String.format(", shape=\"%s\"", shape.get(Term.sym("shape")).toString());
    });

    return attributesBuilder.toString();
}

private void appendAttribute(StringBuilder builder, Term attributes, String key, java.util.function.Function<Term, String> extractor) {
    if (attributes.asCollection().containsKey(Term.sym(key))) {
        builder.append(extractor.apply(attributes));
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

    String weightLabel = extractEdgeWeight(edge, weights);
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

private String extractEdgeWeight(Term edge, SetTerm weights) {
    if (weights != null) {
        Term weight = weights.get(edge);
        return weight != null ? weight.toString() : "";
    }
    return "";
}

private String extractEdgeLabel(Term edge, SetTerm labels) {
    if (labels != null) {
        Term label = labels.get(edge);
        return label != null ? label.toString() : "";
    }
    return "";
}