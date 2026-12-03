private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		LabelInfo labelInfo = findMostCommonAndLeftovers(partitions);
		
		if ( shouldReturnLeaf(attributes, labelInfo.maxCount, examples.size()) ) {
			return createLeafNode(labelInfo);
		}

		AttributeSelectionResult bestAttribute = selectBestAttribute(examples, labelIdx, attributes, values);
		
		return buildDecisionTree(examples, labelIdx, attributes, attNames, values, labelInfo, bestAttribute);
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
	
	private AttributeSelectionResult selectBestAttribute(ListTerm examples, int labelIdx, List<Integer> attributes, List<List<Term>> values) {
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
	
	private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, 
			List<Term> attNames, List<List<Term>> values, LabelInfo labelInfo, AttributeSelectionResult bestAttribute) {
		
		List<TupleTerm> children = new ArrayList<TupleTerm>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttribute.attributeIndex, values.get(bestAttribute.attributeIndex));
		
		for ( Term v : values.get(bestAttribute.attributeIndex) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttribute.attributeIndex), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				Term leafValue = (includeAllLeafes && labelInfo.leftovers.size() > 1) ? 
						Term.set(labelInfo.leftovers) : labelInfo.mostCommon;
				children.add( Term.tuple(condition, leafValue));
			} else {
				List<Integer> newAtts = createNewAttributesList(attributes, bestAttribute.attributeIndex);
				Term subTree = runID3( attPartitions.get(v), labelIdx, newAtts, attNames, values );
				children.add( Term.tuple(condition, subTree) );
			}
		}
		return Term.list(children);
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
	
	private static class AttributeSelectionResult {
		final int attributeIndex;
		final double maxGain;
		
		AttributeSelectionResult(int attributeIndex, double maxGain) {
			this.attributeIndex = attributeIndex;
			this.maxGain = maxGain;
		}
	}