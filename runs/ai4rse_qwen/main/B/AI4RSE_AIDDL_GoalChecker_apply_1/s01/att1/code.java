public Term apply( Term args ) {
		SetTerm goals = args.get(PlanningTerm.Goal).asSet();
		SetTerm signatures = args.get(PlanningTerm.Signatures).asSet();
		
		Set<Term> unsatisfiedGoals = new HashSet<>();
		
		for ( Term goal : goals ) {
			if ( verbose >= 1 ) {
				Logger.msg(name, "Checking domain for: " + goal);
				Logger.incDepth();
			}
			
			Term matchingSignature = findMatchingSignature(signatures, goal);
			
			if ( matchingSignature != null ) {
				processGoalMatch(goal, matchingSignature, unsatisfiedGoals);
			}
			
			if ( verbose >= 1 ) {
				Logger.decDepth();
			}
		}

		return Term.set(unsatisfiedGoals);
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
	
	private void processGoalMatch(Term goal, Term matchingSignature, Set<Term> unsatisfiedGoals) {
		if ( !goal.equals(matchingSignature) ) {
			Term query = Term.tuple(goal, matchingSignature);
			unsatisfiedGoals.add(query);
			if ( verbose >= 1 ) {
				Logger.msg(name, "need inference to get from \"" + goal + "\" to \"" + matchingSignature + "\"");
			}
		} else {
			if ( verbose >= 1 ) {
				Logger.msg(name, "nothing to do");
			}
		}
	}