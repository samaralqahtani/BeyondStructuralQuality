private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findNonEmptyLabels(partitions);

    if (shouldReturnLeafNode(attributes, examples, partitions, leftovers)) {
        return createLeafNode(leftovers, mostCommon);
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    return createDecisionNode(examples, labelIdx, attributes, attNames, values, bestAttribute, mostCommon, leftovers);
}

private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
    return partitions.entrySet().stream()
            .max(Comparator.comparingInt(entry -> entry.getValue().size()))
            .map(Map.Entry::getKey)
            .orElse(null);
}

private Set<Term> findNonEmptyLabels(Map<Term, ListTerm> partitions) {
    return partitions.entrySet().stream()
            .filter(entry -> !entry.getValue().isEmpty())
            .map(Map.Entry::getKey)
            .collect(Collectors.toCollection(LinkedHashSet::new));
}

private boolean shouldReturnLeafNode(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Set<Term> leftovers) {
    int max = partitions.values().stream().mapToInt(ListTerm::size).max().orElse(0);
    return attributes.isEmpty() || max == examples.size();
}

private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
    return (includeAllLeafes && leftovers.size() > 1) ? Term.set(leftovers) : mostCommon;
}

private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
    return attributes.stream()
            .max(Comparator.comparingDouble(attIdx -> information_gain(examples, attIdx, labelIdx, values.get(attIdx))))
            .orElse(-1);
}

private Term createDecisionNode(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Term mostCommon, Set<Term> leftovers) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute, values.get(bestAttribute));

    for (Term value : values.get(bestAttribute)) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm partition = attPartitions.getOrDefault(value, new ListTerm());

        if (partition.isEmpty()) {
            children.add(createLeafChild(condition, leftovers, mostCommon));
        } else {
            List<Integer> newAttributes = filterAttributes(attributes, bestAttribute);
            Term subTree = runID3(partition, labelIdx, newAttributes, attNames, values);
            children.add(Term.tuple(condition, subTree));
        }
    }
    return Term.list(children);
}

private TupleTerm createLeafChild(Term condition, Set<Term> leftovers, Term mostCommon) {
    return Term.tuple(condition, (includeAllLeafes && leftovers.size() > 1) ? Term.set(leftovers) : mostCommon);
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludeAttribute) {
    return attributes.stream()
            .filter(attribute -> attribute != excludeAttribute)
            .collect(Collectors.toList());
}