private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionResult partitionResult = processPartitions(partitions);
		
		if (attributes.isEmpty() || partitionResult.maxCount == examples.size()) {
			if (includeAllLeafes && partitionResult.leftovers.size() > 1) {
				return Term.set(partitionResult.leftovers);
			}
			return partitionResult.mostCommon;
		}

		int bestAttributeIndex = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttributeIndex, examples, labelIdx, attNames, values, attributes, partitionResult);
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
	
	private PartitionResult processPartitions(Map<Term, ListTerm> partitions) {
		Set<Term> leftovers = new LinkedHashSet<>();
		int maxCount = 0;
		Term mostCommon = null;
		
		for (Term key : partitions.keySet()) {
			int size = partitions.get(key).size();
			if (size > maxCount) {
				maxCount = size;
				mostCommon = key;
			}
			if (size > 0) {
				leftovers.add(key);
			}
		}
		
		return new PartitionResult(leftovers, mostCommon, maxCount);
	}
	
	private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double maxGain = -1.0;
		int bestIndex = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > maxGain) {
				maxGain = gain;
				bestIndex = attIdx;
			}
		}
		
		return bestIndex;
	}
	
	private Term buildDecisionTree(int bestAttributeIndex, ListTerm examples, int labelIdx, 
			List<Term> attNames, List<List<Term>> values, List<Integer> attributes, PartitionResult partitionResult) {
		
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		List<Integer> remainingAttributes = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != bestAttributeIndex) {
				remainingAttributes.add(idx);
			}
		}
		
		for (Term value : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), value);
			
			if (attPartitions.get(value).size() == 0) {
				if (includeAllLeafes && partitionResult.leftovers.size() > 1) {
					children.add(Term.tuple(condition, Term.set(partitionResult.leftovers)));
				} else {
					children.add(Term.tuple(condition, partitionResult.mostCommon));
				}
			} else {
				Term subTree = runID3(attPartitions.get(value), labelIdx, remainingAttributes, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}