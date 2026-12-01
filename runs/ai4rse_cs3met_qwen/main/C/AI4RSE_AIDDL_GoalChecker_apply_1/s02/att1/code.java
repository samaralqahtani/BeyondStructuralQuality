public Term apply( Term args ) {
		SetTerm goals = args.get(PlanningTerm.Goal).asSet();
		SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
		
		Set<Term> unsatGoals = new HashSet<>();
		
		for ( Term goal : goals ) {
			if ( verbose >= 1 ) {
				Logger.msg(name, "Checking domain for: " + goal);
				Logger.incDepth();
			}
			
			Term goodSig = findMatchingSignature(signatures, goal);
			
			if ( goodSig != null ) {
				processGoalMatch(goal, goodSig, unsatGoals);
			} 
			
			if ( verbose >= 1 ) {
				Logger.decDepth();
			}
		}

		return Term.set(unsatGoals);
	}
	
	private Term findMatchingSignature(SetTerm signatures, Term goal) {
		for ( Term signature : signatures.asCollection() ) {
			if ( signature instanceof TupleTerm && goal instanceof TupleTerm ) {
				Term result = this.checkTuple(signature, goal);
				if ( result != null ) {
					return result;
				}
			} else if ( signature instanceof KeyValueTerm && goal instanceof KeyValueTerm ) {
				Term result = this.checkKeyValuePair(signature, goal);
				if ( result != null ) {
					return result;
				}
			}
		}
		return null;
	}
	
	private void processGoalMatch(Term goal, Term goodSig, Set<Term> unsatGoals) {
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