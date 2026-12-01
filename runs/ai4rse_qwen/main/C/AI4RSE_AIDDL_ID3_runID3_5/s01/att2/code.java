private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		// Find the most common label and collect non-empty partitions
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
		
		// Base case: no attributes left or all examples have same label
		if ( attributes.isEmpty() || max == examples.size() ) {
			if ( includeAllLeafes && leftovers.size() > 1 ) {
				return Term.set(leftovers);
			}
			return mostCommon;
		}

		// Find the attribute with maximum information gain
		double max_gain = -1.0;
		int argMax = -1;
		for ( Integer attIdx : attributes ) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if ( gain > max_gain ) {
				max_gain = gain;
				argMax = attIdx;
			}
		}

		// Build the decision tree for the selected attribute
		List<TupleTerm> children = new ArrayList<>();
		Map<Term, ListTerm> attPartitions = partition(examples, argMax, values.get(argMax));
		
		for ( Term v : values.get(argMax) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(argMax), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				// Empty partition - use most common value or all leftovers
				if ( includeAllLeafes && leftovers.size() > 1 ) {
					children.add( Term.tuple(condition, Term.set(leftovers)));
				} else {
					children.add( Term.tuple(condition, mostCommon));	
				}
			} else {
				// Recursive call with remaining attributes
				List<Integer> newAtts = new ArrayList<>();
				for ( Integer idx : attributes ) {
					if ( idx != argMax ) {
						newAtts.add(idx);
					}
				}
				Term subTree = runID3( attPartitions.get(v), labelIdx, newAtts, attNames, values );
				children.add( Term.tuple(condition, subTree) );
			}
		}
		
		return Term.list(children);
	}