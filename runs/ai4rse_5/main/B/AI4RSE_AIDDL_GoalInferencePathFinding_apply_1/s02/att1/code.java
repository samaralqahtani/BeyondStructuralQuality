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
		Term inferredGoal;

		try {
			inferredGoal = inferGoal(goal, signature, ontology);
		} finally {
			if (verbose >= 1) {
				Logger.decDepth();
			}
		}

		if (inferredGoal == null) {
			satisfiable = false;
			logUnreachableGoal(goal);
			continue;
		}

		if (verbose >= 1) {
			Logger.msg(name, "Usable goal: " + inferredGoal);
		}
		newGoals = (SetTerm) newGoals.remove(goal).add(inferredGoal);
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
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = keyValueGoal
			? goal.getKey().asTuple()
			: goal.asTuple();
	TupleTerm signatureTuple = keyValueGoal
			? signature.getKey().asTuple()
			: signature.asTuple();

	List<Term> inferredElements = inferTuple(
			goalTuple,
			signatureTuple,
			ontology);

	if (inferredElements == null) {
		return null;
	}

	Term inferredTuple = Term.tuple(inferredElements);
	if (!keyValueGoal) {
		return inferredTuple;
	}

	Term inferredValue = infer(
			goal.getValue(),
			signature.getValue(),
			ontology);

	return inferredValue == null
			? null
			: Term.keyVal(inferredTuple, inferredValue);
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