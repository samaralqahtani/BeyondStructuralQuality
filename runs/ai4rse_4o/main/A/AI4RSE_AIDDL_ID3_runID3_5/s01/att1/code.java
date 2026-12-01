private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findNonEmptyLabels(partitions);

    if (shouldReturnLeafNode(attributes, examples, partitions, leftovers)) {
        return createLeafNode(leftovers, mostCommon);
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    List<TupleTerm> children = createChildrenNodes(examples, labelIdx, attributes, attNames, values, bestAttribute, mostCommon, leftovers);

    return Term.list(children);
}

private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
    int max = 0;
    Term mostCommon = null;
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        int size = entry.getValue().size();
        if (size > max) {
            max = size;
            mostCommon = entry.getKey();
        }
    }
    return mostCommon;
}

private Set<Term> findNonEmptyLabels(Map<Term, ListTerm> partitions) {
    Set<Term> leftovers = new LinkedHashSet<>();
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        if (!entry.getValue().isEmpty()) {
            leftovers.add(entry.getKey());
        }
    }
    return leftovers;
}

private boolean shouldReturnLeafNode(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Set<Term> leftovers) {
    int max = partitions.values().stream().mapToInt(ListTerm::size).max().orElse(0);
    return attributes.isEmpty() || max == examples.size();
}

private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
    if (includeAllLeafes && leftovers.size() > 1) {
        return Term.set(leftovers);
    }
    return mostCommon;
}

private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
    double maxGain = -1.0;
    int bestAttribute = -1;
    for (Integer attIdx : attributes) {
        double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
        if (gain > maxGain) {
            maxGain = gain;
            bestAttribute = attIdx;
        }
    }
    return bestAttribute;
}

private List<TupleTerm> createChildrenNodes(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Term mostCommon, Set<Term> leftovers) {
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
    return children;
}

private TupleTerm createLeafChild(Term condition, Set<Term> leftovers, Term mostCommon) {
    if (includeAllLeafes && leftovers.size() > 1) {
        return Term.tuple(condition, Term.set(leftovers));
    }
    return Term.tuple(condition, mostCommon);
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludeAttribute) {
    List<Integer> filteredAttributes = new ArrayList<>();
    for (Integer attribute : attributes) {
        if (attribute != excludeAttribute) {
            filteredAttributes.add(attribute);
        }
    }
    return filteredAttributes;
}