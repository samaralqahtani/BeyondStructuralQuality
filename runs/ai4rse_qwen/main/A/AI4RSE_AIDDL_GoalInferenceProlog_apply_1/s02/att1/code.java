public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm Q = args.get(Term.sym("query")).asSet();
		Term KB = args.get(Term.sym("kb"));
		
		QueryResult queryResult = processQueries(Q, KB);
		
		SetTerm newGoals = updateGoals(g, queryResult.inferredGoals);
		
		if (verbose >= 1) {
			Logger.msg(name, "New set of goals: " + newGoals);
		}
		
		return createResult(queryResult.satisfiable, newGoals);
	}
	
	private QueryResult processQueries(SetTerm queries, Term kb) {
		boolean satisfiable = true;
		Set<Term> inferredGoals = new HashSet<>();
		
		for (Term query : queries) {
			QueryProcessingResult result = processSingleQuery(query, kb);
			if (!result.reachable) {
				satisfiable = false;
			}
			if (result.result != null) {
				inferredGoals.add(result.result);
			}
		}
		
		return new QueryResult(satisfiable, inferredGoals);
	}
	
	private QueryProcessingResult processSingleQuery(Term query, Term kb) {
		if (verbose >= 1) {
			Logger.msg(name, "Query: " + query);
			Logger.incDepth();
		}
		
		Term goal = query.get(0);
		Term sig = query.get(1);
		
		boolean isKeyValuePair = (goal instanceof KeyValueTerm);
		TupleTerm tGoal = extractTuple(goal, isKeyValuePair);
		TupleTerm tSig = extractTuple(sig, isKeyValuePair);
		
		List<Term> tupleResult = new ArrayList<>();
		boolean goalReachable = processTupleElements(tGoal, tSig, kb, tupleResult);
		
		Term result = null;
		if (goalReachable) {
			if (isKeyValuePair) {
				result = processKeyValueGoal(goal, sig, kb, tupleResult);
				goalReachable = (result != null);
			} else {
				result = Term.tuple(tupleResult);
			}
		}
		
		if (verbose >= 1) {
			Logger.decDepth();
			Logger.msg(name, "Usable goal: " + result);
		}
		
		return new QueryProcessingResult(goalReachable, result);
	}
	
	private TupleTerm extractTuple(Term term, boolean isKeyValuePair) {
		if (isKeyValuePair) {
			return term.getKey().asTuple();
		} else {
			return term.asTuple();
		}
	}
	
	private boolean processTupleElements(TupleTerm goal, TupleTerm sig, Term kb, List<Term> results) {
		for (int i = 0; i < goal.size(); i++) {
			Term inferred = infer(goal.get(i), sig.get(i), kb);
			if (inferred != null) {
				results.add(inferred);
			} else {
				if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
				return false;
			}
		}
		return true;
	}
	
	private Term processKeyValueGoal(Term goal, Term sig, Term kb, List<Term> tupleResult) {
		Term valueResult = infer(goal.getValue(), sig.getValue(), kb);
		if (valueResult != null) {
			tupleResult.add(valueResult);
			return Term.keyVal(Term.tuple(tupleResult.subList(0, tupleResult.size()-1)), valueResult);
		} else {
			if (verbose >= 1) Logger.msg(name, "Goal unreachable: " + goal);
			return null;
		}
	}
	
	private SetTerm updateGoals(SetTerm originalGoals, Set<Term> inferredGoals) {
		SetTerm newGoals = originalGoals;
		for (Term inferredGoal : inferredGoals) {
			newGoals = (SetTerm) newGoals.remove(inferredGoal).add(inferredGoal);
		}
		return newGoals;
	}
	
	private Term createResult(boolean satisfiable, SetTerm goals) {
		LockableList rList = new LockableList();
		rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
		rList.add(Term.keyVal(PlanningTerm.Goal, goals));
		return Term.list(rList);
	}
	
	private static class QueryResult {
		final boolean satisfiable;
		final Set<Term> inferredGoals;
		
		QueryResult(boolean satisfiable, Set<Term> inferredGoals) {
			this.satisfiable = satisfiable;
			this.inferredGoals = inferredGoals;
		}
	}
	
	private static class QueryProcessingResult {
		final boolean reachable;
		final Term result;
		
		QueryProcessingResult(boolean reachable, Term result) {
			this.reachable = reachable;
			this.result = result;
		}
	}