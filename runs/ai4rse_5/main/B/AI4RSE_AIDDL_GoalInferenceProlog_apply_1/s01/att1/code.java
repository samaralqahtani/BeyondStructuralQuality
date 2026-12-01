public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	SetTerm newGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		logQueryStart(query);

		Term goal = query.get(0);
		Term signature = query.get(1);
		Term result = inferGoal(goal, signature, knowledgeBase);

		if (result == null) {
			satisfiable = false;
			logUnreachableGoal(goal);
		} else {
			newGoals = (SetTerm) newGoals.remove(goal).add(result);
		}

		logQueryResult(result);
	}

	logNewGoals(newGoals);
	return createResult(satisfiable, newGoals);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = getTuplePart(goal, keyValueGoal);
	TupleTerm signatureTuple = getTuplePart(signature, keyValueGoal);

	List<Term> inferredTuple = new ArrayList<>();
	for (int i = 0; i < goalTuple.size(); i++) {
		Term inferred = infer(goalTuple.get(i), signatureTuple.get(i), knowledgeBase);
		if (inferred == null) {
			return null;
		}
		inferredTuple.add(inferred);
	}

	Term tupleResult = Term.tuple(inferredTuple);
	if (!keyValueGoal) {
		return tupleResult;
	}

	Term inferredValue = infer(
			goal.getValue(),
			signature.getValue(),
			knowledgeBase);

	return inferredValue == null
			? null
			: Term.keyVal(tupleResult, inferredValue);
}

private TupleTerm getTuplePart(Term term, boolean keyValueTerm) {
	return keyValueTerm
			? term.getKey().asTuple()
			: term.asTuple();
}

private void logQueryStart(Term query) {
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

private void logQueryResult(Term result) {
	if (verbose >= 1) {
		Logger.decDepth();
		Logger.msg(name, "Usable goal: " + result);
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