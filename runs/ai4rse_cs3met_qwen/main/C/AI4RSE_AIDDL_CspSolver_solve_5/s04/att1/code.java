private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			logSolutionFound(a);
			return a;
		}
		
		Term variable = extractNextVariable(X);
		logVariableProcessing(a, variable);
		
		for ( Term value : D.get(variable) ) {
			if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
			
			Substitution nextAssignment = createNextAssignment(a, variable, value);
			
			if (areConstraintsSatisfied(variable, C_map, C_scope, nextAssignment)) {
				Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
				if (solution != null) {
					if (verbose >= 1) Logger.decDepth();
					return solution;
				}
			}
		}
		
		X.add(variable);
		if (verbose >= 1) Logger.decDepth();
		return null;
	}
	
	private void logSolutionFound(Substitution a) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "solution=" + a);
		}
	}
	
	private Term extractNextVariable(List<Term> X) {
		Term variable = X.get(0);
		X.remove(0);
		return variable;
	}
	
	private void logVariableProcessing(Substitution a, Term x) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "a=" + a);
			Logger.msg(this.loggerName, "x=" + x);
			Logger.incDepth();
		}
	}
	
	private Substitution createNextAssignment(Substitution a, Term variable, Term value) {
		Substitution nextAssignment = a.copy();
		nextAssignment.add(variable, value);
		
		if (verbose >= 1) Logger.incDepth();
		return nextAssignment;
	}
	
	private boolean areConstraintsSatisfied(Term variable, Map<Term,List<Function>> C_map, 
										  Map<Term,List<Term>> C_scope, Substitution assignment) {
		List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
		List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
		
		for (int i = 0; i < constraints.size(); i++) {
			Function constraintFunction = constraints.get(i);
			Term arguments = constraintScopes.get(i).substitute(assignment);
			Term result = constraintFunction.apply(arguments);
			
			logConstraintEvaluation(constraintFunction, result);
			
			if (!result.getBooleanValue()) {
				if (verbose >= 1) Logger.decDepth();
				return false;
			}
		}
		
		if (verbose >= 1) Logger.decDepth();
		return true;
	}
	
	private void logConstraintEvaluation(Function constraintFunction, Term result) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
			Logger.msg(this.loggerName, "Result: " + result);
		}
	}