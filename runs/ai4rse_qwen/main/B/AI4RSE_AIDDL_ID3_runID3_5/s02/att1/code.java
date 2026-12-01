private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		LabelInfo labelInfo = findMostCommonAndLeftovers(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(labelInfo);
		}

		int bestAttributeIndex = findBestAttribute(attributes, examples, labelIdx, values);
		
		return buildDecisionTree(bestAttributeIndex, examples, labelIdx, attNames, values, labelInfo);
	}
	
	private LabelInfo findMostCommonAndLeftovers(Map<Term, ListTerm> partitions) {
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
		
		return new LabelInfo(mostCommon, leftovers, max);
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(LabelInfo labelInfo) {
		if ( includeAllLeafes && labelInfo.leftovers.size() > 1 ) {
			return Term.set(labelInfo.leftovers);
		}
		return labelInfo.mostCommon;
	}
	
	private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double max_gain = -1.0;
		int argMax = -1;
		for ( Integer attIdx : attributes ) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if ( gain > max_gain ) {
				max_gain = gain;
				argMax = attIdx;
			}
		}
		return argMax;
	}
	
	private Term buildDecisionTree(int bestAttributeIndex, ListTerm examples, int labelIdx, 
								  List<Term> attNames, List<List<Term>> values, LabelInfo labelInfo) {
		List<TupleTerm> children = new ArrayList<TupleTerm>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for ( Term v : values.get(bestAttributeIndex) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				children.add(createLeafCondition(condition, labelInfo));
			} else {
				Term subTree = buildSubtreeRecursive(attPartitions, bestAttributeIndex, v, labelIdx, attNames, values);
				children.add( Term.tuple(condition, subTree) );
			}
		}
		return Term.list(children);
	}
	
	private Term createLeafCondition(Term condition, LabelInfo labelInfo) {
		if ( includeAllLeafes && labelInfo.leftovers.size() > 1 ) {
			return Term.tuple(condition, Term.set(labelInfo.leftovers));
		} else {
			return Term.tuple(condition, labelInfo.mostCommon);	
		}
	}
	
	private Term buildSubtreeRecursive(Map<Term, ListTerm> attPartitions, int bestAttributeIndex, Term value,
									  int labelIdx, List<Term> attNames, List<List<Term>> values) {
		List<Integer> newAtts = new ArrayList<>();
		for ( Integer idx : attributes ) {
			if ( idx != bestAttributeIndex ) {
				newAtts.add(idx);
			}
		}
		return runID3( attPartitions.get(value), labelIdx, newAtts, attNames, values );
	}
	
	private static class LabelInfo {
		final Term mostCommon;
		final Set<Term> leftovers;
		final int maxCount;
		
		LabelInfo(Term mostCommon, Set<Term> leftovers, int maxCount) {
			this.mostCommon = mostCommon;
			this.leftovers = leftovers;
			this.maxCount = maxCount;
		}
	}