public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	SetTerm newGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		logQuery(query);

		Term goal = query.get(0);
		Term signature = query.get(1);
		Term inferredGoal;

		try {
			inferredGoal = inferGoal(goal, signature, knowledgeBase);
			if (inferredGoal == null) {
				satisfiable = false;
				logUnreachableGoal(goal);
			}
		} finally {
			endQueryLogging();
		}

		logUsableGoal(inferredGoal);

		if (inferredGoal != null) {
			newGoals = (SetTerm) newGoals.remove(goal).add(inferredGoal);
		}
	}

	if (verbose >= 1) {
		Logger.msg(name, "New set of goals: " + newGoals);
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, newGoals));
	return Term.list(result);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = keyValueGoal
			? goal.getKey().asTuple()
			: goal.asTuple();
	TupleTerm signatureTuple = keyValueGoal
			? signature.getKey().asTuple()
			: signature.asTuple();

	Term inferredTuple = inferTuple(goalTuple, signatureTuple, knowledgeBase);
	if (inferredTuple == null || !keyValueGoal) {
		return inferredTuple;
	}

	Term inferredValue = infer(
			goal.getValue(),
			signature.getValue(),
			knowledgeBase);

	return inferredValue == null
			? null
			: Term.keyVal(inferredTuple, inferredValue);
}

private Term inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		Term knowledgeBase) {
	List<Term> inferredTerms = new ArrayList<>();

	for (int i = 0; i < goal.size(); i++) {
		Term inferredTerm = infer(
				goal.get(i),
				signature.get(i),
				knowledgeBase);

		if (inferredTerm == null) {
			return null;
		}
		inferredTerms.add(inferredTerm);
	}

	return Term.tuple(inferredTerms);
}

private void logQuery(Term query) {
	if (verbose >= 1) {
		Logger.msg(name, "Query: " + query);
		Logger.incDepth();
	}
}

private void endQueryLogging() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private void logUnreachableGoal(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Goal unreachable: " + goal);
	}
}

private void logUsableGoal(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Usable goal: " + goal);
	}
}