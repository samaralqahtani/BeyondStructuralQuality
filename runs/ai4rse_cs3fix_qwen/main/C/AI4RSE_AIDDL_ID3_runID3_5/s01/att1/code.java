private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionResult partitionResult = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(partitionResult, leftovers);
		}

		AttributeSelectionResult attrSelection = selectBestAttribute(examples, attributes, labelIdx, values);
		
		return buildDecisionTree(examples, labelIdx, attributes, attNames, values, 
								attrSelection.bestAttributeIndex, partitionResult.mostCommonValue, partitionResult.leftovers);
	}
	
	private static class PartitionResult {
		final Set<Term> leftovers;
		final Term mostCommonValue;
		final int maxCount;
		
		PartitionResult(Set<Term> leftovers, Term mostCommonValue, int maxCount) {
			this.leftovers = leftovers;
			this.mostCommonValue = mostCommonValue;
			this.maxCount = maxCount;
		}
	}
	
	private static class AttributeSelectionResult {
		final double maxGain;
		final int bestAttributeIndex;
		
		AttributeSelectionResult(double maxGain, int bestAttributeIndex) {
			this.maxGain = maxGain;
			this.bestAttributeIndex = bestAttributeIndex;
		}
	}
	
	private PartitionResult analyzePartitions(Map<Term, ListTerm> partitions) {
		Set<Term> leftovers = new LinkedHashSet<>();
		int max = 0;
		Term mostCommon = null;
		
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			int size = entry.getValue().size();
			if (size > max) {
				max = size;
				mostCommon = entry.getKey();
			}
			if (size > 0) {
				leftovers.add(entry.getKey());
			}
		}
		
		return new PartitionResult(leftovers, mostCommon, max);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(PartitionResult partitionResult, Set<Term> leftovers) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.set(leftovers);
		}
		return partitionResult.mostCommonValue;
	}
	
	private AttributeSelectionResult selectBestAttribute(ListTerm examples, List<Integer> attributes, 
														int labelIdx, List<List<Term>> values) {
		double maxGain = -1.0;
		int bestAttributeIndex = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > maxGain) {
				maxGain = gain;
				bestAttributeIndex = attIdx;
			}
		}
		
		return new AttributeSelectionResult(maxGain, bestAttributeIndex);
	}
	
	private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames,
								  List<List<Term>> values, int bestAttributeIndex, Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term v : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if (attPartitions.get(v).size() == 0) {
				Term leafValue = (includeAllLeafes && leftovers.size() > 1) ? 
								Term.set(leftovers) : mostCommon;
				children.add(Term.tuple(condition, leafValue));
			} else {
				List<Integer> newAttributes = createNewAttributesList(attributes, bestAttributeIndex);
				Term subTree = runID3(attPartitions.get(v), labelIdx, newAttributes, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}
	
	private List<Integer> createNewAttributesList(List<Integer> attributes, int excludeIndex) {
		List<Integer> newAttributes = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != excludeIndex) {
				newAttributes.add(idx);
			}
		}
		return newAttributes;
	}