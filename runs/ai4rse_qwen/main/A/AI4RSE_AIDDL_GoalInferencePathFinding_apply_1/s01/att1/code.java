public Term apply( Term args ) {
		SetTerm g = args.get(PlanningTerm.Goal).asSet();
		SetTerm Q = args.get(Term.sym("query")).asSet();
		TupleTerm O = args.get(Term.sym("ontology")).asTuple();
		
		SetTerm new_goals = g;
		boolean sat = true;
		Set<Term> inferredGoals = new HashSet<>();
		
		for ( Term q : Q ) {
			QueryResult result = processQuery(q, O);
			if ( !result.reachable ) {
				sat = false;
				continue;
			}
			
			logUsableGoal(result.term);
			if ( result.term != null ) {
				inferredGoals.add(result.term);
				new_goals = (SetTerm) new_goals.remove(result.originalGoal).add(result.term);
			}
		}
		
		logNewGoals(new_goals);
		return createResult(sat, new_goals);
	}
	
	private QueryResult processQuery(Term q, TupleTerm ontology) {
		if ( verbose >= 1 ) {
			Logger.msg(name, "Query: " + q);
			Logger.incDepth();
		}
		
		Term goal = q.get(0);
		Term sig = q.get(1);
		boolean isKeyValuePair = (goal instanceof KeyValueTerm);
		
		QueryTerms terms = extractQueryTerms(goal, sig, isKeyValuePair);
		List<Term> tupleResult = new ArrayList<>();
		
		for (int i = 0; i < terms.goalTuple.size(); i++) {
			Term inferred = infer(terms.goalTuple.get(i), terms.sigTuple.get(i), ontology);
			if (inferred == null) {
				return handleUnreachableGoal(goal, isKeyValuePair);
			}
			tupleResult.add(inferred);
		}
		
		return buildFinalResult(goal, sig, tupleResult, isKeyValuePair, terms);
	}
	
	private QueryTerms extractQueryTerms(Term goal, Term sig, boolean isKeyValuePair) {
		if (isKeyValuePair) {
			return new QueryTerms(
				goal.getKey().asTuple(),
				sig.getKey().asTuple()
			);
		} else {
			return new QueryTerms(
				goal.asTuple(),
				sig.asTuple()
			);
		}
	}
	
	private QueryResult buildFinalResult(Term goal, Term sig, List<Term> tupleResult, 
			boolean isKeyValuePair, QueryTerms terms) {
		if (isKeyValuePair) {
			Term valueResult = infer(goal.getValue(), sig.getValue(), terms.goalTuple);
			if (valueResult == null) {
				return handleUnreachableGoal(goal, isKeyValuePair);
			}
			tupleResult.add(valueResult);
			return new QueryResult(Term.keyVal(Term.tuple(tupleResult), valueResult), goal, true);
		} else {
			return new QueryResult(Term.tuple(tupleResult), goal, true);
		}
	}
	
	private QueryResult handleUnreachableGoal(Term goal, boolean isKeyValuePair) {
		if (verbose >= 1) {
			Logger.msg(name, "Goal unreachable: " + goal);
			Logger.decDepth();
		}
		return new QueryResult(null, goal, false);
	}
	
	private void logUsableGoal(Term result) {
		if (verbose >= 1) {
			Logger.decDepth();
			Logger.msg(name, "Usable goal: " + result);
		}
	}
	
	private void logNewGoals(SetTerm newGoals) {
		if (verbose >= 1) {
			Logger.msg(name, "New set of goals: " + newGoals);
		}
	}
	
	private Term createResult(boolean sat, SetTerm newGoals) {
		LockableList rList = new LockableList();
		rList.add(Term.keyVal(LogicTerm.SAT, Term.bool(sat)));
		rList.add(Term.keyVal(PlanningTerm.Goal, newGoals));
		return Term.list(rList);
	}
	
	private static class QueryTerms {
		final TupleTerm goalTuple;
		final TupleTerm sigTuple;
		
		QueryTerms(TupleTerm goalTuple, TupleTerm sigTuple) {
			this.goalTuple = goalTuple;
			this.sigTuple = sigTuple;
		}
	}
	
	private static class QueryResult {
		final Term term;
		final Term originalGoal;
		final boolean reachable;
		
		QueryResult(Term term, Term originalGoal, boolean reachable) {
			this.term = term;
			this.originalGoal = originalGoal;
			this.reachable = reachable;
		}
	}