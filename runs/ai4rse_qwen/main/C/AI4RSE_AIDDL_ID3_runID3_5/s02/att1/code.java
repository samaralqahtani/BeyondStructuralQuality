private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionAnalysis analysis = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(analysis.leftovers);
		}

		int bestAttributeIndex = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttributeIndex, examples, labelIdx, attributes, attNames, values, analysis.mostCommon, analysis.leftovers);
	}
	
	private PartitionAnalysis analyzePartitions(Map<Term, ListTerm> partitions) {
		PartitionAnalysis analysis = new PartitionAnalysis();
		
		int max = 0;
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			Term key = entry.getKey();
			int size = entry.getValue().size();
			
			if (size > max) {
				max = size;
				analysis.mostCommon = key;
			}
			
			if (size > 0) {
				analysis.leftovers.add(key);
			}
		}
		
		return analysis;
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(Set<Term> leftovers) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.set(leftovers);
		}
		return mostCommon;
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
								  List<Integer> attributes, List<Term> attNames, List<List<Term>> values,
								  Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term v : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if (attPartitions.get(v).size() == 0) {
				children.add(createLeafCondition(condition, leftovers, mostCommon));
			} else {
				Term subTree = createSubtree(bestAttributeIndex, attributes, attPartitions, v, labelIdx, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return Term.list(children);
	}
	
	private Term createLeafCondition(Term condition, Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.tuple(condition, Term.set(leftovers));
		} else {
			return Term.tuple(condition, mostCommon);
		}
	}
	
	private Term createSubtree(int bestAttributeIndex, List<Integer> attributes, 
							  Map<Term, ListTerm> attPartitions, Term value, int labelIdx,
							  List<Term> attNames, List<List<Term>> values) {
		List<Integer> newAtts = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != bestAttributeIndex) {
				newAtts.add(idx);
			}
		}
		return runID3(attPartitions.get(value), labelIdx, newAtts, attNames, values);
	}
	
	private static class PartitionAnalysis {
		Term mostCommon = null;
		Set<Term> leftovers = new LinkedHashSet<>();
	}