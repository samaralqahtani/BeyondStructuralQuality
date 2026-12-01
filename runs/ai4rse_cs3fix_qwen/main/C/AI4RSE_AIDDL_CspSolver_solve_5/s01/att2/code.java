private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			return handleEmptyX(a);
		}
		
		Term x = X.remove(0);
		logVariableAssignment(a, x);
		
		for ( Term v : D.get(x) ) {
			if ( verbose >= 1 ) Logger.msg(this.loggerName, "v="+v);
			
			Substitution a_next = a.copy();
			a_next.add(x, v);
			
			if ( checkConstraints(x, C_map, C_scope, a_next) ) {
				Substitution solution = solve(X, D, C_map, C_scope, a_next);
				if ( solution != null ) {
					decreaseLogDepth();
					return solution;
				}
			}
		}
		
		X.add(0, x);
		decreaseLogDepth();
		return null;
	}
	
	private Substitution handleEmptyX(Substitution a) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "solution="+a);
		}
		return a;
	}
	
	private void logVariableAssignment(Substitution a, Term x) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "a="+a);
			Logger.msg(this.loggerName, "x="+x);
			Logger.incDepth();
		}
	}
	
	private void decreaseLogDepth() {
		if ( verbose >= 1 ) Logger.decDepth();
	}
	
	private boolean checkConstraints(Term x, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a_next) {
		if ( verbose >= 1 ) Logger.incDepth();
		
		List<Function> constraints = C_map.getOrDefault(x, EmptyList);
		List<Term> constraintScopes = C_scope.getOrDefault(x, EmptyTermList);
		
		boolean satisfied = evaluateAllConstraints(constraints, constraintScopes, a_next);
		
		if ( verbose >= 1 ) Logger.decDepth();
		return satisfied;
	}
	
	private boolean evaluateAllConstraints(List<Function> constraints, List<Term> constraintScopes, Substitution a_next) {
		for ( int i = 0 ; i < constraints.size() ; i++ ) {
			Function constraintFunction = constraints.get(i);
			Term arguments = constraintScopes.get(i).substitute(a_next);
			
			Term result = constraintFunction.apply(arguments);
			
			logConstraintEvaluation(constraintFunction, result);
			
			if ( !result.getBooleanValue() ) {
				return false;
			}
		}
		return true;
	}
	
	private void logConstraintEvaluation(Function constraintFunction, Term result) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
			Logger.msg(this.loggerName, "Result: " + result);					
		}
	}