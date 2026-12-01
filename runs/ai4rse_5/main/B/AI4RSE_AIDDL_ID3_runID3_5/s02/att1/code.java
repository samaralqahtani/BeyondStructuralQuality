private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes,
        List<Term> attNames, List<List<Term>> values) {
    LabelSummary labels = summarizeLabels(
            partition(examples, labelIdx, values.get(labelIdx)));

    if (attributes.isEmpty() || labels.maxCount == examples.size()) {
        return createLeaf(labels);
    }

    int selectedAttribute = selectBestAttribute(
            examples, labelIdx, attributes, values);
    List<Integer> remainingAttributes = removeAttribute(
            attributes, selectedAttribute);

    return buildChildren(
            examples,
            labelIdx,
            remainingAttributes,
            attNames,
            values,
            selectedAttribute,
            labels);
}

private LabelSummary summarizeLabels(Map<Term, ListTerm> partitions) {
    int maxCount = 0;
    Term mostCommon = null;
    Set<Term> nonEmptyLabels = new LinkedHashSet<Term>();

    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        int count = entry.getValue().size();

        if (count > maxCount) {
            maxCount = count;
            mostCommon = entry.getKey();
        }
        if (count > 0) {
            nonEmptyLabels.add(entry.getKey());
        }
    }

    return new LabelSummary(maxCount, mostCommon, nonEmptyLabels);
}

private int selectBestAttribute(ListTerm examples, int labelIdx,
        List<Integer> attributes, List<List<Term>> values) {
    double maxGain = -1.0;
    int selectedAttribute = -1;

    for (Integer attribute : attributes) {
        double gain = information_gain(
                examples, attribute, labelIdx, values.get(attribute));

        if (gain > maxGain) {
            maxGain = gain;
            selectedAttribute = attribute;
        }
    }

    return selectedAttribute;
}

private List<Integer> removeAttribute(List<Integer> attributes,
        int selectedAttribute) {
    List<Integer> remaining = new ArrayList<Integer>();

    for (Integer attribute : attributes) {
        if (attribute != selectedAttribute) {
            remaining.add(attribute);
        }
    }

    return remaining;
}

private Term buildChildren(ListTerm examples, int labelIdx,
        List<Integer> remainingAttributes, List<Term> attNames,
        List<List<Term>> values, int selectedAttribute,
        LabelSummary labels) {
    List<TupleTerm> children = new ArrayList<TupleTerm>();
    List<Term> attributeValues = values.get(selectedAttribute);
    Map<Term, ListTerm> partitions = partition(
            examples, selectedAttribute, attributeValues);

    for (Term value : attributeValues) {
        Term condition = Term.tuple(
                Term.sym("="), attNames.get(selectedAttribute), value);
        ListTerm matchingExamples = partitions.get(value);
        Term result = matchingExamples.size() == 0
                ? createLeaf(labels)
                : runID3(matchingExamples, labelIdx, remainingAttributes,
                        attNames, values);

        children.add(Term.tuple(condition, result));
    }

    return Term.list(children);
}

private Term createLeaf(LabelSummary labels) {
    if (includeAllLeafes && labels.nonEmptyLabels.size() > 1) {
        return Term.set(labels.nonEmptyLabels);
    }
    return labels.mostCommon;
}

private static final class LabelSummary {
    private final int maxCount;
    private final Term mostCommon;
    private final Set<Term> nonEmptyLabels;

    private LabelSummary(int maxCount, Term mostCommon,
            Set<Term> nonEmptyLabels) {
        this.maxCount = maxCount;
        this.mostCommon = mostCommon;
        this.nonEmptyLabels = nonEmptyLabels;
    }
}