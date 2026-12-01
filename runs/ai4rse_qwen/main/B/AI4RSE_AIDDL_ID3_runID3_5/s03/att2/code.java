private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		LabelInfo labelInfo = findMostCommonAndLeftovers(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafTerm(labelInfo);
		}

		AttributeSelection selection = findBestAttribute(attributes, examples, labelIdx, values);
		
		List<TupleTerm> children = buildChildren(
			examples, labelIdx, attNames, values, 
			selection.bestAttributeIndex, labelInfo, attributes
		);
		
		return Term.list(children);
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
	
	private Term createLeafTerm(LabelInfo labelInfo) {
		if ( includeAllLeafes && labelInfo.leftovers.size() > 1 ) {
			return Term.set(labelInfo.leftovers);
		}
		return labelInfo.mostCommon;
	}
	
	private AttributeSelection findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double max_gain = -1.0;
		int argMax = -1;
		for ( Integer attIdx : attributes ) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if ( gain > max_gain ) {
				max_gain = gain;
				argMax = attIdx;
			}
		}
		return new AttributeSelection(argMax, max_gain);
	}
	
	private List<TupleTerm> buildChildren(ListTerm examples, int labelIdx, List<Term> attNames, 
			List<List<Term>> values, int bestAttributeIndex, LabelInfo labelInfo, List<Integer> attributes) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for ( Term v : values.get(bestAttributeIndex) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				Term leafValue = determineLeafValue(labelInfo);
				children.add( Term.tuple(condition, leafValue));
			} else {
				List<Integer> newAtts = createNewAttributesList(attributes, bestAttributeIndex);
				Term subTree = runID3( attPartitions.get(v), labelIdx, newAtts, attNames, values );
				children.add( Term.tuple(condition, subTree) );
			}
		}
		return children;
	}
	
	private Term determineLeafValue(LabelInfo labelInfo) {
		if ( includeAllLeafes && labelInfo.leftovers.size() > 1 ) {
			return Term.set(labelInfo.leftovers);
		}
		return labelInfo.mostCommon;
	}
	
	private List<Integer> createNewAttributesList(List<Integer> attributes, int excludeIndex) {
		List<Integer> newAtts = new ArrayList<>();
		for ( Integer idx : attributes ) {
			if ( idx != excludeIndex ) {
				newAtts.add(idx);
			}
		}
		return newAtts;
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
	
	private static class AttributeSelection {
		final int bestAttributeIndex;
		final double maxGain;
		
		AttributeSelection(int bestAttributeIndex, double maxGain) {
			this.bestAttributeIndex = bestAttributeIndex;
			this.maxGain = maxGain;
		}
	}