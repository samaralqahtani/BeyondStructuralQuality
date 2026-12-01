private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			logSolution(a);
			return a;
		}
		
		Term variable = extractNextVariable(X);
		logVariableAssignment(a, variable);
		
		return findSolutionForVariable(variable, X, D, C_map, C_scope, a);
	}
	
	private void logSolution(Substitution a) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "solution=" + a);
		}
	}
	
	private Term extractNextVariable(List<Term> X) {
		Term x = X.get(0);
		X.remove(0);
		return x;
	}
	
	private void logVariableAssignment(Substitution a, Term x) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "a=" + a);
			Logger.msg(this.loggerName, "x=" + x);
			Logger.incDepth();
		}
	}
	
	private Substitution findSolutionForVariable(Term variable, List<Term> X, Map<Term,List<Term>> D, 
												Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, 
												Substitution a) {
		for (Term value : D.get(variable)) {
			if (verbose >= 1) Logger.msg(this.loggerName, "v=" + value);
			
			Substitution nextAssignment = createNextAssignment(a, variable, value);
			
			if (checkConstraintsSatisfied(variable, C_map, C_scope, nextAssignment)) {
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
	
	private Substitution createNextAssignment(Substitution a, Term variable, Term value) {
		Substitution a_next = a.copy();
		a_next.add(variable, value);
		
		if (verbose >= 1) Logger.incDepth();
		return a_next;
	}
	
	private boolean checkConstraintsSatisfied(Term variable, Map<Term,List<Function>> C_map, 
											  Map<Term,List<Term>> C_scope, Substitution assignment) {
		boolean constraintsSatisfied = true;
		
		List<Function> constraintFunctions = C_map.getOrDefault(variable, EmptyList);
		List<Term> constraintScopes = C_scope.getOrDefault(variable, EmptyTermList);
		
		for (int i = 0; i < constraintFunctions.size(); i++) {
			Function constraintFunction = constraintFunctions.get(i);
			Term arguments = constraintScopes.get(i).substitute(assignment);
			
			Term result = constraintFunction.apply(arguments);
			
			if (verbose >= 1) {
				Logger.msg(this.loggerName, "Constraint: " + constraintFunction);
				Logger.msg(this.loggerName, "Result: " + result);
			}
			
			if (!result.getBooleanValue()) {
				constraintsSatisfied = false;
				break;
			}
		}
		
		if (verbose >= 1) Logger.decDepth();
		return constraintsSatisfied;
	}