public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm Q = args.get(Term.sym("query")).asSet();
		Term KB = args.get(Term.sym("kb"));
		
		SetTerm new_goals = g;
		boolean sat = true;
		Set<Term> inferredGoals = new HashSet<>();
		
		for ( Term q : Q ) {
			QueryResult result = processQuery(q, KB);
			if (!result.goalReachable) {
				sat = false;
				continue;
			}
			
			if (verbose >= 1) {
				Logger.msg(name, "Usable goal: " + result.formattedResult);
			}
			
			if (result.formattedResult != null) {
				inferredGoals.add(result.formattedResult);
				new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.formattedResult);
			}
		}
		
		if (verbose >= 1) {
			Logger.msg(name, "New set of goals: " + new_goals);
		}
		
		LockableList rList = new LockableList();
		rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
		rList.add(Term.keyVal(PlanningTerm.Goal, new_goals));
		return Term.list(rList);
	}
	
	private QueryResult processQuery(Term q, Term KB) {
		if (verbose >= 1) {
			Logger.msg(name, "Query: " + q);
			Logger.incDepth();
		}
		
		Term goal = q.get(0);
		Term sig = q.get(1);
		
		boolean isKeyValuePair = (goal instanceof KeyValueTerm);
		TupleTerm t_goal = isKeyValuePair ? goal.getKey().asTuple() : goal.asTuple();
		TupleTerm t_sig = isKeyValuePair ? sig.getKey().asTuple() : sig.asTuple();
		
		List<Term> tupleResult = new ArrayList<>();
		for (int i = 0; i < t_goal.size(); i++) {
			Term r = infer(t_goal.get(i), t_sig.get(i), KB);
			if (r == null) {
				if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
				return new QueryResult(false, null, goal);
			}
			tupleResult.add(r);
		}
		
		Term formattedResult = null;
		if (isKeyValuePair) {
			Term r = infer(goal.getValue(), sig.getValue(), KB);
			if (r == null) {
				if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
				return new QueryResult(false, null, goal);
			}
			formattedResult = Term.keyVal(Term.tuple(tupleResult), r);
		} else {
			formattedResult = Term.tuple(tupleResult);
		}
		
		if (verbose >= 1) {
			Logger.decDepth();
		}
		
		return new QueryResult(true, formattedResult, goal);
	}
	
	private static class QueryResult {
		final boolean goalReachable;
		final Term formattedResult;
		final Term originalGoal;
		
		QueryResult(boolean goalReachable, Term formattedResult, Term originalGoal) {
			this.goalReachable = goalReachable;
			this.formattedResult = formattedResult;
			this.originalGoal = originalGoal;
		}
	}