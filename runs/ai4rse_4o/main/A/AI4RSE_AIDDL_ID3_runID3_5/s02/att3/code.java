private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findNonEmptyLabels(partitions);

    if (isLeafNode(attributes, examples, partitions, leftovers)) {
        return createLeafNode(leftovers, mostCommon);
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    return buildDecisionTree(examples, labelIdx, attributes, attNames, values, bestAttribute, mostCommon, leftovers);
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

private boolean isLeafNode(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Set<Term> leftovers) {
    boolean allExamplesSameLabel = partitions.values().stream().anyMatch(list -> list.size() == examples.size());
    boolean multipleLeftovers = includeAllLeafes && leftovers.size() > 1;
    return attributes.isEmpty() || allExamplesSameLabel || multipleLeftovers;
}

private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
    return (includeAllLeafes && leftovers.size() > 1) ? Term.set(leftovers) : mostCommon;
}

private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
    return attributes.stream()
            .max(Comparator.comparingDouble(attIdx -> information_gain(examples, attIdx, labelIdx, values.get(attIdx))))
            .orElse(-1);
}

private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Term mostCommon, Set<Term> leftovers) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute, values.get(bestAttribute));

    values.get(bestAttribute).forEach(value -> {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm partition = attPartitions.getOrDefault(value, new ListTerm());

        if (partition.isEmpty()) {
            children.add(createLeafChild(condition, leftovers, mostCommon));
        } else {
            List<Integer> newAttributes = filterAttributes(attributes, bestAttribute);
            Term subTree = runID3(partition, labelIdx, newAttributes, attNames, values);
            children.add(Term.tuple(condition, subTree));
        }
    });

    return Term.list(children);
}

private TupleTerm createLeafChild(Term condition, Set<Term> leftovers, Term mostCommon) {
    Term leafValue = (includeAllLeafes && leftovers.size() > 1) ? Term.set(leftovers) : mostCommon;
    return Term.tuple(condition, leafValue);
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludedAttribute) {
    return attributes.stream()
            .filter(attribute -> attribute != excludedAttribute)
            .collect(Collectors.toList());
}