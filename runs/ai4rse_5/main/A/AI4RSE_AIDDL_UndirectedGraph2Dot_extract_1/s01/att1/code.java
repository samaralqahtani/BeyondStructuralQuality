public String extract(Term graph) {
    StringBuilder dot = new StringBuilder("graph {\n");
    Map<Term, Integer> nodeIds = new HashMap<>();

    SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
    SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);
    Term attributes = graph.get(GraphTerm.Attributes);

    appendNodes(dot, graph, attributes, nodeIds);
    appendEdges(dot, graph, weights, labels, nodeIds);

    return dot.append('}').toString();
}

private SetTerm getOptionalSet(Term graph, Term key) {
    return graph.asTuple().containsKey(key)
            ? graph.get(key).asSet()
            : null;
}

private void appendNodes(
        StringBuilder dot,
        Term graph,
        Term attributes,
        Map<Term, Integer> nodeIds) {

    int nodeId = 0;
    for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
        nodeId++;
        nodeIds.put(node, nodeId);

        Term nodeAttributes = attributes.get(node);
        String label = getNodeLabel(node, nodeAttributes);
        String configuration = getNodeConfiguration(nodeAttributes);

        dot.append(String.format(
                "  n%d [label=\"%s\"%s];\n",
                nodeId,
                label,
                configuration));
    }
}

private String getNodeLabel(Term node, Term attributes) {
    Term label = getAttribute(attributes, "label");

    if (label == null) {
        return node.toString();
    }

    return label.equals(CommonTerm.NIL) ? "" : label.toString();
}

private String getNodeConfiguration(Term attributes) {
    StringBuilder configuration = new StringBuilder();

    Term position = getAttribute(attributes, "pos");
    if (position != null) {
        configuration.append(String.format(
                ", pos=\"%d,%d!\"",
                position.get(0).getIntValue(),
                position.get(1).getIntValue()));
    }

    Term shape = getAttribute(attributes, "shape");
    if (shape != null) {
        configuration.append(String.format(
                ", shape=\"%s\"",
                shape));
    }

    return configuration.toString();
}

private Term getAttribute(Term attributes, String name) {
    if (attributes == null) {
        return null;
    }

    Term key = Term.sym(name);
    return attributes.asCollection().containsKey(key)
            ? attributes.get(key)
            : null;
}

private void appendEdges(
        StringBuilder dot,
        Term graph,
        SetTerm weights,
        SetTerm labels,
        Map<Term, Integer> nodeIds) {

    for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
        ListTerm endpoints = Term.list(edge.getSetCopy());
        Term source = endpoints.get(0);
        Term destination = endpoints.get(1);
        String configuration = getEdgeConfiguration(edge, weights, labels);

        dot.append(String.format(
                "  n%d -- n%d%s;\n",
                nodeIds.get(source),
                nodeIds.get(destination),
                configuration));
    }
}

private String getEdgeConfiguration(
        Term edge,
        SetTerm weights,
        SetTerm labels) {

    String label = joinEdgeLabels(
            getSetValue(weights, edge),
            getSetValue(labels, edge));

    return label.isEmpty()
            ? ""
            : String.format("[label=\"%s\"]", label);
}

private Term getSetValue(SetTerm values, Term key) {
    return values == null ? null : values.get(key);
}

private String joinEdgeLabels(Term weight, Term label) {
    StringBuilder result = new StringBuilder();

    if (weight != null) {
        result.append(weight);
    }

    if (label != null) {
        if (result.length() > 0) {
            result.append(", ");
        }
        result.append(label);
    }

    return result.toString();
}