public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

	SetTerm updatedGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		if (verbose >= 1) {
			Logger.msg(name, "Query: " + query);
			Logger.incDepth();
		}

		Term goal = query.get(0);
		Term inferredGoal = inferGoal(goal, query.get(1), ontology);

		if (inferredGoal == null) {
			satisfiable = false;
		} else {
			updatedGoals = (SetTerm) updatedGoals.remove(goal).add(inferredGoal);
		}

		if (verbose >= 1) {
			if (inferredGoal == null) {
				Logger.msg(name, "Goal unreachable: " + goal);
			}
			Logger.decDepth();
			Logger.msg(name, "Usable goal: " + inferredGoal);
		}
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
	Term tupleGoal = goal;
	Term tupleSignature = signature;

	if (keyValueGoal) {
		tupleGoal = goal.getKey();
		tupleSignature = signature.getKey();
	}

	TupleTerm goalElements = tupleGoal.asTuple();
	TupleTerm signatureElements = tupleSignature.asTuple();
	List<Term> inferredElements = new ArrayList<>();

	for (int i = 0; i < goalElements.size(); i++) {
		Term inferredElement = infer(
				goalElements.get(i),
				signatureElements.get(i),
				ontology);

		if (inferredElement == null) {
			return null;
		}
		inferredElements.add(inferredElement);
	}

	Term inferredTuple = Term.tuple(inferredElements);
	if (!keyValueGoal) {
		return inferredTuple;
	}

	Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
	if (inferredValue == null) {
		return null;
	}

	return Term.keyVal(inferredTuple, inferredValue);
}