private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			logSolutionFound(a);
			return a;
		}
		
		Term variable = extractNextVariable(X);
		logVariableProcessing(a, variable);
		
		for ( Term value : D.get(variable) ) {
			logValueEvaluation(value);
			
			Substitution nextAssignment = createNextAssignment(a, variable, value);
			
			if ( areConstraintsSatisfied(variable, C_map, C_scope, nextAssignment)) {
				Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
				if ( solution != null ) {
					logDepthDecrease();
					return solution;
				}
			}
		}
		
		X.add(variable);
		logDepthDecrease();
		return null;
	}
	
	private void logSolutionFound(Substitution a) {
		if (verbose >= 1) {
			Logger.msg(loggerName, "solution=" + a);
		}
	}
	
	private Term extractNextVariable(List<Term> X) {
		Term x = X.get(0);
		X.remove(0);
		return x;
	}
	
	private void logVariableProcessing(Substitution a, Term x) {
		if (verbose >= 1) {
			Logger.msg(loggerName, "a=" + a);
			Logger.msg(loggerName, "x=" + x);
			Logger.incDepth();
		}
	}
	
	private void logValueEvaluation(Term v) {
		if (verbose >= 1) {
			Logger.msg(loggerName, "v=" + v);
			Logger.incDepth();
		}
	}
	
	private Substitution createNextAssignment(Substitution a, Term variable, Term value) {
		Substitution a_next = a.copy();
		a_next.add(variable, value);
		return a_next;
	}
	
	private boolean areConstraintsSatisfied(Term variable, Map<Term,List<Function>> C_map, 
										  Map<Term,List<Term>> C_scope, Substitution assignment) {
		List<Function> constraints = C_map.getOrDefault(variable, EmptyList);
		List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
		
		for (int i = 0; i < constraints.size(); i++) {
			Function constraintFunction = constraints.get(i);
			Term arguments = constraintScopes.get(i).substitute(assignment);
			
			Term result = constraintFunction.apply(arguments);
			
			if (verbose >= 1) {
				logConstraintEvaluation(constraintFunction, result);
			}
			
			if (!result.getBooleanValue()) {
				if (verbose >= 1) Logger.decDepth();
				return false;
			}
		}
		
		if (verbose >= 1) Logger.decDepth();
		return true;
	}
	
	private void logConstraintEvaluation(Function c_fun, Term result) {
		Logger.msg(loggerName, "Constraint: " + c_fun);
		Logger.msg(loggerName, "Result: " + result);
	}
	
	private void logDepthDecrease() {
		if (verbose >= 1) {
			Logger.decDepth();
		}
	}