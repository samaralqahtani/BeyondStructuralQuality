private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes,
        List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> labelPartitions =
            partition(examples, labelIdx, values.get(labelIdx));

    Set<Term> nonEmptyLabels = getNonEmptyLabels(labelPartitions);
    Term mostCommonLabel = getMostCommonLabel(labelPartitions);
    Term defaultLeaf = createLeaf(mostCommonLabel, nonEmptyLabels);

    if (attributes.isEmpty()
            || labelPartitions.get(mostCommonLabel).size() == examples.size()) {
        return defaultLeaf;
    }

    int bestAttribute = selectBestAttribute(
            examples, labelIdx, attributes, values);
    List<Integer> remainingAttributes =
            removeAttribute(attributes, bestAttribute);
    Map<Term, ListTerm> attributePartitions =
            partition(examples, bestAttribute, values.get(bestAttribute));

    List<TupleTerm> children = new ArrayList<TupleTerm>();
    for (Term value : values.get(bestAttribute)) {
        Term condition = Term.tuple(
                Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm matchingExamples = attributePartitions.get(value);

        Term child = matchingExamples.size() == 0
                ? defaultLeaf
                : runID3(matchingExamples, labelIdx, remainingAttributes,
                        attNames, values);

        children.add(Term.tuple(condition, child));
    }

    return Term.list(children);
}

private Set<Term> getNonEmptyLabels(Map<Term, ListTerm> partitions) {
    Set<Term> labels = new LinkedHashSet<Term>();
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        if (entry.getValue().size() > 0) {
            labels.add(entry.getKey());
        }
    }
    return labels;
}

private Term getMostCommonLabel(Map<Term, ListTerm> partitions) {
    int largestPartitionSize = 0;
    Term mostCommonLabel = null;

    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        int partitionSize = entry.getValue().size();
        if (partitionSize > largestPartitionSize) {
            largestPartitionSize = partitionSize;
            mostCommonLabel = entry.getKey();
        }
    }

    return mostCommonLabel;
}

private Term createLeaf(Term mostCommonLabel, Set<Term> nonEmptyLabels) {
    if (includeAllLeafes && nonEmptyLabels.size() > 1) {
        return Term.set(nonEmptyLabels);
    }
    return mostCommonLabel;
}

private int selectBestAttribute(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<List<Term>> values) {
    double highestGain = -1.0;
    int bestAttribute = -1;

    for (Integer attribute : attributes) {
        double gain = information_gain(
                examples, attribute, labelIdx, values.get(attribute));
        if (gain > highestGain) {
            highestGain = gain;
            bestAttribute = attribute;
        }
    }

    return bestAttribute;
}

private List<Integer> removeAttribute(List<Integer> attributes,
        int attributeToRemove) {
    List<Integer> remainingAttributes = new ArrayList<Integer>();
    for (Integer attribute : attributes) {
        if (attribute.intValue() != attributeToRemove) {
            remainingAttributes.add(attribute);
        }
    }
    return remainingAttributes;
}