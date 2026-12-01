public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

	SetTerm newGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		logQuery(query);

		Term goal = query.get(0);
		Term signature = query.get(1);
		Term inferredGoal = null;

		try {
			inferredGoal = inferGoal(goal, signature, ontology);
			if (inferredGoal == null) {
				satisfiable = false;
				logUnreachableGoal(goal);
			} else {
				newGoals = (SetTerm) newGoals.remove(goal).add(inferredGoal);
			}
		} finally {
			finishQueryLogging(inferredGoal);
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

private Term inferGoal(Term goal, Term signature, TupleTerm ontology) {
	if (goal instanceof KeyValueTerm) {
		return inferKeyValueGoal(goal, signature, ontology);
	}

	List<Term> inferredTuple = inferTuple(
			goal.asTuple(),
			signature.asTuple(),
			ontology);

	return inferredTuple == null ? null : Term.tuple(inferredTuple);
}

private Term inferKeyValueGoal(
		Term goal,
		Term signature,
		TupleTerm ontology) {

	List<Term> inferredKey = inferTuple(
			goal.getKey().asTuple(),
			signature.getKey().asTuple(),
			ontology);

	if (inferredKey == null) {
		return null;
	}

	Term inferredValue = infer(
			goal.getValue(),
			signature.getValue(),
			ontology);

	if (inferredValue == null) {
		return null;
	}

	return Term.keyVal(Term.tuple(inferredKey), inferredValue);
}

private List<Term> inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		TupleTerm ontology) {

	List<Term> result = new ArrayList<>();

	for (int i = 0; i < goal.size(); i++) {
		Term inferredTerm = infer(goal.get(i), signature.get(i), ontology);
		if (inferredTerm == null) {
			return null;
		}
		result.add(inferredTerm);
	}

	return result;
}

private void logQuery(Term query) {
	if (verbose >= 1) {
		Logger.msg(name, "Query: " + query);
		Logger.incDepth();
	}
}

private void logUnreachableGoal(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Goal unreachable: " + goal);
	}
}

private void finishQueryLogging(Term inferredGoal) {
	if (verbose >= 1) {
		Logger.decDepth();
		Logger.msg(name, "Usable goal: " + inferredGoal);
	}
}