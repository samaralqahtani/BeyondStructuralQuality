private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionStats stats = calculatePartitionStats(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(stats.leftovers, stats.mostCommon);
		}

		int bestAttributeIndex = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttributeIndex, examples, labelIdx, attNames, values, attributes, stats);
	}
	
	private static class PartitionStats {
		final Set<Term> leftovers;
		final Term mostCommon;
		final int max;
		
		PartitionStats(Set<Term> leftovers, Term mostCommon, int max) {
			this.leftovers = leftovers;
			this.mostCommon = mostCommon;
			this.max = max;
		}
	}
	
	private PartitionStats calculatePartitionStats(Map<Term, ListTerm> partitions) {
		Set<Term> leftovers = new LinkedHashSet<>();
		int max = 0;
		Term mostCommon = null;
		
		for (Term k : partitions.keySet()) {
			int size = partitions.get(k).size();
			if (size > max) {
				max = size;
				mostCommon = k;
			}
			if (size > 0) {
				leftovers.add(k);
			}
		}
		
		return new PartitionStats(leftovers, mostCommon, max);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.set(leftovers);
		}
		return mostCommon;
	}
	
	private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double maxGain = -1.0;
		int argMax = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > maxGain) {
				maxGain = gain;
				argMax = attIdx;
			}
		}
		
		return argMax;
	}
	
	private Term buildDecisionTree(int bestAttributeIndex, ListTerm examples, int labelIdx, 
			List<Term> attNames, List<List<Term>> values, List<Integer> attributes, PartitionStats stats) {
		
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		List<Integer> remainingAttributes = createRemainingAttributes(attributes, bestAttributeIndex);
		
		for (Term v : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if (attPartitions.get(v).size() == 0) {
				Term leafValue = createLeafNode(stats.leftovers, stats.mostCommon);
				children.add(Term.tuple(condition, leafValue));
			} else {
				Term subTree = runID3(attPartitions.get(v), labelIdx, remainingAttributes, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}
	
	private List<Integer> createRemainingAttributes(List<Integer> attributes, int excludeIndex) {
		List<Integer> remaining = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != excludeIndex) {
				remaining.add(idx);
			}
		}
		return remaining;
	}