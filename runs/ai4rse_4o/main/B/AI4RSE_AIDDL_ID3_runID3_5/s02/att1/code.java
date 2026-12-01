private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findLeftovers(partitions);

    if (shouldReturnLeafNode(attributes, examples, partitions, leftovers)) {
        return createLeafNode(leftovers, mostCommon);
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    List<TupleTerm> children = buildChildrenNodes(examples, labelIdx, attributes, attNames, values, bestAttribute, partitions, leftovers, mostCommon);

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

private Set<Term> findLeftovers(Map<Term, ListTerm> partitions) {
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
    return attributes.isEmpty() || maxPartitionSize == examples.size() || (includeAllLeafes && leftovers.size() > 1);
}

private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
    return includeAllLeafes && leftovers.size() > 1 ? Term.set(leftovers) : mostCommon;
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

private List<TupleTerm> buildChildrenNodes(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Map<Term, ListTerm> partitions, Set<Term> leftovers, Term mostCommon) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> bestAttributePartitions = partition(examples, bestAttribute, values.get(bestAttribute));

    for (Term value : values.get(bestAttribute)) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm partition = bestAttributePartitions.get(value);

        if (partition.isEmpty()) {
            Term leafNode = createLeafNode(leftovers, mostCommon);
            children.add(Term.tuple(condition, leafNode));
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
    for (Integer attribute : attributes) {
        if (attribute != excludeAttribute) {
            filteredAttributes.add(attribute);
        }
    }
    return filteredAttributes;
}