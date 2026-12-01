private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
		Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
		
		Set<Term> leftovers = new LinkedHashSet<>();
		int max = 0;
		Term mostCommon = null;
		for ( Term k : partitions.keySet() ) {
			if ( partitions.get(k).size() > max ) {
				max = partitions.get(k).size();
				mostCommon = k;
			} 
			if ( partitions.get(k).size() > 0 ) {
				leftovers.add(k);
			} 
		}
		
		if ( attributes.isEmpty() || max == examples.size() ) {
			if ( includeAllLeafes && leftovers.size() > 1 ) {
				return Term.set(leftovers);
			}
			return mostCommon;
		}

		double max_gain = -1.0;
		int argMax = -1;
		for ( Integer attIdx : attributes ) {
			double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
			if ( gain > max_gain ) {
				max_gain = gain;
				argMax = attIdx;
			}
		}
		
		List<TupleTerm> children = new ArrayList<TupleTerm>();
		Map<Term, ListTerm> attPartitions = partition(examples, argMax, values.get(argMax));
		for ( Term v : values.get(argMax) ) {
			Term condition = Term.tuple(Term.sym("="), attNames.get(argMax), v);
			
			if ( attPartitions.get(v).size() == 0 ) {
				if ( includeAllLeafes && leftovers.size() > 1 ) {
					children.add( Term.tuple(condition, Term.set(leftovers)));
				} else {
					children.add( Term.tuple(condition, mostCommon));	
				}
			} else {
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