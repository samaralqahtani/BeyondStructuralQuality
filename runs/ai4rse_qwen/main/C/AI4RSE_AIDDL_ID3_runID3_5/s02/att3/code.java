private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		LabelInfo labelInfo = analyzeLabels(partitions);
		
		if ( attributes.isEmpty() || labelInfo.maxCount == examples.size() ) {
			return createLeafResult(labelInfo.leftovers, labelInfo.mostCommon);
		}

		int bestAttributeIndex = findBestAttribute(attributes, examples, labelIdx, values);
		return buildDecisionTree(examples, labelIdx, attNames, values, bestAttributeIndex, labelInfo, attributes);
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
	
	private LabelInfo analyzeLabels(Map<Term, ListTerm> partitions) {
		int maxCount = 0;
		Term mostCommon = null;
		Set<Term> leftovers = new LinkedHashSet<>();
		
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			int size = entry.getValue().size();
			if (size > maxCount) {
				maxCount = size;
				mostCommon = entry.getKey();
			}
			if (size > 0) {
				leftovers.add(entry.getKey());
			}
		}
		return new LabelInfo(maxCount, mostCommon, leftovers);
	}
	
	private Term createLeafResult(Set<Term> leftovers, Term mostCommon) {
		if ( includeAllLeafes && leftovers.size() > 1 ) {
			return Term.set(leftovers);
		}
		return mostCommon;
	}
	
	private int findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
		double maxGain = -1.0;
		int bestIndex = -1;
		
		for (Integer attributeIndex : attributes) {
			double gain = information_gain(examples, attributeIndex, labelIdx, values.get(attributeIndex));
			if (gain > maxGain) {
				maxGain = gain;
				bestIndex = attributeIndex;
			}
		}
		return bestIndex;
	}
	
	private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Term> attNames, 
			List<List<Term>> values, int bestAttributeIndex, LabelInfo labelInfo, List<Integer> attributes) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attributePartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term value : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), value);
			
			if (attributePartitions.get(value).size() == 0) {
				children.add(createLeafNode(condition, labelInfo.leftovers, labelInfo.mostCommon));
			} else {
				List<Integer> remainingAttributes = filterOutAttribute(attributes, bestAttributeIndex);
				Term subTree = runID3(attributePartitions.get(value), labelIdx, remainingAttributes, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		return Term.list(children);
	}
	
	private List<Integer> filterOutAttribute(List<Integer> attributes, int excludeIndex) {
		List<Integer> result = new ArrayList<>();
		for (Integer index : attributes) {
			if (index != excludeIndex) {
				result.add(index);
			}
		}
		return result;
	}
	
	private TupleTerm createLeafNode(Term condition, Set<Term> leftovers, Term mostCommon) {
		if (includeAllLeafes && leftovers.size() > 1) {
			return Term.tuple(condition, Term.set(leftovers));
		} else {
			return Term.tuple(condition, mostCommon);	
		}
	}