private Term runID3(
		ListTerm examples,
		int labelIdx,
		List<Integer> attributes,
		List<Term> attNames,
		List<List<Term>> values) {

	Map<Term, ListTerm> labelPartitions =
			partition(examples, labelIdx, values.get(labelIdx));
	LabelSummary labelSummary = summarizeLabels(labelPartitions);

	if (attributes.isEmpty() || labelSummary.maxCount == examples.size()) {
		return createLeaf(labelSummary);
	}

	int selectedAttribute = selectBestAttribute(
			examples, attributes, labelIdx, values);
	List<Integer> remainingAttributes =
			withoutAttribute(attributes, selectedAttribute);

	return createDecisionNode(
			examples,
			labelIdx,
			selectedAttribute,
			remainingAttributes,
			attNames,
			values,
			labelSummary);
}

private LabelSummary summarizeLabels(Map<Term, ListTerm> partitions) {
	int maxCount = 0;
	Term mostCommon = null;
	Set<Term> nonEmptyLabels = new LinkedHashSet<>();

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

	return new LabelSummary(mostCommon, maxCount, nonEmptyLabels);
}

private Term createLeaf(LabelSummary summary) {
	if (includeAllLeafes && summary.nonEmptyLabels.size() > 1) {
		return Term.set(summary.nonEmptyLabels);
	}
	return summary.mostCommon;
}

private int selectBestAttribute(
		ListTerm examples,
		List<Integer> attributes,
		int labelIdx,
		List<List<Term>> values) {

	int bestAttribute = attributes.get(0);
	double bestGain = information_gain(
			examples,
			bestAttribute,
			labelIdx,
			values.get(bestAttribute));

	for (int i = 1; i < attributes.size(); i++) {
		int attribute = attributes.get(i);
		double gain = information_gain(
				examples,
				attribute,
				labelIdx,
				values.get(attribute));

		if (gain > bestGain) {
			bestGain = gain;
			bestAttribute = attribute;
		}
	}

	return bestAttribute;
}

private List<Integer> withoutAttribute(
		List<Integer> attributes,
		int excludedAttribute) {

	List<Integer> remaining = new ArrayList<>(attributes);
	remaining.remove(Integer.valueOf(excludedAttribute));
	return remaining;
}

private Term createDecisionNode(
		ListTerm examples,
		int labelIdx,
		int selectedAttribute,
		List<Integer> remainingAttributes,
		List<Term> attributeNames,
		List<List<Term>> values,
		LabelSummary labelSummary) {

	List<TupleTerm> children = new ArrayList<>();
	List<Term> attributeValues = values.get(selectedAttribute);
	Map<Term, ListTerm> partitions =
			partition(examples, selectedAttribute, attributeValues);

	for (Term value : attributeValues) {
		Term condition = Term.tuple(
				Term.sym("="),
				attributeNames.get(selectedAttribute),
				value);

		ListTerm partition = partitions.get(value);
		Term child = partition.isEmpty()
				? createLeaf(labelSummary)
				: runID3(
						partition,
						labelIdx,
						remainingAttributes,
						attributeNames,
						values);

		children.add(Term.tuple(condition, child));
	}

	return Term.list(children);
}

private static final class LabelSummary {
	private final Term mostCommon;
	private final int maxCount;
	private final Set<Term> nonEmptyLabels;

	private LabelSummary(
			Term mostCommon,
			int maxCount,
			Set<Term> nonEmptyLabels) {
		this.mostCommon = mostCommon;
		this.maxCount = maxCount;
		this.nonEmptyLabels = nonEmptyLabels;
	}
}