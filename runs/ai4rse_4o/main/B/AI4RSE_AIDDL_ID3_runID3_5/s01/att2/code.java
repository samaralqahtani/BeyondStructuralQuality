private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findLeftovers(partitions);

    if (isLeafNode(attributes, examples, partitions, leftovers)) {
        return createLeafNode(leftovers, mostCommon);
    }

    int bestAttribute = selectBestAttribute(examples, attributes, labelIdx, values);
    return createDecisionNode(examples, labelIdx, attributes, attNames, values, leftovers, mostCommon, bestAttribute);
}

private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
    return partitions.entrySet().stream()
            .max((entry1, entry2) -> Integer.compare(entry1.getValue().size(), entry2.getValue().size()))
            .map(Map.Entry::getKey)
            .orElse(null);
}

private Set<Term> findLeftovers(Map<Term, ListTerm> partitions) {
    Set<Term> leftovers = new LinkedHashSet<>();
    partitions.forEach((key, value) -> {
        if (!value.isEmpty()) {
            leftovers.add(key);
        }
    });
    return leftovers;
}

private boolean isLeafNode(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Set<Term> leftovers) {
    int maxPartitionSize = partitions.values().stream().mapToInt(ListTerm::size).max().orElse(0);
    return attributes.isEmpty() || maxPartitionSize == examples.size();
}

private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
    if (includeAllLeafes && leftovers.size() > 1) {
        return Term.set(leftovers);
    }
    return mostCommon;
}

private int selectBestAttribute(ListTerm examples, List<Integer> attributes, int labelIdx, List<List<Term>> values) {
    return attributes.stream()
            .max((attIdx1, attIdx2) -> Double.compare(
                    information_gain(examples, attIdx1, labelIdx, values.get(attIdx1)),
                    information_gain(examples, attIdx2, labelIdx, values.get(attIdx2))
            ))
            .orElse(-1);
}

private Term createDecisionNode(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values,
                                Set<Term> leftovers, Term mostCommon, int bestAttribute) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute, values.get(bestAttribute));

    for (Term value : values.get(bestAttribute)) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm partition = attPartitions.get(value);

        if (partition.isEmpty()) {
            children.add(Term.tuple(condition, createLeafNode(leftovers, mostCommon)));
        } else {
            List<Integer> newAttributes = filterAttributes(attributes, bestAttribute);
            Term subTree = runID3(partition, labelIdx, newAttributes, attNames, values);
            children.add(Term.tuple(condition, subTree));
        }
    }
    return Term.list(children);
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludeAttribute) {
    return attributes.stream()
            .filter(attribute -> attribute != excludeAttribute)
            .toList();
}