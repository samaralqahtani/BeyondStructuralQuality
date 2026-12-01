private Term runID3(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<Term> attNames,
        List<List<Term>> values) {
    LabelSummary labels = summarizeLabels(
            partition(examples, labelIdx, values.get(labelIdx)));
    Term defaultLeaf = createLeaf(labels);

    if (isTerminalNode(examples, attributes, labels)) {
        return defaultLeaf;
    }

    int bestAttribute = selectBestAttribute(
            examples, labelIdx, attributes, values);
    List<Integer> remainingAttributes =
            remainingAttributes(attributes, bestAttribute);

    return createDecisionNode(
            examples, labelIdx, bestAttribute, remainingAttributes,
            attNames, values, defaultLeaf);
}

private LabelSummary summarizeLabels(Map<Term, ListTerm> partitions) {
    LabelSummary summary = new LabelSummary();

    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        int count = entry.getValue().size();

        if (count > summary.maxCount) {
            summary.maxCount = count;
            summary.mostCommon = entry.getKey();
        }
        if (count > 0) {
            summary.nonEmptyLabels.add(entry.getKey());
        }
    }

    return summary;
}

private Term createLeaf(LabelSummary labels) {
    if (!includeAllLeafes) {
        return labels.mostCommon;
    }
    if (labels.nonEmptyLabels.size() <= 1) {
        return labels.mostCommon;
    }
    return Term.set(labels.nonEmptyLabels);
}

private boolean isTerminalNode(ListTerm examples,
        List<Integer> attributes, LabelSummary labels) {
    return attributes.isEmpty() || labels.maxCount == examples.size();
}

private int selectBestAttribute(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<List<Term>> values) {
    int bestAttribute = -1;
    double bestGain = -1.0;

    for (Integer attribute : attributes) {
        double gain = information_gain(
                examples, attribute, labelIdx, values.get(attribute));
        if (gain > bestGain) {
            bestGain = gain;
            bestAttribute = attribute;
        }
    }

    return bestAttribute;
}

private List<Integer> remainingAttributes(
        List<Integer> attributes, int selectedAttribute) {
    List<Integer> remaining = new ArrayList<Integer>(attributes);
    remaining.remove(Integer.valueOf(selectedAttribute));
    return remaining;
}

private Term createDecisionNode(ListTerm examples, int labelIdx,
        int attribute, List<Integer> remainingAttributes,
        List<Term> attNames, List<List<Term>> values, Term defaultLeaf) {
    List<Term> attributeValues = values.get(attribute);
    Map<Term, ListTerm> partitions =
            partition(examples, attribute, attributeValues);
    List<TupleTerm> children = new ArrayList<TupleTerm>();

    for (Term value : attributeValues) {
        Term condition = Term.tuple(
                Term.sym("="), attNames.get(attribute), value);
        Term child = createChild(
                partitions.get(value), labelIdx, remainingAttributes,
                attNames, values, defaultLeaf);
        children.add(Term.tuple(condition, child));
    }

    return Term.list(children);
}

private Term createChild(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<Term> attNames,
        List<List<Term>> values, Term defaultLeaf) {
    if (examples.size() == 0) {
        return defaultLeaf;
    }
    return runID3(examples, labelIdx, attributes, attNames, values);
}

private static final class LabelSummary {
    private final Set<Term> nonEmptyLabels = new LinkedHashSet<Term>();
    private Term mostCommon;
    private int maxCount;
}