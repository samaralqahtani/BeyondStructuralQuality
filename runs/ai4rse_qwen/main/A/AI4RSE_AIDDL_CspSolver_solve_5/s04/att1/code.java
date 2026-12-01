private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			logSolution(a);
			return a;
		}
		
		Term currentTerm = X.remove(0);
		logTermInfo(a, currentTerm);
		
		try {
			for ( Term candidateValue : D.get(currentTerm) ) {
				logCandidateValue(candidateValue);
				
				Substitution nextSubstitution = createNextSubstitution(a, currentTerm, candidateValue);
				logDepthIncrease();
				
				if ( areConstraintsSatisfied(currentTerm, nextSubstitution, C_map, C_scope) ) {
					Substitution solution = solve(X, D, C_map, C_scope, nextSubstitution);
					if ( solution != null ) {
						logDepthDecrease();
						return solution;
					}
				}
				
				logDepthDecrease();
			}
			
			X.add(currentTerm);
			logDepthDecrease();
			return null;
		} finally {
			X.add(currentTerm);
		}
	}

	private void logSolution(Substitution a) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "solution=" + a);
		}
	}

	private void logTermInfo(Substitution a, Term currentTerm) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "a=" + a);
			Logger.msg(this.loggerName, "x=" + currentTerm);
			Logger.incDepth();
		}
	}

	private void logCandidateValue(Term candidateValue) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "v=" + candidateValue);
		}
	}

	private void logDepthIncrease() {
		if ( verbose >= 1 ) {
			Logger.incDepth();
		}
	}

	private void logDepthDecrease() {
		if ( verbose >= 1 ) {
			Logger.decDepth();
		}
	}

	private Substitution createNextSubstitution(Substitution a, Term term, Term value) {
		Substitution nextSubstitution = a.copy();
		nextSubstitution.add(term, value);
		return nextSubstitution;
	}

	private boolean areConstraintsSatisfied(Term term, Substitution substitution, 
										   Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope) {
		List<Function> constraints = C_map.getOrDefault(term, EmptyList);
		List<Term> constraintScopes = C_scope.getOrDefault(term, EmptyTermList);
		
		for (int i = 0; i < constraints.size(); i++) {
			Function constraintFunction = constraints.get(i);
			Term scopedArgs = constraintScopes.get(i).substitute(substitution);
			Term result = constraintFunction.apply(scopedArgs);
			
			logConstraintEvaluation(constraintFunction, result);
			
			if (!result.getBooleanValue()) {
				return false;
			}
		}
		
		return true;
	}

	private void logConstraintEvaluation(Function constraintFunction, Term result) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
			Logger.msg(this.loggerName, "Result: " + result);
		}
	}