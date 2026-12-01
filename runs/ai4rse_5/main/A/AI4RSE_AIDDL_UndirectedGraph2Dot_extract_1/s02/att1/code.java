public String extract(Term graph) {
    StringBuilder dot = new StringBuilder("graph {\n");
    Map<Term, Integer> nodeIds = new HashMap<>();

    SetTerm weights = getOptionalSet(graph, GraphTerm.Weights);
    SetTerm labels = getOptionalSet(graph, GraphTerm.Labels);
    Term attributes = graph.get(GraphTerm.Attributes);

    int nodeId = 0;
    for (Term node : graph.get(GraphTerm.Nodes).asCollection()) {
        nodeIds.put(node, ++nodeId);
        appendNode(dot, nodeId, node, attributes.get(node));
    }

    for (Term edge : graph.get(GraphTerm.Edges).asCollection()) {
        appendEdge(dot, edge, nodeIds, weights, labels);
    }

    return dot.append('}').toString();
}

private SetTerm getOptionalSet(Term graph, Term key) {
    return graph.asTuple().containsKey(key) ? graph.get(key).asSet() : null;
}

private void appendNode(StringBuilder dot, int nodeId, Term node, Term attributes) {
    dot.append("  n")
       .append(nodeId)
       .append(" [label=\"")
       .append(getNodeLabel(node, attributes))
       .append('"');

    appendPosition(dot, attributes);
    appendShape(dot, attributes);

    dot.append("];\n");
}

private String getNodeLabel(Term node, Term attributes) {
    Term label = getAttribute(attributes, "label");
    if (label == null) {
        return node.toString();
    }
    return label.equals(CommonTerm.NIL) ? "" : label.toString();
}

private void appendPosition(StringBuilder dot, Term attributes) {
    Term position = getAttribute(attributes, "pos");
    if (position == null) {
        return;
    }

    dot.append(", pos=\"")
       .append(position.get(0).getIntValue())
       .append(',')
       .append(position.get(1).getIntValue())
       .append("!\"");
}

private void appendShape(StringBuilder dot, Term attributes) {
    Term shape = getAttribute(attributes, "shape");
    if (shape != null) {
        dot.append(", shape=\"").append(shape).append('"');
    }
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

private void appendEdge(
        StringBuilder dot,
        Term edge,
        Map<Term, Integer> nodeIds,
        SetTerm weights,
        SetTerm labels) {

    ListTerm endpoints = Term.list(edge.getSetCopy());
    Term source = endpoints.get(0);
    Term destination = endpoints.get(1);
    String label = buildEdgeLabel(edge, weights, labels);

    dot.append("  n")
       .append(nodeIds.get(source))
       .append(" -- n")
       .append(nodeIds.get(destination));

    if (!label.isEmpty()) {
        dot.append("[label=\"").append(label).append("\"]");
    }

    dot.append(";\n");
}

private String buildEdgeLabel(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder label = new StringBuilder();
    appendEdgeLabelValue(label, weights, edge);
    appendEdgeLabelValue(label, labels, edge);
    return label.toString();
}

private void appendEdgeLabelValue(StringBuilder label, SetTerm values, Term edge) {
    if (values == null) {
        return;
    }

    Term value = values.get(edge);
    if (value == null) {
        return;
    }

    if (label.length() > 0) {
        label.append(", ");
    }
    label.append(value);
}