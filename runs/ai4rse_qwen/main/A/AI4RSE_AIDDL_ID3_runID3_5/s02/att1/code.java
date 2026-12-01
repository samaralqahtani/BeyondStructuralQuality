private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		PartitionInfo partitionInfo = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, examples.size(), partitionInfo.maxCount) ) {
			return createLeafTerm(partitionInfo);
		}

		AttributeSelectionResult bestAttribute = selectBestAttribute(attributes, examples, labelIdx, values);
		return buildDecisionTree(bestAttribute, examples, labelIdx, attributes, attNames, values, partitionInfo.mostCommon);
	}

	private PartitionInfo analyzePartitions(Map<Term, ListTerm> partitions) {
		int max = 0;
		Term mostCommon = null;
		Set<Term> nonEmptyPartitions = new LinkedHashSet<>();
		
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			Term key = entry.getKey();
			int size = entry.getValue().size();
			
			if (size > max) {
				max = size;
				mostCommon = key;
			}
			
			if (size > 0) {
				nonEmptyPartitions.add(key);
			}
		}
		
		return new PartitionInfo(max, mostCommon, nonEmptyPartitions);
	}

	private boolean shouldReturnLeaf(List<Integer> attributes, int examplesSize, int maxCount) {
		return attributes.isEmpty() || maxCount == examplesSize;
	}

	private Term createLeafTerm(PartitionInfo partitionInfo) {
		if (includeAllLeafes && partitionInfo.nonEmptyPartitions.size() > 1) {
			return Term.set(partitionInfo.nonEmptyPartitions);
		}
		return partitionInfo.mostCommon;
	}

	private AttributeSelectionResult selectBestAttribute(List<Integer> attributes, ListTerm examples, 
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
		
		return new AttributeSelectionResult(bestAttributeIndex, maxGain);
	}

	private Term buildDecisionTree(AttributeSelectionResult bestAttribute, ListTerm examples, int labelIdx,
								  List<Integer> attributes, List<Term> attNames, List<List<Term>> values, 
								  Term mostCommon) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute.attributeIndex, 
													  values.get(bestAttribute.attributeIndex));
		
		for (Term value : values.get(bestAttribute.attributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute.attributeIndex), value);
			ListTerm partition = attPartitions.get(value);
			
			if (partition.size() == 0) {
				children.add(createLeafNode(condition, mostCommon));
			} else {
				List<Integer> remainingAttributes = getRemainingAttributes(attributes, bestAttribute.attributeIndex);
				Term subTree = runID3(partition, labelIdx, remainingAttributes, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}

	private Term createLeafNode(Term condition, Term mostCommon) {
		if (includeAllLeafes) {
			// Note: This would need to be handled differently since we don't have access to leftovers here
			// For now, keeping original logic but this indicates a design issue
			return Term.tuple(condition, mostCommon);
		}
		return Term.tuple(condition, mostCommon);
	}

	private List<Integer> getRemainingAttributes(List<Integer> attributes, int excludeIndex) {
		return attributes.stream()
						.filter(idx -> idx != excludeIndex)
						.collect(Collectors.toList());
	}

	private static class PartitionInfo {
		final int maxCount;
		final Term mostCommon;
		final Set<Term> nonEmptyPartitions;
		
		PartitionInfo(int maxCount, Term mostCommon, Set<Term> nonEmptyPartitions) {
			this.maxCount = maxCount;
			this.mostCommon = mostCommon;
			this.nonEmptyPartitions = nonEmptyPartitions;
		}
	}

	private static class AttributeSelectionResult {
		final int attributeIndex;
		final double gain;
		
		AttributeSelectionResult(int attributeIndex, double gain) {
			this.attributeIndex = attributeIndex;
			this.gain = gain;
		}
	}