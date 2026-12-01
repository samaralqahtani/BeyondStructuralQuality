public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm S = args.get(PlanningTerm.Signatures).asSet();
		
		Set<Term> unsatGoals = new HashSet<>();
		
		for ( Term goal : g ) {
			if ( verbose >= 1 ) {
				Logger.msg(name, "Checking domain for: " + goal);
				Logger.incDepth();
			}
			
			Term goodSig = findGoodSignature(goal, S);
			
			if ( goodSig != null ) {
				handleGoodSignatureFound(goal, goodSig, unsatGoals);
			}
			
			if ( verbose >= 1 ) {
				Logger.decDepth();
			}
		}

		return Term.set(unsatGoals);
	}
	
	private Term findGoodSignature(Term goal, SetTerm S) {
		for ( Term s : S.asCollection() ) {
			Term goodSig = checkSignatureMatch(s, goal);
			if ( goodSig != null ) {
				return goodSig;
			}
		}
		return null;
	}
	
	private Term checkSignatureMatch(Term s, Term goal) {
		if ( s instanceof TupleTerm && goal instanceof TupleTerm ) {
			return this.checkTuple(s, goal);
		} else if ( s instanceof KeyValueTerm && goal instanceof KeyValueTerm ) {
			return this.checkKeyValuePair(s, goal);
		}
		return null;
	}
	
	private void handleGoodSignatureFound(Term goal, Term goodSig, Set<Term> unsatGoals) {
		if ( !goal.equals(goodSig) ) {
			Term query = Term.tuple(goal, goodSig);
			unsatGoals.add(query);
			if ( verbose >= 1 ) {
				Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + goodSig + "\"");
			}
		} else {
			if ( verbose >= 1 ) {
				Logger.msg(name, "nothing to do");
			}
		}
	}