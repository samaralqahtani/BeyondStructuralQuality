private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			logSolutionFound(a);
			return a;
		}
		
		Term currentVariable = extractCurrentVariable(X);
		
		logVariableAssignmentAttempt(a, currentVariable);
		
		for ( Term value : D.get(currentVariable) ) {
			logValueAttempt(value);
			
			Substitution nextAssignment = createNextAssignment(a, currentVariable, value);
			
			if (areConstraintsSatisfied(currentVariable, C_map, C_scope, nextAssignment)) {
				Substitution solution = solve(X, D, C_map, C_scope, nextAssignment);
				if ( solution != null ) {
					logDepthDecrement();
					return solution;
				}
			}
		}
		
		restoreVariable(X, currentVariable);
		logDepthDecrement();
		return null;
	}
	
	private Term extractCurrentVariable(List<Term> variables) {
		Term variable = variables.get(0);
		variables.remove(0);
		return variable;
	}
	
	private void logSolutionFound(Substitution assignment) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "solution=" + assignment);
		}
	}
	
	private void logVariableAssignmentAttempt(Substitution assignment, Term variable) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "a=" + assignment);
			Logger.msg(this.loggerName, "x=" + variable);
			Logger.incDepth();
		}
	}
	
	private void logValueAttempt(Term value) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "v=" + value);
		}
	}
	
	private void logDepthDecrement() {
		if (verbose >= 1) {
			Logger.decDepth();
		}
	}
	
	private Substitution createNextAssignment(Substitution current, Term variable, Term value) {
		Substitution next = current.copy();
		next.add(variable, value);
		return next;
	}
	
	private boolean areConstraintsSatisfied(Term variable, Map<Term,List<Function>> constraintMap, 
										  Map<Term,List<Term>> constraintScope, Substitution assignment) {
		List<Function> constraints = constraintMap.getOrDefault(variable, EmptyList);
		List<Term> scopes = constraintScope.getOrDefault(variable, EmptyTermList);
		
		if (verbose >= 1) {
			Logger.incDepth();
		}
		
		boolean satisfied = checkAllConstraints(constraints, scopes, assignment);
		
		if (verbose >= 1) {
			Logger.decDepth();
		}
		
		return satisfied;
	}
	
	private boolean checkAllConstraints(List<Function> constraints, List<Term> scopes, Substitution assignment) {
		for (int i = 0; i < constraints.size(); i++) {
			Function constraintFunction = constraints.get(i);
			Term arguments = scopes.get(i).substitute(assignment);
			Term result = constraintFunction.apply(arguments);
			
			logConstraintEvaluation(constraintFunction, result);
			
			if (!result.getBooleanValue()) {
				return false;
			}
		}
		return true;
	}
	
	private void logConstraintEvaluation(Function constraint, Term result) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "Constraint: " + constraint);
			Logger.msg(this.loggerName, "Result: " + result);
		}
	}
	
	private void restoreVariable(List<Term> variables, Term variable) {
		variables.add(variable);
	}