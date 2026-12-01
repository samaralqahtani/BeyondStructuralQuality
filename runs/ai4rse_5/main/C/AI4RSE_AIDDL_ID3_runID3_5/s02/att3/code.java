private Term runID3(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<Term> attNames,
        List<List<Term>> values) {
    Map<Term, ListTerm> labelPartitions =
            partition(examples, labelIdx, values.get(labelIdx));

    Set<Term> labels = nonEmptyLabels(labelPartitions);
    Term mostCommonLabel = mostCommonLabel(labels, labelPartitions);
    Term defaultLeaf = leafFor(labels, mostCommonLabel);

    if (attributes.isEmpty()
            || largestPartitionSize(labels, labelPartitions) == examples.size()) {
        return defaultLeaf;
    }

    int bestAttribute =
            bestAttribute(examples, labelIdx, attributes, values);
    List<Integer> remainingAttributes =
            remainingAttributes(attributes, bestAttribute);
    Map<Term, ListTerm> attributePartitions =
            partition(examples, bestAttribute, values.get(bestAttribute));

    List<TupleTerm> children = new ArrayList<TupleTerm>();
    values.get(bestAttribute).forEach(value -> {
        Term condition = Term.tuple(
                Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm matchingExamples = attributePartitions.get(value);
        Term subtree = matchingExamples.size() == 0
                ? defaultLeaf
                : runID3(matchingExamples, labelIdx, remainingAttributes,
                        attNames, values);

        children.add(Term.tuple(condition, subtree));
    });

    return Term.list(children);
}

private Set<Term> nonEmptyLabels(Map<Term, ListTerm> partitions) {
    Set<Term> labels = new LinkedHashSet<Term>(partitions.keySet());
    labels.removeIf(label -> partitions.get(label).size() == 0);
    return labels;
}

private Term mostCommonLabel(Set<Term> labels,
        Map<Term, ListTerm> partitions) {
    return labels.stream()
            .max((left, right) -> Integer.compare(
                    partitions.get(left).size(),
                    partitions.get(right).size()))
            .orElse(null);
}

private int largestPartitionSize(Set<Term> labels,
        Map<Term, ListTerm> partitions) {
    return labels.stream()
            .mapToInt(label -> partitions.get(label).size())
            .max()
            .orElse(0);
}

private Term leafFor(Set<Term> labels, Term mostCommonLabel) {
    return includeAllLeafes && labels.size() > 1
            ? Term.set(labels)
            : mostCommonLabel;
}

private int bestAttribute(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<List<Term>> values) {
    Map<Integer, Double> gains = new HashMap<Integer, Double>();
    attributes.forEach(attribute -> gains.put(attribute,
            information_gain(examples, attribute, labelIdx,
                    values.get(attribute))));

    return attributes.stream()
            .max((left, right) ->
                    Double.compare(gains.get(left), gains.get(right)))
            .get();
}

private List<Integer> remainingAttributes(List<Integer> attributes,
        int selectedAttribute) {
    List<Integer> remaining = new ArrayList<Integer>(attributes);
    remaining.removeIf(
            attribute -> attribute.intValue() == selectedAttribute);
    return remaining;
}