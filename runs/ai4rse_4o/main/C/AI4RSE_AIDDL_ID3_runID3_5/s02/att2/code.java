private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findLeftovers(partitions);

    if (isLeafNode(attributes, examples, partitions, mostCommon, leftovers)) {
        return createLeafNode(mostCommon, leftovers);
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    return constructDecisionTree(examples, labelIdx, attributes, attNames, values, bestAttribute, mostCommon, leftovers);
}

private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
    return partitions.entrySet().stream()
            .max((e1, e2) -> Integer.compare(e1.getValue().size(), e2.getValue().size()))
            .map(Map.Entry::getKey)
            .orElse(null);
}

private Set<Term> findLeftovers(Map<Term, ListTerm> partitions) {
    Set<Term> leftovers = new LinkedHashSet<>();
    partitions.forEach((key, value) -> {
        if (!value.isEmpty()) leftovers.add(key);
    });
    return leftovers;
}

private boolean isLeafNode(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Term mostCommon, Set<Term> leftovers) {
    return attributes.isEmpty() || partitions.getOrDefault(mostCommon, ListTerm.empty()).size() == examples.size();
}

private Term createLeafNode(Term mostCommon, Set<Term> leftovers) {
    if (includeAllLeafes && leftovers.size() > 1) {
        return Term.set(leftovers);
    }
    return mostCommon;
}

private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
    return attributes.stream()
            .max((attIdx1, attIdx2) -> Double.compare(
                    information_gain(examples, attIdx1, labelIdx, values.get(attIdx1)),
                    information_gain(examples, attIdx2, labelIdx, values.get(attIdx2))
            ))
            .orElse(-1);
}

private Term constructDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Term mostCommon, Set<Term> leftovers) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute, values.get(bestAttribute));

    for (Term value : values.get(bestAttribute)) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm partition = attPartitions.getOrDefault(value, ListTerm.empty());

        if (partition.isEmpty()) {
            children.add(Term.tuple(condition, createLeafNode(mostCommon, leftovers)));
        } else {
            List<Integer> remainingAttributes = filterAttributes(attributes, bestAttribute);
            Term subTree = runID3(partition, labelIdx, remainingAttributes, attNames, values);
            children.add(Term.tuple(condition, subTree));
        }
    }
    return Term.list(children);
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludedAttribute) {
    return attributes.stream()
            .filter(attIdx -> attIdx != excludedAttribute)
            .toList();
}