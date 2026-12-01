private Substitution solve( List<Term> X, Map<Term,List<Term>> D, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a ) {
		if ( X.isEmpty() ) {
			return handleEmptyX(a);
		}
		
		Term x = X.remove(0);
		
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "a="+a);
			Logger.msg(this.loggerName, "x="+x);
			Logger.incDepth();
		}
		
		for ( Term v : D.get(x) ) {
			Substitution a_next = a.copy();
			a_next.add(x, v);
			
			if ( checkConstraints(x, C_map, C_scope, a_next) ) {
				Substitution solution = solve(X, D, C_map, C_scope, a_next);
				if ( solution != null ) {
					if ( verbose >= 1 ) Logger.decDepth();
					return solution;
				}
			}
		}
		
		X.add(0, x);
		if ( verbose >= 1 ) Logger.decDepth();
		return null;
	}
	
	private Substitution handleEmptyX(Substitution a) {
		if ( verbose >= 1 ) {
			Logger.msg(this.loggerName, "solution="+a);
		}
		return a;
	}
	
	private boolean checkConstraints(Term x, Map<Term,List<Function>> C_map, Map<Term,List<Term>> C_scope, Substitution a_next) {
		if ( verbose >= 1 ) Logger.incDepth();
		
		List<Function> C_x = C_map.getOrDefault(x, EmptyList);
		List<Term> C_scopes_x = C_scope.getOrDefault(x, EmptyTermList);
		
		for ( int i = 0 ; i < C_x.size() ; i++ ) {
			Function c_fun = C_x.get(i);
			Term args = C_scopes_x.get(i).substitute(a_next);
			
			Term result = c_fun.apply(args);
			
			if ( verbose >= 1 ) {
				Logger.msg(this.loggerName, "Constraint: " + c_fun);
				Logger.msg(this.loggerName, "Result: " + result);					
			}
			
			if ( !result.getBooleanValue() ) {
				if ( verbose >= 1 ) Logger.decDepth();
				return false;
			}
		}
		
		if ( verbose >= 1 ) Logger.decDepth();
		return true;
	}