private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionAnalysis analysis = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(analysis.leftovers, mostCommon);
		}

		AttributeSelection selection = selectBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(selection.argMax, examples, labelIdx, attributes, attNames, values, analysis.mostCommon, analysis.leftovers);
	}
	
	private PartitionAnalysis analyzePartitions(Map<Term, ListTerm> partitions) {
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
		
		return new PartitionAnalysis(leftovers, mostCommon, max);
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
	
	private AttributeSelection selectBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double max_gain = -1.0;
		int argMax = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > max_gain) {
				max_gain = gain;
				argMax = attIdx;
			}
		}
		
		return new AttributeSelection(argMax, max_gain);
	}
	
	private Term buildDecisionTree(int selectedAttributeIndex, ListTerm examples, int labelIdx, 
								  List<Integer> attributes, List<Term> attNames, List<List<Term>> values,
								  Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, selectedAttributeIndex, values.get(selectedAttributeIndex));
		
		for (Term v : values.get(selectedAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(selectedAttributeIndex), v);
			
			if (attPartitions.get(v).size() == 0) {
				children.add(createLeafCondition(condition, leftovers, mostCommon));
			} else {
				Term subTree = buildSubtree(selectedAttributeIndex, attributes, attPartitions.get(v), 
										  labelIdx, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}
	
	private TupleTerm createLeafCondition(Term condition, Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.tuple(condition, Term.set(leftovers));
		} else {
			return Term.tuple(condition, mostCommon);
		}
	}
	
	private Term buildSubtree(int selectedAttributeIndex, List<Integer> attributes, ListTerm partition,
							 int labelIdx, List<Term> attNames, List<List<Term>> values) {
		List<Integer> newAtts = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != selectedAttributeIndex) {
				newAtts.add(idx);
			}
		}
		return runID3(partition, labelIdx, newAtts, attNames, values);
	}
	
	private static class PartitionAnalysis {
		final Set<Term> leftovers;
		final Term mostCommon;
		final int max;
		
		PartitionAnalysis(Set<Term> leftovers, Term mostCommon, int max) {
			this.leftovers = leftovers;
			this.mostCommon = mostCommon;
			this.max = max;
		}
	}
	
	private static class AttributeSelection {
		final int argMax;
		final double maxGain;
		
		AttributeSelection(int argMax, double maxGain) {
			this.argMax = argMax;
			this.maxGain = maxGain;
		}
	}