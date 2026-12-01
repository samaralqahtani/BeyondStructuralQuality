public String extract(Term G) {
    StringBuilder sB = new StringBuilder();
    sB.append("graph {\n");

    Map<Term, Integer> nodeMap = new HashMap<>();
    int nextFree = 0;

    SetTerm weights = extractSetTerm(G, GraphTerm.Weights);
    SetTerm labels = extractSetTerm(G, GraphTerm.Labels);
    Term attributes = G.get(GraphTerm.Attributes);

    processNodes(G, sB, nodeMap, nextFree, attributes);
    processEdges(G, sB, nodeMap, weights, labels);

    sB.append("}");
    return sB.toString();
}

private SetTerm extractSetTerm(Term G, Term key) {
    return G.asTuple().containsKey(key) ? G.get(key).asSet() : null;
}

private void processNodes(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, int nextFree, Term attributes) {
    for (Term u : G.get(GraphTerm.Nodes).asCollection()) {
        Term nodeAttributes = attributes.get(u);
        nodeMap.put(u, ++nextFree);

        String additional = extractNodeAttributes(nodeAttributes);
        String label = extractNodeLabel(u, nodeAttributes);

        sB.append(String.format("  n%d [label=\"%s\"%s];\n", nextFree, label, additional));
    }
}

private String extractNodeAttributes(Term nodeAttributes) {
    if (nodeAttributes == null) return "";

    StringBuilder additional = new StringBuilder();
    if (nodeAttributes.asCollection().containsKey(Term.sym("pos"))) {
        Term pos = nodeAttributes.get(Term.sym("pos"));
        additional.append(String.format(", pos=\"%d,%d!\"", pos.get(0).getIntValue(), pos.get(1).getIntValue()));
    }
    if (nodeAttributes.asCollection().containsKey(Term.sym("shape"))) {
        additional.append(String.format(", shape=\"%s\"", nodeAttributes.get(Term.sym("shape")).toString()));
    }
    return additional.toString();
}

private String extractNodeLabel(Term u, Term nodeAttributes) {
    if (nodeAttributes == null || !nodeAttributes.asCollection().containsKey(Term.sym("label"))) {
        return u.toString();
    }

    Term labelTerm = nodeAttributes.get(Term.sym("label"));
    return labelTerm.equals(CommonTerm.NIL) ? "" : labelTerm.toString();
}

private void processEdges(Term G, StringBuilder sB, Map<Term, Integer> nodeMap, SetTerm weights, SetTerm labels) {
    for (Term e : G.get(GraphTerm.Edges).asCollection()) {
        ListTerm edgeNodes = Term.list(e.getSetCopy());
        Term source = edgeNodes.get(0);
        Term dest = edgeNodes.get(1);

        String config = extractEdgeConfig(e, weights, labels);
        sB.append(String.format("  n%d -- n%d%s;\n", nodeMap.get(source), nodeMap.get(dest), config));
    }
}

private String extractEdgeConfig(Term edge, SetTerm weights, SetTerm labels) {
    StringBuilder config = new StringBuilder();
    String labelStr = "";

    if (weights != null) {
        Term weight = weights.get(edge);
        if (weight != null) {
            labelStr += weight.toString();
        }
    }
    if (labels != null) {
        Term label = labels.get(edge);
        if (label != null) {
            if (!labelStr.isEmpty()) {
                labelStr += ", ";
            }
            labelStr += label.toString();
        }
    }
    if (!labelStr.isEmpty()) {
        config.append(String.format("label=\"%s\"", labelStr));
    }

    return config.length() > 0 ? "[" + config + "]" : "";
}