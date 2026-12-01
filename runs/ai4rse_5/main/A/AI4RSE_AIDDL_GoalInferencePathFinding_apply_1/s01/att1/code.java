public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

	SetTerm updatedGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		Term goal = query.get(0);
		Term signature = query.get(1);
		boolean loggingEnabled = verbose >= 1;

		if (loggingEnabled) {
			Logger.msg(name, "Query: " + query);
			Logger.incDepth();
		}

		Term inferredGoal;
		try {
			inferredGoal = inferGoal(goal, signature, ontology);
			if (inferredGoal == null && loggingEnabled) {
				Logger.msg(name, "Goal unreachable: " + goal);
			}
		} finally {
			if (loggingEnabled) {
				Logger.decDepth();
			}
		}

		if (inferredGoal == null) {
			satisfiable = false;
			continue;
		}

		if (loggingEnabled) {
			Logger.msg(name, "Usable goal: " + inferredGoal);
		}
		updatedGoals = (SetTerm) updatedGoals.remove(goal).add(inferredGoal);
	}

	if (verbose >= 1) {
		Logger.msg(name, "New set of goals: " + updatedGoals);
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, updatedGoals));
	return Term.list(result);
}

private Term inferGoal(Term goal, Term signature, TupleTerm ontology) {
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = keyValueGoal ? goal.getKey().asTuple() : goal.asTuple();
	TupleTerm signatureTuple = keyValueGoal
			? signature.getKey().asTuple()
			: signature.asTuple();

	List<Term> inferredTuple = inferTuple(goalTuple, signatureTuple, ontology);
	if (inferredTuple == null) {
		return null;
	}

	if (!keyValueGoal) {
		return Term.tuple(inferredTuple);
	}

	Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
	if (inferredValue == null) {
		return null;
	}

	return Term.keyVal(Term.tuple(inferredTuple), inferredValue);
}

private List<Term> inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		TupleTerm ontology) {
	List<Term> inferredTerms = new ArrayList<>();

	for (int i = 0; i < goal.size(); i++) {
		Term inferredTerm = infer(goal.get(i), signature.get(i), ontology);
		if (inferredTerm == null) {
			return null;
		}
		inferredTerms.add(inferredTerm);
	}

	return inferredTerms;
}