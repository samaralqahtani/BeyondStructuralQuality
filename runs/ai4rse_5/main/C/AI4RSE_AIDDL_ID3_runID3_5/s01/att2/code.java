private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes,
                    List<Term> attNames, List<List<Term>> values) {
    Map<Term, ListTerm> labelPartitions =
            partition(examples, labelIdx, values.get(labelIdx));

    Set<Term> labels = new LinkedHashSet<Term>();
    int largestPartitionSize = 0;
    Term mostCommonLabel = null;

    for (Map.Entry<Term, ListTerm> entry : labelPartitions.entrySet()) {
        int partitionSize = entry.getValue().size();

        if (partitionSize > largestPartitionSize) {
            largestPartitionSize = partitionSize;
            mostCommonLabel = entry.getKey();
        }
        if (partitionSize > 0) {
            labels.add(entry.getKey());
        }
    }

    Term defaultLeaf = includeAllLeafes && labels.size() > 1
            ? Term.set(labels)
            : mostCommonLabel;

    if (attributes.isEmpty() || largestPartitionSize == examples.size()) {
        return defaultLeaf;
    }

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

    List<Integer> remainingAttributes =
            new ArrayList<Integer>(attributes);
    remainingAttributes.remove(Integer.valueOf(bestAttribute));

    List<Term> attributeValues = values.get(bestAttribute);
    Map<Term, ListTerm> attributePartitions =
            partition(examples, bestAttribute, attributeValues);
    List<TupleTerm> children = new ArrayList<TupleTerm>();

    for (Term value : attributeValues) {
        Term condition = Term.tuple(
                Term.sym("="), attNames.get(bestAttribute), value);
        ListTerm matchingExamples = attributePartitions.get(value);

        Term child = matchingExamples.isEmpty()
                ? defaultLeaf
                : runID3(matchingExamples, labelIdx, remainingAttributes,
                         attNames, values);

        children.add(Term.tuple(condition, child));
    }

    return Term.list(children);
}