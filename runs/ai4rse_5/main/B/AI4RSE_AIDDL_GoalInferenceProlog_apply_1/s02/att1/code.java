public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	boolean satisfiable = true;

	for (Term query : queries) {
		logQueryStart(query);

		Term goal = query.get(0);
		Term signature = query.get(1);
		Term inferredGoal = null;

		try {
			inferredGoal = inferGoal(goal, signature, knowledgeBase);
			if (inferredGoal == null) {
				satisfiable = false;
				logUnreachableGoal(goal);
			}
		} finally {
			logQueryEnd(inferredGoal);
		}

		if (inferredGoal != null) {
			goals = (SetTerm) goals.remove(goal).add(inferredGoal);
		}
	}

	if (verbose >= 1) {
		Logger.msg(name, "New set of goals: " + goals);
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, goals));
	return Term.list(result);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	if (goal instanceof KeyValueTerm) {
		return inferKeyValueGoal(goal, signature, knowledgeBase);
	}

	List<Term> inferredTerms = inferTuple(
			goal.asTuple(),
			signature.asTuple(),
			knowledgeBase);

	return inferredTerms == null ? null : Term.tuple(inferredTerms);
}

private Term inferKeyValueGoal(Term goal, Term signature, Term knowledgeBase) {
	List<Term> inferredKey = inferTuple(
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

	return Term.keyVal(Term.tuple(inferredKey), inferredValue);
}

private List<Term> inferTuple(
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

	return inferredTerms;
}

private void logQueryStart(Term query) {
	if (verbose >= 1) {
		Logger.msg(name, "Query: " + query);
		Logger.incDepth();
	}
}

private void logQueryEnd(Term inferredGoal) {
	if (verbose >= 1) {
		Logger.decDepth();
		Logger.msg(name, "Usable goal: " + inferredGoal);
	}
}

private void logUnreachableGoal(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Goal unreachable: " + goal);
	}
}