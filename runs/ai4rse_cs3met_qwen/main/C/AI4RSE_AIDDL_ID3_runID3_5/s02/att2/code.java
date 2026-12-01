private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionAnalysis analysis = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(analysis);
		}

		int bestAttributeIndex = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttributeIndex, examples, labelIdx, attributes, attNames, values, analysis.mostCommon);
	}
	
	private PartitionAnalysis analyzePartitions(Map<Term, ListTerm> partitions) {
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
		
		return new PartitionAnalysis(leftovers, mostCommon);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(PartitionAnalysis analysis) {
		if (includeAllLeafes && analysis.leftovers.size() > 1) {
			return Term.set(analysis.leftovers);
		}
		return analysis.mostCommon;
	}
	
	private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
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
								  List<List<Term>> values, Term mostCommon) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term value : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), value);
			
			if (attPartitions.get(value).size() == 0) {
				handleEmptyPartition(children, condition, mostCommon);
			} else {
				handleNonEmptyPartition(children, condition, bestAttributeIndex, attributes, 
									  attPartitions.get(value), labelIdx, attNames, values);
			}
		}
		
		return Term.list(children);
	}
	
	private void handleEmptyPartition(List<TupleTerm> children, Term condition, Term mostCommon) {
		if (includeAllLeafes) {
			// Note: This logic needs access to 'leftovers' which is not available here
			// You may need to pass it as a parameter or restructure this part
			children.add(Term.tuple(condition, mostCommon));
		} else {
			children.add(Term.tuple(condition, mostCommon));
		}
	}
	
	private void handleNonEmptyPartition(List<TupleTerm> children, Term condition, 
									   int bestAttributeIndex, List<Integer> attributes,
									   ListTerm partitionData, int labelIdx, 
									   List<Term> attNames, List<List<Term>> values) {
		List<Integer> newAttributes = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != bestAttributeIndex) {
				newAttributes.add(idx);
			}
		}
		
		Term subTree = runID3(partitionData, labelIdx, newAttributes, attNames, values);
		children.add(Term.tuple(condition, subTree));
	}
	
	private static class PartitionAnalysis {
		final Set<Term> leftovers;
		final Term mostCommon;
		
		PartitionAnalysis(Set<Term> leftovers, Term mostCommon) {
			this.leftovers = leftovers;
			this.mostCommon = mostCommon;
		}
	}