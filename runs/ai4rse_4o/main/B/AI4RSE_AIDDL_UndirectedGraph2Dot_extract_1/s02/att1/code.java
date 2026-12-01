public String extract(Term G) {
    StringBuilder sB = new StringBuilder("graph {\n");
    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFree = 0;

    SetTerm weights = getOptionalSet(G, GraphTerm.Weights);
    SetTerm labels = getOptionalSet(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    processNodes(G, sB, nodeMap, attributes, nextFree);
    processEdges(G, sB, nodeMap, weights, labels);

    sB.append("}");
    return sB.toString();
}

private SetTerm getOptionalSet(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private void processNodes(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, Term attributes, int nextFree) {
    for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
        Term nodeAttributes = attributes.get(u);
        nodeMap.put(u, ++nextFree);

        String additional = buildNodeAttributes(nodeAttributes);
        String label = extractNodeLabel(u, nodeAttributes);

        sB.append(String.format("  n%d [label=\"%s\"%s];\n", nextFree, label, additional));
    }
}

private String buildNodeAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder additional = new StringBuilder();
    appendPositionAttribute(nodeAttributes, additional);
    appendShapeAttribute(nodeAttributes, additional);

    return additional.toString();
}

private void appendPositionAttribute(Term nodeAttributes, StringBuilder additional) {
    if (nodeAttributes.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttributes.get(Term.sym("pos"));
        additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
}

private void appendShapeAttribute(Term nodeAttributes, StringBuilder additional) {
    if (nodeAttributes.asCollection().containsKey(Term.sym("shape"))) {
        additional.append(String.format(", shape=\"%s\"", nodeAttributes.get(Term.sym("shape")).toString()));
    }
}

private String extractNodeLabel(Term u, Term nodeAttributes) {
    if (nodeAttributes != null && nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        Term labelTerm = nodeAttributes.get(Term.sym("label"));
        return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
    }
    return u.toString();
}

private void processEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    for (Term e : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(e.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);

        String config = buildEdgeConfig(e, weights, labels);
        sB.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), config));
    }
}

private String buildEdgeConfig(Term e, SetTerm weights, SetTerm labels) {
    StringBuilder config = new StringBuilder();
    String labelStr = buildEdgeLabel(e, weights, labels);

    if (!labelStr.isEmpty()) {
        config.append(String.format("[label=\"%s\"]", labelStr));
    }

    return config.toString();
}

private String buildEdgeLabel(Term e, SetTerm weights, SetTerm labels) {
    StringBuilder labelStr = new StringBuilder();

    appendWeightLabel(e, weights, labelStr);
    appendCustomLabel(e, labels, labelStr);

    return labelStr.toString();
}

private void appendWeightLabel(Term e, SetTerm weights, StringBuilder labelStr) {
    if (weights != null) {
        Term weight = weights.get(e);
        if (weight != null) {
            labelStr.append(weight.toString());
        }
    }
}

private void appendCustomLabel(Term e, SetTerm labels, StringBuilder labelStr) {
    if (labels != null) {
        Term label = labels.get(e);
        if (label != null) {
            if (labelStr.length() > 0) {
                labelStr.append(", ");
            }
            labelStr.append(label.toString());
        }
    }
}