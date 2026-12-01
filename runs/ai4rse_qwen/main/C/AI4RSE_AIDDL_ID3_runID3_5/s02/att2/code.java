private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		Term mostCommon = findMostCommonLabel(partitions);
		Set<Term> leftovers = findNonEmptyLabels(partitions);
		
		if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
			return createLeafTerm(leftovers, mostCommon);
		}

		int argMax = findBestAttribute(attributes, examples, labelIdx, values);
		List<TupleTerm> children = buildChildren(examples, labelIdx, attNames, values, argMax, leftovers, mostCommon);
		
		return Term.list(children);
	}
	
	private Term findMostCommonLabel(Map<Term, ListTerm> partitions) {
		int max = 0;
		Term mostCommon = null;
		for ( Term k : partitions.keySet() ) {
			if ( partitions.get(k).size() > max ) {
				max = partitions.get(k).size();
				mostCommon = k;
			}
		}
		return mostCommon;
	}
	
	private Set<Term> findNonEmptyLabels(Map<Term, ListTerm> partitions) {
		Set<Term> leftovers = new LinkedHashSet<>();
		for ( Term k : partitions.keySet() ) {
			if ( partitions.get(k).size() > 0 ) {
				leftovers.add(k);
			}
		}
		return leftovers;
	}
	
	private boolean shouldReturnLeaf(List<Integer> attributes, int max, int examplesSize) {
		return attributes.isEmpty() || max == examplesSize;
	}
	
	private Term createLeafTerm(Set<Term> leftovers, Term mostCommon) {
		if ( includeAllLeafes && leftovers.size() > 1 ) {
			return Term.set(leftovers);
		}
		return mostCommon;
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
	
	private List<TupleTerm> buildChildren(ListTerm examples, int labelIdx, List<Term> attNames, 
			List<List<Term>> values, int argMax, Set<Term> leftovers, Term mostCommon) {
		List<TupleTerm> children = new ArrayList<TupleTerm>();
		Map<Term, ListTerm> attPartitions = partition(examples, argMax, values.get(argMax));
		List<Integer> newAtts = createNewAttributesList(argMax);
		
		for ( Term v : values.get(argMax) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(argMax), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				children.add(createLeafNode(condition, leftovers, mostCommon));
			} else {
				Term subTree = runID3( attPartitions.get(v), labelIdx, newAtts, attNames, values );
				children.add( Term.tuple(condition, subTree) );
			}
		}
		return children;
	}
	
	private List<Integer> createNewAttributesList(int argMax) {
		List<Integer> newAtts = new ArrayList<>();
		for ( Integer idx : attributes ) {
			if ( idx != argMax ) {
				newAtts.add(idx);
			}
		}
		return newAtts;
	}
	
	private TupleTerm createLeafNode(Term condition, Set<Term> leftovers, Term mostCommon) {
		if ( includeAllLeafes && leftovers.size() > 1 ) {
			return Term.tuple(condition, Term.set(leftovers));
		} else {
			return Term.tuple(condition, mostCommon);	
		}
	}