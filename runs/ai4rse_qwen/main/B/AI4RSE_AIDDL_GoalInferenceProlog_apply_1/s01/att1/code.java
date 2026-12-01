public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm Q = args.get(Term.sym("query")).asSet();
		Term KB = args.get(Term.sym("kb"));
		
		SetTerm new_goals = g;
		boolean sat = true;
		Set<Term> inferredGoals = new HashSet<>();
		
		for ( Term q : Q ) {
			if ( verbose >= 1 ) {
				Logger.msg(name, "Query: " + q);
				Logger.incDepth();
			}
			
			QueryResult result = processQuery(q, KB);
			if (!result.isReachable) {
				if ( verbose >= 1 ) Logger.msg(name, "Goal unreachable: " + q.get(0));
				sat = false;
				if ( verbose >= 1 ) Logger.decDepth();
				break;
			}
			
			if ( verbose >= 1 ) {
				Logger.decDepth();
				Logger.msg(name, "Usable goal: " + result.term);
			}
			
			if ( result.term != null ) {
				inferredGoals.add(result.term);
				new_goals = (SetTerm) new_goals.remove(q.get(0)).add(result.term);
			}
		}
		
		if ( verbose >= 1 ) {
			Logger.msg(name, "New set of goals: " + new_goals);
		}
		
		LockableList rList = new LockableList();
		rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
		rList.add(Term.keyVal(PlanningTerm.Goal, new_goals));
		return Term.list(rList);
	}
	
	private QueryResult processQuery(Term q, Term KB) {
		Term goal = q.get(0);
		Term sig  = q.get(1);
		
		boolean isKeyValuePair = (goal instanceof KeyValueTerm);
		TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
		TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
		
		List<Term> tuple_result = new ArrayList<>();
		for ( int i = 0 ; i < t_goal.size() ; i++ ) {
			Term r = infer( t_goal.get(i), t_sig.get(i), KB);
			if ( r == null ) {
				return new QueryResult(false, null);
			}
			tuple_result.add(r);
		}
		
		if ( isKeyValuePair ) {
			Term r = infer( goal.getValue(), sig.getValue(), KB);
			if ( r == null ) {
				return new QueryResult(false, null);
			}
			Term result = Term.keyVal(Term.tuple(tuple_result), r);
			return new QueryResult(true, result);
		} 
		
		Term result = Term.tuple(tuple_result);
		return new QueryResult(true, result);
	}
	
	private static class QueryResult {
		final boolean isReachable;
		final Term term;
		
		QueryResult(boolean isReachable, Term term) {
			this.isReachable = isReachable;
			this.term = term;
		}
	}