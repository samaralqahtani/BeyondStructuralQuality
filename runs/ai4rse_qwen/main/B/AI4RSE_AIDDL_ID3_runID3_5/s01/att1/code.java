private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		LabelInfo labelInfo = findMostCommonLabel(partitions);
		
		if ( shouldReturnLeaf(attributes, examples.size(), labelInfo.maxCount, labelInfo.leftovers) ) {
			return createLeafNode(labelInfo.leftovers, labelInfo.mostCommon);
		}

		int bestAttributeIndex = findBestAttribute(examples, attributes, labelIdx, values);
		return buildDecisionTree(examples, labelIdx, attributes, attNames, values, bestAttributeIndex, labelInfo);
	}
	
	private LabelInfo findMostCommonLabel(Map<Term, ListTerm> partitions) {
		int max = 0;
		Term mostCommon = null;
		Set<Term> leftovers = new LinkedHashSet<>();
		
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
		
		return new LabelInfo(max, mostCommon, leftovers);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int examplesSize, int maxCount, Set<Term> leftovers) {
		return attributes.isEmpty() || maxCount == examplesSize;
	}
	
	private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.set(leftovers);
		}
		return mostCommon;
	}
	
	private int findBestAttribute(ListTerm examples, List<Integer> attributes, int labelIdx, List<List<Term>> values) {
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
	
	private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, 
								  List<Term> attNames, List<List<Term>> values, int bestAttributeIndex,
								  LabelInfo labelInfo) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term v : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if (attPartitions.get(v).size() == 0) {
				handleEmptyPartition(children, condition, labelInfo.leftovers, labelInfo.mostCommon);
			} else {
				handleNonEmptyPartition(children, condition, attPartitions, attributes, bestAttributeIndex, 
									  examples, labelIdx, attNames, values, v);
			}
		}
		return Term.list(children);
	}
	
	private void handleEmptyPartition(List<TupleTerm> children, Term condition, Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			children.add(Term.tuple(condition, Term.set(leftovers)));
		} else {
			children.add(Term.tuple(condition, mostCommon));
		}
	}
	
	private void handleNonEmptyPartition(List<TupleTerm> children, Term condition, Map<Term, ListTerm> attPartitions,
									   List<Integer> attributes, int bestAttributeIndex, ListTerm examples,
									   int labelIdx, List<Term> attNames, List<List<Term>> values, Term v) {
		List<Integer> newAtts = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != bestAttributeIndex) {
				newAtts.add(idx);
			}
		}
		Term subTree = runID3(attPartitions.get(v), labelIdx, newAtts, attNames, values);
		children.add(Term.tuple(condition, subTree));
	}
	
	private static class LabelInfo {
		final int maxCount;
		final Term mostCommon;
		final Set<Term> leftovers;
		
		LabelInfo(int maxCount, Term mostCommon, Set<Term> leftovers) {
			this.maxCount = maxCount;
			this.mostCommon = mostCommon;
			this.leftovers = leftovers;
		}
	}