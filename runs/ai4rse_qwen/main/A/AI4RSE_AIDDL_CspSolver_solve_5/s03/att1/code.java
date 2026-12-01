private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			return handleEmptyX(a);
		}
		
		Term x = X.remove(0);
		logTermInfo(a, x);
		
		for ( Term v : D.get(x) ) {
			Substitution aNext = processTerm(x, v, a);
			if (aNext == null) continue;
			
			Substitution solution = solveRecursive(X, C_map, C_scope, aNext, x);
			if (solution != null) {
				if (verbose >= 1) Logger.decDepth();
				return solution;
			}
		}
		
		X.add(0, x);
		if (verbose >= 1) Logger.decDepth();
		return null;
	}
	
	private Substitution handleEmptyX(Substitution a) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "solution=" + a);
		}
		return a;
	}
	
	private void logTermInfo(Substitution a, Term x) {
		if (verbose >= 1) {
			Logger.msg(this.loggerName, "a=" + a);
			Logger.msg(this.loggerName, "x=" + x);
			Logger.incDepth();
		}
	}
	
	private Substitution processTerm(Term x, Term v, Substitution a) {
		if (verbose >= 1) Logger.msg(this.loggerName, "v=" + v);
		Substitution aNext = a.copy();
		aNext.add(x, v);
		
		if (verbose >= 1) Logger.incDepth();
		
		if (!checkConstraints(x, aNext, C_map, C_scope)) {
			if (verbose >= 1) Logger.decDepth();
			return null;
		}
		
		if (verbose >= 1) Logger.decDepth();
		return aNext;
	}
	
	private boolean checkConstraints(Term x, Substitution aNext, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope) {
		List<Function> C_x = C_map.getOrDefault(x, EmptyList);
		List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);
		
		for (int i = 0; i < C_x.size(); i++) {
			Function cFun = C_x.get(i);
			Term args = C_scopes_x.get(i).substitute(aNext);
			Term result = cFun.apply(args);
			
			if (verbose >= 1) {
				Logger.msg(this.loggerName, "Constraint: " + cFun);
				Logger.msg(this.loggerName, "Result: " + result);
			}
			
			if (!result.getBooleanValue()) {
				return false;
			}
		}
		return true;
	}
	
	private Substitution solveRecursive(List<Term> X, Map<Term,List<Function>> C_map, 
			Map<Term,List<Term>> C_scope, Substitution aNext, Term x) {
		Substitution solution = solve(X, D, C_map, C_scope, aNext);
		return solution;
	}