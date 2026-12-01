public String extract(Term G) {
    StringBuilder graphBuilder = new StringBuilder("graph {\n");

    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFreeNodeId = 0;

    SetTerm weights = getOptionalSetTerm(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    nextFreeNodeId = appendNodes(G, graphBuilder, nodeMap, nextFreeNodeId, attributes);
    appendEdges(G, graphBuilder, nodeMap, weights, labels);

    graphBuilder.append("}");
    return graphBuilder.toString();
}

private SetTerm getOptionalSetTerm(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private int appendNodes(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, int nextFreeNodeId, Term attributes) {
    for (Term node : G.get(GraphTerm.Nodes).asCollection()) {
        int nodeId = ++nextFreeNodeId;
        nodeMap.put(node, nodeId);

        Term nodeAttributes = attributes != null ? attributes.get(node) : null;
        String label = getNodeLabel(node, nodeAttributes);
        String additionalAttributes = getNodeAdditionalAttributes(nodeAttributes);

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

private String getNodeAdditionalAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder additionalAttributes = new StringBuilder();

    appendAttribute(nodeAttributes, Term.sym("pos"), pos -> {
        Term x = pos.get(0);
        Term y = pos.get(1);
        return String.format(", pos=\"%d,%d!\"", x.getIntValue(), y.getIntValue());
    }, additionalAttributes);

    appendAttribute(nodeAttributes, Term.sym("shape"), shape -> String.format(", shape=\"%s\"", shape.toString()), additionalAttributes);

    return additionalAttributes.toString();
}

private void appendAttribute(Term attributes, Term key, java.util.function.Function<Term, String> formatter, StringBuilder builder) {
    if (attributes.asCollection().containsKey(key)) {
        builder.append(formatter.apply(attributes.get(key)));
    }
}

private void appendEdges(Term G, StringBuilder graphBuilder, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    for (Term edge : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(edge.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);

        String edgeAttributes = getEdgeAttributes(edge, weights, labels);
        graphBuilder.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), edgeAttributes));
    }
}

private String getEdgeAttributes(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder attributesBuilder = new StringBuilder();

    appendEdgeAttribute(edge, weights, attributesBuilder);
    appendEdgeAttribute(edge, labels, attributesBuilder);

    if (attributesBuilder.length() > 0) {
        return String.format(" [label=\"%s\"]", attributesBuilder.toString());
    }
    return "";
}

private void appendEdgeAttribute(Term edge, SetTerm attributeSet, StringBuilder builder) {
    if (attributeSet != null) {
        Term attribute = attributeSet.get(edge);
        if (attribute != null) {
            if (builder.length() > 0) builder.append(", ");
            builder.append(attribute.toString());
        }
    }
}