public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm S = args.get(PlanningTerm.Signatures).asSet();
		
		Set<Term> unsatGoals = new HashSet<>();
		
		for ( Term goal : g ) {
			if ( verbose >= 1 ) {
				Logger.msg(name, "Checking domain for: " + goal);
				Logger.incDepth();
			}
			
			Term goodSig = findMatchingSignature(goal, S);
			
			if ( goodSig != null ) {
				handleGoalMatch(goal, goodSig, unsatGoals);
			} 
			
			if ( verbose >= 1 ) {
				Logger.decDepth();
			}
		}

		return Term.set(unsatGoals);
	}
	
	private Term findMatchingSignature(Term goal, SetTerm signatures) {
		for ( Term s : signatures.asCollection() ) {
			Term match = checkSignatureMatch(s, goal);
			if ( match != null ) {
				return match;
			}
		}
		return null;
	}
	
	private Term checkSignatureMatch(Term signature, Term goal) {
		if ( signature instanceof TupleTerm && goal instanceof TupleTerm ) {
			return this.checkTuple(signature, goal);
		} else if ( signature instanceof KeyValueTerm && goal instanceof KeyValueTerm ) {
			return this.checkKeyValuePair(signature, goal);
		}
		return null;
	}
	
	private void handleGoalMatch(Term goal, Term goodSig, Set<Term> unsatGoals) {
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