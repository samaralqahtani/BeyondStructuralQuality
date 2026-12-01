private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findNonEmptyPartitions(partitions);

    if (shouldReturnLeafNode(attributes, examples, partitions, leftovers)) {
        return includeAllLeafes && leftovers.size() > 1 ? Term.set(leftovers) : mostCommon;
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    List<TupleTerm> children = buildChildrenNodes(examples, labelIdx, attributes, attNames, values, bestAttribute, mostCommon, leftovers);

    return Term.list(children);
}

private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
    int max = 0;
    Term mostCommon = null;
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        if (entry.getValue().size() > max) {
            max = entry.getValue().size();
            mostCommon = entry.getKey();
        }
    }
    return mostCommon;
}

private Set<Term> findNonEmptyPartitions(Map<Term, ListTerm> partitions) {
    Set<Term> leftovers = new LinkedHashSet<>();
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        if (!entry.getValue().isEmpty()) {
            leftovers.add(entry.getKey());
        }
    }
    return leftovers;
}

private boolean shouldReturnLeafNode(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Set<Term> leftovers) {
    int maxPartitionSize = partitions.values().stream().mapToInt(ListTerm::size).max().orElse(0);
    return attributes.isEmpty() || maxPartitionSize == examples.size();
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

private List<TupleTerm> buildChildrenNodes(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Term mostCommon, Set<Term> leftovers) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute, values.get(bestAttribute));

    for (Term value : values.get(bestAttribute)) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm partition = attPartitions.get(value);

        if (partition.isEmpty()) {
            Term leaf = includeAllLeafes && leftovers.size() > 1 ? Term.set(leftovers) : mostCommon;
            children.add(Term.tuple(condition, leaf));
        } else {
            List<Integer> remainingAttributes = filterAttributes(attributes, bestAttribute);
            Term subTree = runID3(partition, labelIdx, remainingAttributes, attNames, values);
            children.add(Term.tuple(condition, subTree));
        }
    }
    return children;
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludeAttribute) {
    List<Integer> filteredAttributes = new ArrayList<>();
    for (Integer attIdx : attributes) {
        if (attIdx != excludeAttribute) {
            filteredAttributes.add(attIdx);
        }
    }
    return filteredAttributes;
}