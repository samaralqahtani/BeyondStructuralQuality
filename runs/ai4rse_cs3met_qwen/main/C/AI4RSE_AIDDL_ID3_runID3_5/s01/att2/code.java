private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionResult partitionResult = findMostCommonAndLeftovers(partitions);
		
		if (shouldReturnAsLeaf(attributes, partitionResult, examples.size())) {
			return createLeafValue(partitionResult.leftovers, partitionResult.mostCommon);
		}

		BestAttributeResult bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttribute.attributeIndex, examples, labelIdx, attributes, 
							   attNames, values, partitionResult.mostCommon, partitionResult.leftovers);
	}
	
	private PartitionResult findMostCommonAndLeftovers(Map<Term, ListTerm> partitions) {
		Set<Term> leftovers = new LinkedHashSet<>();
		int maxCount = 0;
		Term mostCommon = null;
		
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			int size = entry.getValue().size();
			if (size > maxCount) {
				maxCount = size;
				mostCommon = entry.getKey();
			}
			if (size > 0) {
				leftovers.add(entry.getKey());
			}
		}
		
		return new PartitionResult(leftovers, mostCommon, maxCount);
	}
	
	private boolean shouldReturnAsLeaf(List<Integer> attributes, PartitionResult partitionResult, int examplesSize) {
		return attributes.isEmpty() || partitionResult.maxCount == examplesSize;
	}
	
	private Term createLeafValue(Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.set(leftovers);
		}
		return mostCommon;
	}
	
	private BestAttributeResult findBestAttribute(List<Integer> attributes, ListTerm examples, 
												 int labelIdx, List<List<Term>> values) {
		double maxGain = -1.0;
		int bestAttributeIndex = -1;
		
		for (int attributeIndex : attributes) {
			double gain = information_gain(examples, attributeIndex, labelIdx, values.get(attributeIndex));
			if (gain > maxGain) {
				maxGain = gain;
				bestAttributeIndex = attributeIndex;
			}
		}
		
		return new BestAttributeResult(bestAttributeIndex, maxGain);
	}
	
	private Term buildDecisionTree(int selectedAttributeIndex, ListTerm examples, int labelIdx, 
								  List<Integer> attributes, List<Term> attNames, List<List<Term>> values,
								  Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attributePartitions = partition(examples, selectedAttributeIndex, 
														   values.get(selectedAttributeIndex));
		
		for (Term value : values.get(selectedAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(selectedAttributeIndex), value);
			ListTerm partition = attributePartitions.get(value);
			
			if (partition.size() == 0) {
				children.add(createLeafNode(condition, leftovers, mostCommon));
			} else {
				Term subTree = buildSubtree(selectedAttributeIndex, attributes, partition, 
										  labelIdx, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}
	
	private TupleTerm createLeafNode(Term condition, Set<Term> leftovers, Term mostCommon) {
		Term leafValue = (includeAllLeafes && leftovers.size() > 1) ? 
						 Term.set(leftovers) : mostCommon;
		return Term.tuple(condition, leafValue);
	}
	
	private Term buildSubtree(int selectedAttributeIndex, List<Integer> attributes, ListTerm partition,
							 int labelIdx, List<Term> attNames, List<List<Term>> values) {
		List<Integer> remainingAttributes = new ArrayList<>();
		for (int attributeIndex : attributes) {
			if (attributeIndex != selectedAttributeIndex) {
				remainingAttributes.add(attributeIndex);
			}
		}
		return runID3(partition, labelIdx, remainingAttributes, attNames, values);
	}
	
	private static class PartitionResult {
		final Set<Term> leftovers;
		final Term mostCommon;
		final int maxCount;
		
		PartitionResult(Set<Term> leftovers, Term mostCommon, int maxCount) {
			this.leftovers = leftovers;
			this.mostCommon = mostCommon;
			this.maxCount = maxCount;
		}
	}
	
	private static class BestAttributeResult {
		final int attributeIndex;
		final double gain;
		
		BestAttributeResult(int attributeIndex, double gain) {
			this.attributeIndex = attributeIndex;
			this.gain = gain;
		}
	}