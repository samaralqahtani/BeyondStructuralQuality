private Term runID3(
		ListTerm examples,
		int labelIdx,
		List<Integer> attributes,
		List<Term> attNames,
		List<List<Term>> values) {

	Map<Term, ListTerm> labelPartitions =
			partition(examples, labelIdx, values.get(labelIdx));
	LabelSummary labelSummary = summarizeLabels(labelPartitions);

	if (shouldCreateLeaf(examples, attributes, labelSummary)) {
		return createLeaf(labelSummary);
	}

	int selectedAttribute = selectBestAttribute(
			examples, labelIdx, attributes, values);

	return createSubtree(
			examples,
			labelIdx,
			attributes,
			selectedAttribute,
			attNames,
			values,
			labelSummary);
}

private LabelSummary summarizeLabels(Map<Term, ListTerm> partitions) {
	int maximumCount = 0;
	Term mostCommon = null;
	Set<Term> presentLabels = new LinkedHashSet<>();

	for (Map.Entry<Term, ListTerm> partition : partitions.entrySet()) {
		int count = partition.getValue().size();

		if (count > maximumCount) {
			maximumCount = count;
			mostCommon = partition.getKey();
		}
		if (count > 0) {
			presentLabels.add(partition.getKey());
		}
	}

	return new LabelSummary(maximumCount, mostCommon, presentLabels);
}

private boolean shouldCreateLeaf(
		ListTerm examples,
		List<Integer> attributes,
		LabelSummary labelSummary) {

	return attributes.isEmpty()
			|| labelSummary.maximumCount == examples.size();
}

private Term createLeaf(LabelSummary labelSummary) {
	if (includeAllLeafes && labelSummary.presentLabels.size() > 1) {
		return Term.set(labelSummary.presentLabels);
	}
	return labelSummary.mostCommon;
}

private int selectBestAttribute(
		ListTerm examples,
		int labelIdx,
		List<Integer> attributes,
		List<List<Term>> values) {

	double maximumGain = -1.0;
	int selectedAttribute = -1;

	for (int attribute : attributes) {
		double gain = information_gain(
				examples,
				attribute,
				labelIdx,
				values.get(attribute));

		if (gain > maximumGain) {
			maximumGain = gain;
			selectedAttribute = attribute;
		}
	}

	return selectedAttribute;
}

private Term createSubtree(
		ListTerm examples,
		int labelIdx,
		List<Integer> attributes,
		int selectedAttribute,
		List<Term> attributeNames,
		List<List<Term>> values,
		LabelSummary labelSummary) {

	List<Term> attributeValues = values.get(selectedAttribute);
	Map<Term, ListTerm> partitions =
			partition(examples, selectedAttribute, attributeValues);
	List<Integer> remainingAttributes =
			withoutAttribute(attributes, selectedAttribute);
	List<TupleTerm> children = new ArrayList<>();

	for (Term value : attributeValues) {
		Term condition = Term.tuple(
				Term.sym("="),
				attributeNames.get(selectedAttribute),
				value);

		Term child = createChild(
				partitions.get(value),
				labelIdx,
				remainingAttributes,
				attributeNames,
				values,
				labelSummary);

		children.add(Term.tuple(condition, child));
	}

	return Term.list(children);
}

private Term createChild(
		ListTerm examples,
		int labelIdx,
		List<Integer> remainingAttributes,
		List<Term> attributeNames,
		List<List<Term>> values,
		LabelSummary labelSummary) {

	if (examples.isEmpty()) {
		return createLeaf(labelSummary);
	}

	return runID3(
			examples,
			labelIdx,
			remainingAttributes,
			attributeNames,
			values);
}

private List<Integer> withoutAttribute(
		List<Integer> attributes,
		int excludedAttribute) {

	List<Integer> remainingAttributes = new ArrayList<>(attributes.size() - 1);

	for (int attribute : attributes) {
		if (attribute != excludedAttribute) {
			remainingAttributes.add(attribute);
		}
	}

	return remainingAttributes;
}

private static final class LabelSummary {
	private final int maximumCount;
	private final Term mostCommon;
	private final Set<Term> presentLabels;

	private LabelSummary(
			int maximumCount,
			Term mostCommon,
			Set<Term> presentLabels) {

		this.maximumCount = maximumCount;
		this.mostCommon = mostCommon;
		this.presentLabels = presentLabels;
	}
}