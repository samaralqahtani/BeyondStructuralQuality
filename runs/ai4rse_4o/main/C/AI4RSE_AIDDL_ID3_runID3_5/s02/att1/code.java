private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
    Term mostCommon = findMostCommonLabel(partitions);
    Set<Term> leftovers = findLeftovers(partitions);

    if (shouldReturnLeaf(attributes, examples, partitions, mostCommon, leftovers)) {
        return includeAllLeafes && leftovers.size() > 1 ? Term.set(leftovers) : mostCommon;
    }

    int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
    return buildDecisionTree(examples, labelIdx, attributes, attNames, values, bestAttribute, mostCommon, leftovers);
}

private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
    Term mostCommon = null;
    int max = 0;
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        if (entry.getValue().size() > max) {
            max = entry.getValue().size();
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

private boolean shouldReturnLeaf(List<Integer> attributes, ListTerm examples, Map<Term, ListTerm> partitions, Term mostCommon, Set<Term> leftovers) {
    return attributes.isEmpty() || partitions.get(mostCommon).size() == examples.size();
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

private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values, int bestAttribute, Term mostCommon, Set<Term> leftovers) {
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
    return Term.list(children);
}

private List<Integer> filterAttributes(List<Integer> attributes, int excludedAttribute) {
    List<Integer> filteredAttributes = new ArrayList<>();
    for (Integer attIdx : attributes) {
        if (attIdx != excludedAttribute) {
            filteredAttributes.add(attIdx);
        }
    }
    return filteredAttributes;
}