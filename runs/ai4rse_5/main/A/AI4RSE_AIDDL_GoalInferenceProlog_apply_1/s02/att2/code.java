public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));
	boolean satisfiable = true;

	for (Term query : queries) {
		Term goal = query.get(0);
		Term signature = query.get(1);

		runWhenVerbose(() -> {
			Logger.msg(name, "Query: " + query);
			Logger.incDepth();
		});

		Term inferredGoal;
		try {
			inferredGoal = inferGoal(goal, signature, knowledgeBase);
		} finally {
			runWhenVerbose(Logger::decDepth);
		}

		if (inferredGoal == null) {
			satisfiable = false;
			runWhenVerbose(() ->
					Logger.msg(name, "Goal unreachable: " + goal));
		} else {
			goals = (SetTerm) goals.remove(goal).add(inferredGoal);
		}

		Term result = inferredGoal;
		runWhenVerbose(() ->
				Logger.msg(name, "Usable goal: " + result));
	}

	SetTerm updatedGoals = goals;
	runWhenVerbose(() ->
			Logger.msg(name, "New set of goals: " + updatedGoals));

	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
	return Term.list(result);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	if (goal instanceof KeyValueTerm) {
		return inferKeyValueGoal(goal, signature, knowledgeBase);
	}
	return inferTupleGoal(goal.asTuple(), signature.asTuple(), knowledgeBase);
}

private Term inferKeyValueGoal(
		Term goal,
		Term signature,
		Term knowledgeBase) {

	Term inferredKey = inferTupleGoal(
			goal.getKey().asTuple(),
			signature.getKey().asTuple(),
			knowledgeBase);

	if (inferredKey == null) {
		return null;
	}

	Term inferredValue = infer(
			goal.getValue(),
			signature.getValue(),
			knowledgeBase);

	if (inferredValue == null) {
		return null;
	}

	return Term.keyVal(inferredKey, inferredValue);
}

private Term inferTupleGoal(
		TupleTerm goal,
		TupleTerm signature,
		Term knowledgeBase) {

	List<Term> inferredTerms = new ArrayList<>(goal.size());

	for (int i = 0; i < goal.size(); i++) {
		Term inferredTerm = infer(goal.get(i), signature.get(i), knowledgeBase);
		if (inferredTerm == null) {
			return null;
		}
		inferredTerms.add(inferredTerm);
	}

	return Term.tuple(inferredTerms);
}

private void runWhenVerbose(Runnable action) {
	if (verbose >= 1) {
		action.run();
	}
}