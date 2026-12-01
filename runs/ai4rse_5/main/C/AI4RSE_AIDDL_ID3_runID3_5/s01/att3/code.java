private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes,
                    List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> labelPartitions =
            partition(examples, labelIdx, values.get(labelIdx));
    Term defaultLeaf = createDefaultLeaf(labelPartitions);

    if (shouldCreateLeaf(examples, attributes, labelPartitions)) {
        return defaultLeaf;
    }

    int bestAttribute =
            selectBestAttribute(examples, labelIdx, attributes, values);
    List<Integer> remainingAttributes =
            withoutAttribute(attributes, bestAttribute);

    return createChildren(
            examples,
            labelIdx,
            bestAttribute,
            remainingAttributes,
            attNames,
            values,
            defaultLeaf);
}

private Term createDefaultLeaf(Map<Term, ListTerm> labelPartitions) {
    Set<Term> labels = new LinkedHashSet<Term>();
    Term mostCommonLabel = null;
    int largestPartitionSize = 0;

    for (Term label : labelPartitions.keySet()) {
        int size = labelPartitions.get(label).size();

        if (size > largestPartitionSize) {
            largestPartitionSize = size;
            mostCommonLabel = label;
        }
        if (size > 0) {
            labels.add(label);
        }
    }

    return includeAllLeafes && labels.size() > 1
            ? Term.set(labels)
            : mostCommonLabel;
}

private boolean shouldCreateLeaf(ListTerm examples,
                                 List<Integer> attributes,
                                 Map<Term, ListTerm> labelPartitions) {
    return attributes.isEmpty()
            || largestPartitionSize(labelPartitions) == examples.size();
}

private int largestPartitionSize(Map<Term, ListTerm> partitions) {
    int largest = 0;

    for (ListTerm partition : partitions.values()) {
        largest = Math.max(largest, partition.size());
    }

    return largest;
}

private int selectBestAttribute(ListTerm examples, int labelIdx,
                                List<Integer> attributes,
                                List<List<Term>> values) {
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

private List<Integer> withoutAttribute(List<Integer> attributes,
                                       int excludedAttribute) {
    List<Integer> remaining = new ArrayList<Integer>(attributes.size() - 1);

    for (Integer attribute : attributes) {
        if (attribute != excludedAttribute) {
            remaining.add(attribute);
        }
    }

    return remaining;
}

private Term createChildren(ListTerm examples, int labelIdx, int attribute,
                            List<Integer> remainingAttributes,
                            List<Term> attNames,
                            List<List<Term>> values,
                            Term defaultLeaf) {
    List<Term> attributeValues = values.get(attribute);
    Map<Term, ListTerm> partitions =
            partition(examples, attribute, attributeValues);
    List<TupleTerm> children = new ArrayList<TupleTerm>();

    for (Term value : attributeValues) {
        ListTerm matchingExamples = partitions.get(value);
        Term child = matchingExamples.isEmpty()
                ? defaultLeaf
                : runID3(matchingExamples, labelIdx, remainingAttributes,
                         attNames, values);

        children.add(Term.tuple(
                Term.tuple(Term.sym("="), attNames.get(attribute), value),
                child));
    }

    return Term.list(children);
}