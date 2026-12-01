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
		Term inferredGoal = inferGoal(goal, signature, ontology);

		if (inferredGoal == null) {
			satisfiable = false;
			logUnreachableGoal(goal);
		} else {
			newGoals = (SetTerm) newGoals.remove(goal).add(inferredGoal);
		}

		logUsableGoal(inferredGoal);
	}

	logNewGoals(newGoals);
	return createResult(satisfiable, newGoals);
}

private Term inferGoal(Term goal, Term signature, TupleTerm ontology) {
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = getTuplePart(goal, keyValueGoal);
	TupleTerm signatureTuple = getTuplePart(signature, keyValueGoal);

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

private TupleTerm getTuplePart(Term term, boolean keyValueTerm) {
	return keyValueTerm ? term.getKey().asTuple() : term.asTuple();
}

private List<Term> inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		TupleTerm ontology) {
	List<Term> result = new ArrayList<>();

	for (int i = 0; i < goal.size(); i++) {
		Term inferred = infer(goal.get(i), signature.get(i), ontology);
		if (inferred == null) {
			return null;
		}
		result.add(inferred);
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

private void logUsableGoal(Term goal) {
	if (verbose >= 1) {
		Logger.decDepth();
		Logger.msg(name, "Usable goal: " + goal);
	}
}

private void logNewGoals(SetTerm goals) {
	if (verbose >= 1) {
		Logger.msg(name, "New set of goals: " + goals);
	}
}

private Term createResult(boolean satisfiable, SetTerm goals) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, goals));
	return Term.list(result);
}