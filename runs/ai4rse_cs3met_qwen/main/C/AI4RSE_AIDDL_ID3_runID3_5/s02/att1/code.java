private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionAnalysis analysis = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(analysis.leftovers, analysis.mostCommon);
		}

		int bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttribute, examples, labelIdx, attributes, attNames, values, analysis);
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
		
		PartitionAnalysis analysis = new PartitionAnalysis();
		analysis.leftovers = leftovers;
		analysis.mostCommon = mostCommon;
		return analysis;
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
		int bestAttribute = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > maxGain) {
				maxGain = gain;
				bestAttribute = attIdx;
			}
		}
		return bestAttribute;
	}
	
	private Term buildDecisionTree(int bestAttribute, ListTerm examples, int labelIdx, List<Integer> attributes, 
								  List<Term> attNames, List<List<Term>> values, PartitionAnalysis analysis) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute, values.get(bestAttribute));
		
		for (Term v : values.get(bestAttribute)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute), v);
			
			if (attPartitions.get(v).size() == 0) {
				handleEmptyPartition(children, condition, analysis);
			} else {
				handleNonEmptyPartition(children, condition, attPartitions, v, bestAttribute, 
									  attributes, labelIdx, attNames, values);
			}
		}
		return Term.list(children);
	}
	
	private void handleEmptyPartition(List<TupleTerm> children, Term condition, PartitionAnalysis analysis) {
		if (includeAllLeafes && analysis.leftovers.size() > 1) {
			children.add(Term.tuple(condition, Term.set(analysis.leftovers)));
		} else {
			children.add(Term.tuple(condition, analysis.mostCommon));
		}
	}
	
	private void handleNonEmptyPartition(List<TupleTerm> children, Term condition, 
									   Map<Term, ListTerm> attPartitions, Term v, int bestAttribute,
									   List<Integer> attributes, int labelIdx, List<Term> attNames, 
									   List<List<Term>> values) {
		List<Integer> newAtts = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != bestAttribute) {
				newAtts.add(idx);
			}
		}
		Term subTree = runID3(attPartitions.get(v), labelIdx, newAtts, attNames, values);
		children.add(Term.tuple(condition, subTree));
	}
	
	private static class PartitionAnalysis {
		Set<Term> leftovers;
		Term mostCommon;
	}