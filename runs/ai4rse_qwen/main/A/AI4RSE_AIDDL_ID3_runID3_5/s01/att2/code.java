private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionInfo partitionInfo = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(partitionInfo, leftovers);
		}

		AttributeSelectionResult bestAttribute = selectBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttribute.argMax, examples, labelIdx, attributes, attNames, values, partitionInfo.mostCommon, partitionInfo.leftovers);
	}
	
	private PartitionInfo analyzePartitions(Map<Term, ListTerm> partitions) {
		int max = 0;
		Term mostCommon = null;
		Set<Term> leftovers = new LinkedHashSet<>();
		
		for ( Term k : partitions.keySet() ) {
			int size = partitions.get(k).size();
			if ( size > max ) {
				max = size;
				mostCommon = k;
			} 
			if ( size > 0 ) {
				leftovers.add(k);
			} 
		}
		
		return new PartitionInfo(max, mostCommon, leftovers);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(PartitionInfo partitionInfo, Set<Term> leftovers) {
		if ( includeAllLeafes && leftovers.size() > 1 ) {
			return Term.set(leftovers);
		}
		return partitionInfo.mostCommon;
	}
	
	private AttributeSelectionResult selectBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double max_gain = -1.0;
		int argMax = -1;
		for ( Integer attIdx : attributes ) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if ( gain > max_gain ) {
				max_gain = gain;
				argMax = attIdx;
			}
		}
		return new AttributeSelectionResult(argMax, max_gain);
	}
	
	private Term buildDecisionTree(int bestAttributeIndex, ListTerm examples, int labelIdx, List<Integer> attributes, 
								  List<Term> attNames, List<List<Term>> values, Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for ( Term v : values.get(bestAttributeIndex) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				Term leafValue = (includeAllLeafes && leftovers.size() > 1) ? Term.set(leftovers) : mostCommon;
				children.add(Term.tuple(condition, leafValue));
			} else {
				List<Integer> newAtts = createNewAttributesList(attributes, bestAttributeIndex);
				Term subTree = runID3(attPartitions.get(v), labelIdx, newAtts, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		return Term.list(children);
	}
	
	private List<Integer> createNewAttributesList(List<Integer> attributes, int bestAttributeIndex) {
		List<Integer> newAtts = new ArrayList<>();
		for ( Integer idx : attributes ) {
			if ( idx != bestAttributeIndex ) {
				newAtts.add(idx);
			}
		}
		return newAtts;
	}
	
	private static class PartitionInfo {
		final int max;
		final Term mostCommon;
		final Set<Term> leftovers;
		
		PartitionInfo(int max, Term mostCommon, Set<Term> leftovers) {
			this.max = max;
			this.mostCommon = mostCommon;
			this.leftovers = leftovers;
		}
	}
	
	private static class AttributeSelectionResult {
		final int argMax;
		final double maxGain;
		
		AttributeSelectionResult(int argMax, double maxGain) {
			this.argMax = argMax;
			this.maxGain = maxGain;
		}
	}