private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		PartitionInfo partitionInfo = getPartitionInfo(partitions);
		
		if (shouldReturnLeaf(attributes, partitionInfo.maxCount, examples.size())) {
			return createLeafValue(partitionInfo, examples);
		}

		int bestAttributeIndex = selectBestAttribute(attributes, examples, labelIdx, values);
		return buildDecisionTree(bestAttributeIndex, examples, labelIdx, attributes, attNames, values, partitionInfo.mostCommon, partitionInfo.leftovers);
	}
	
	private PartitionInfo getPartitionInfo(Map<Term, ListTerm> partitions) {
		Set<Term> leftovers = new LinkedHashSet<>();
		int maxCount = 0;
		Term mostCommon = null;
		
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			ListTerm partition = entry.getValue();
			int size = partition.size();
			
			if (size > maxCount) {
				maxCount = size;
				mostCommon = entry.getKey();
			}
			
			if (size > 0) {
				leftovers.add(entry.getKey());
			}
		}
		
		return new PartitionInfo(leftovers, mostCommon, maxCount);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int maxCount, int examplesSize) {
		return attributes.isEmpty() || maxCount == examplesSize;
	}
	
	private Term createLeafValue(PartitionInfo partitionInfo, ListTerm examples) {
		if (includeAllLeafes && partitionInfo.leftovers.size() > 1) {
			return Term.set(partitionInfo.leftovers);
		}
		return partitionInfo.mostCommon;
	}
	
	private int selectBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double maxGain = -1.0;
		int bestAttributeIndex = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > maxGain) {
				maxGain = gain;
				bestAttributeIndex = attIdx;
			}
		}
		
		return bestAttributeIndex;
	}
	
	private Term buildDecisionTree(int bestAttributeIndex, ListTerm examples, int labelIdx, 
								  List<Integer> attributes, List<Term> attNames, 
								  List<List<Term>> values, Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term value : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), value);
			ListTerm partition = attPartitions.get(value);
			
			if (partition.size() == 0) {
				handleEmptyPartition(children, condition, mostCommon, leftovers);
			} else {
				handleNonEmptyPartition(children, condition, bestAttributeIndex, attributes, 
									   partition, labelIdx, attNames, values);
			}
		}
		
		return Term.list(children);
	}
	
	private void handleEmptyPartition(List<TupleTerm> children, Term condition, Term mostCommon, Set<Term> leftovers) {
		Term leafValue = (includeAllLeafes && leftovers.size() > 1) ? Term.set(leftovers) : mostCommon;
		children.add(Term.tuple(condition, leafValue));
	}
	
	private void handleNonEmptyPartition(List<TupleTerm> children, Term condition, 
									   int bestAttributeIndex, List<Integer> attributes,
									   ListTerm partitionData, int labelIdx, 
									   List<Term> attNames, List<List<Term>> values) {
		List<Integer> remainingAttributes = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != bestAttributeIndex) {
				remainingAttributes.add(idx);
			}
		}
		
		Term subTree = runID3(partitionData, labelIdx, remainingAttributes, attNames, values);
		children.add(Term.tuple(condition, subTree));
	}
	
	private static class PartitionInfo {
		final Set<Term> leftovers;
		final Term mostCommon;
		final int maxCount;
		
		PartitionInfo(Set<Term> leftovers, Term mostCommon, int maxCount) {
			this.leftovers = leftovers;
			this.mostCommon = mostCommon;
			this.maxCount = maxCount;
		}
	}