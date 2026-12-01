private Term runID3(ListTerm examples, int labelIdx, List<Integer> attributes,
		List<Term> attNames, List<List<Term>> values) {
	LabelSummary labels = summarizeLabels(examples, labelIdx, values);
	Term defaultLeaf = createLeaf(labels);

	if (attributes.isEmpty() || labels.mostCommonCount == examples.size()) {
		return defaultLeaf;
	}

	int selectedAttribute = selectBestAttribute(examples, labelIdx, attributes, values);
	Map<Term, ListTerm> attributePartitions =
			partition(examples, selectedAttribute, values.get(selectedAttribute));
	List<Integer> remainingAttributes =
			withoutAttribute(attributes, selectedAttribute);

	List<TupleTerm> children = new ArrayList<>();
	for (Term value : values.get(selectedAttribute)) {
		Term condition = Term.tuple(
				Term.sym("="),
				attNames.get(selectedAttribute),
				value);

		ListTerm matchingExamples = attributePartitions.get(value);
		Term child = matchingExamples.size() == 0
				? defaultLeaf
				: runID3(matchingExamples, labelIdx, remainingAttributes, attNames, values);

		children.add(Term.tuple(condition, child));
	}

	return Term.list(children);
}

private LabelSummary summarizeLabels(ListTerm examples, int labelIdx,
		List<List<Term>> values) {
	Map<Term, ListTerm> labelPartitions =
			partition(examples, labelIdx, values.get(labelIdx));

	Set<Term> presentLabels = new LinkedHashSet<>();
	Term mostCommonLabel = null;
	int mostCommonCount = 0;

	for (Map.Entry<Term, ListTerm> entry : labelPartitions.entrySet()) {
		int count = entry.getValue().size();
		if (count > mostCommonCount) {
			mostCommonCount = count;
			mostCommonLabel = entry.getKey();
		}
		if (count > 0) {
			presentLabels.add(entry.getKey());
		}
	}

	return new LabelSummary(presentLabels, mostCommonLabel, mostCommonCount);
}

private Term createLeaf(LabelSummary labels) {
	if (includeAllLeafes && labels.presentLabels.size() > 1) {
		return Term.set(labels.presentLabels);
	}
	return labels.mostCommonLabel;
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

private List<Integer> withoutAttribute(List<Integer> attributes,
		int excludedAttribute) {
	List<Integer> remaining = new ArrayList<>();
	for (Integer attribute : attributes) {
		if (attribute.intValue() != excludedAttribute) {
			remaining.add(attribute);
		}
	}
	return remaining;
}

private static final class LabelSummary {
	private final Set<Term> presentLabels;
	private final Term mostCommonLabel;
	private final int mostCommonCount;

	private LabelSummary(Set<Term> presentLabels, Term mostCommonLabel,
			int mostCommonCount) {
		this.presentLabels = presentLabels;
		this.mostCommonLabel = mostCommonLabel;
		this.mostCommonCount = mostCommonCount;
	}
}