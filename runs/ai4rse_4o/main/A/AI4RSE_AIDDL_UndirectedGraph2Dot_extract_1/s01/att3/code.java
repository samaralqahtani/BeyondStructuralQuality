public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder("graph {\n");
    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFreeNodeId = 0;

    SetTerm weights = getOptionalSetTerm(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    nextFreeNodeId = processNodes(G, graphBuilder, nodeMap, attributes, nextFreeNodeId);
    processEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm getOptionalSetTerm(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private int processNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, Term attributes, int nextFreeNodeId) {
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        int nodeId = ++nextFreeNodeId;
        nodeMap.put(node, nodeId);

        Term nodeAttributes = attributes != null ? attributes.get(node) : null;
        String label = getNodeLabel(node, nodeAttributes);
        String additionalAttributes = buildNodeAttributes(nodeAttributes);

        graphBuilder.append(String.format("  n%d [label=\"%s\"%s];\n", nodeId, label, additionalAttributes));
    }
    return nextFreeNodeId;
}

private String getNodeLabel(Term node, Term nodeAttributes) {
    if (nodeAttributes != null && nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        Term labelTerm = nodeAttributes.get(Term.sym("label"));
        return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
    }
    return node.toString();
}

private String buildNodeAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder attributesBuilder = new StringBuilder();

    appendAttribute(attributesBuilder, nodeAttributes, "pos", pos -> {
        Term position = nodeAttributes.get(Term.sym("pos"));
        return String.format(", pos=\"%d,%d!\"", position.get(0).getIntValue(), position.get(1).getIntValue());
    });

    appendAttribute(attributesBuilder, nodeAttributes, "shape", shape -> 
        String.format(", shape=\"%s\"", nodeAttributes.get(Term.sym("shape")).toString())
    );

    return attributesBuilder.toString();
}

private void appendAttribute(StringBuilder attributesBuilder, Term nodeAttributes, String key, Function<Term, String> formatter) {
    if (nodeAttributes.asCollection().containsKey(Term.sym(key))) {
        attributesBuilder.append(formatter.apply(nodeAttributes));
    }
}

private void processEdges(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);

        String edgeConfig = buildEdgeConfig(edge, weights, labels);
        graphBuilder.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), edgeConfig));
    }
}

private String buildEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
    List<String> configParts = new ArrayList<>();

    addEdgeLabel(configParts, edge, weights, labels);

    return configParts.isEmpty() ? "" : String.format(" [%s]", String.join(", ", configParts));
}

private void addEdgeLabel(List<String> configParts, Term edge, SetTerm weights, SetTerm labels) {
    String weightLabel = getEdgeLabel(weights, edge);
    if (!weightLabel.isEmpty()) configParts.add(weightLabel);

    String additionalLabel = getEdgeLabel(labels, edge);
    if (!additionalLabel.isEmpty()) configParts.add(additionalLabel);
}

private String getEdgeLabel(SetTerm setTerm, Term edge) {
    if (setTerm != null) {
        Term label = setTerm.get(edge);
        return label != null ? label.toString() : "";
    }
    return "";
}