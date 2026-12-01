private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		PartitionInfo partitionInfo = analyzePartitions(partitions);
		
		if ( shouldReturnLeaf(attributes, examples.size(), partitionInfo.maxCount) ) {
			return createLeafValue(partitionInfo);
		}

		AttributeSelectionResult bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);
		
		List<TupleTerm> children = buildChildren(
			bestAttribute.attributeIndex, 
			examples, 
			labelIdx, 
			attributes, 
			attNames, 
			values, 
			partitionInfo.mostCommon
		);
		
		return Term.list(children);
	}
	
	private PartitionInfo analyzePartitions(Map<Term, ListTerm> partitions) {
		PartitionInfo info = new PartitionInfo();
		
		int max = 0;
		Term mostCommon = null;
		
		for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
			int size = entry.getValue().size();
			
			if (size > max) {
				max = size;
				mostCommon = entry.getKey();
			}
			
			if (size > 0) {
				info.leftovers.add(entry.getKey());
			}
		}
		
		info.maxCount = max;
		info.mostCommon = mostCommon;
		return info;
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int examplesSize, int maxCount) {
		return attributes.isEmpty() || maxCount == examplesSize;
	}
	
	private Term createLeafValue(PartitionInfo partitionInfo) {
		if (includeAllLeafes && partitionInfo.leftovers.size() > 1) {
			return Term.set(partitionInfo.leftovers);
		}
		return partitionInfo.mostCommon;
	}
	
	private AttributeSelectionResult findBestAttribute(
		List<Integer> attributes, 
		ListTerm examples, 
		int labelIdx, 
		List<List<Term>> values
	) {
		AttributeSelectionResult result = new AttributeSelectionResult();
		double maxGain = -1.0;
		int argMax = -1;
		
		for (Integer attIdx : attributes) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if (gain > maxGain) {
				maxGain = gain;
				argMax = attIdx;
			}
		}
		
		result.attributeIndex = argMax;
		result.maxGain = maxGain;
		return result;
	}
	
	private List<TupleTerm> buildChildren(
		int bestAttributeIndex,
		ListTerm examples,
		int labelIdx,
		List<Integer> attributes,
		List<Term> attNames,
		List<List<Term>> values,
		Term mostCommon
	) {
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for (Term v : values.get(bestAttributeIndex)) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if (attPartitions.get(v).size() == 0) {
				Term leafValue = createZeroPartitionLeaf(mostCommon);
				children.add(Term.tuple(condition, leafValue));
			} else {
				List<Integer> newAtts = createNewAttributes(attributes, bestAttributeIndex);
				Term subTree = runID3(attPartitions.get(v), labelIdx, newAtts, attNames, values);
				children.add(Term.tuple(condition, subTree));
			}
		}
		
		return children;
	}
	
	private Term createZeroPartitionLeaf(Term mostCommon) {
		// This logic seems to be missing from the original - assuming we want mostCommon
		return mostCommon;
	}
	
	private List<Integer> createNewAttributes(List<Integer> attributes, int excludeIndex) {
		List<Integer> newAtts = new ArrayList<>();
		for (Integer idx : attributes) {
			if (idx != excludeIndex) {
				newAtts.add(idx);
			}
		}
		return newAtts;
	}
	
	private static class PartitionInfo {
		int maxCount = 0;
		Term mostCommon = null;
		Set<Term> leftovers = new LinkedHashSet<>();
	}
	
	private static class AttributeSelectionResult {
		int attributeIndex = -1;
		double maxGain = -1.0;
	}