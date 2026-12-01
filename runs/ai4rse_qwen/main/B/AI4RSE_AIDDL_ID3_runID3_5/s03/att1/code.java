private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		PartitionStats stats = calculatePartitionStats(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafNode(stats, leftovers);
		}

		int bestAttributeIndex = findBestAttribute(examples, attributes, labelIdx, values);
		
		return buildDecisionTree(examples, labelIdx, attributes, attNames, values, bestAttributeIndex, stats.mostCommon, stats.leftovers);
	}
	
	private PartitionStats calculatePartitionStats(Map<Term, ListTerm> partitions) {
		PartitionStats stats = new PartitionStats();
		stats.max = 0;
		stats.mostCommon = null;
		stats.leftovers = new LinkedHashSet<>();
		
		for ( Term k : partitions.keySet() ) {
			int size = partitions.get(k).size();
			if ( size > stats.max ) {
				stats.max = size;
				stats.mostCommon = k;
			} 
			if ( size > 0 ) {
				stats.leftovers.add(k);
			} 
		}
		return stats;
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafNode(PartitionStats stats, Set<Term> leftovers) {
		if ( includeAllLeafes && leftovers.size() > 1 ) {
			return Term.set(leftovers);
		}
		return stats.mostCommon;
	}
	
	private int findBestAttribute(ListTerm examples, List<Integer> attributes, int labelIdx, List<List<Term>> values) {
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
	
	private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, 
								  List<List<Term>> values, int bestAttributeIndex, Term mostCommon, Set<Term> leftovers) {
		List<TupleTerm> children = new ArrayList<TupleTerm>();
		Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
		
		for ( Term v : values.get(bestAttributeIndex) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				children.add( Term.tuple(condition, createLeafNodeForEmptyPartition(mostCommon, leftovers)));
			} else {
				List<Integer> newAtts = createNewAttributesList(attributes, bestAttributeIndex);
				Term subTree = runID3( attPartitions.get(v), labelIdx, newAtts, attNames, values );
				children.add( Term.tuple(condition, subTree) );
			}
		}
		return Term.list(children);
	}
	
	private Term createLeafNodeForEmptyPartition(Term mostCommon, Set<Term> leftovers) {
		if ( includeAllLeafes && leftovers.size() > 1 ) {
			return Term.set(leftovers);
		}
		return mostCommon;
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
	
	private static class PartitionStats {
		int max;
		Term mostCommon;
		Set<Term> leftovers;
	}