public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));
	boolean satisfiable = true;

	for (Term query : queries) {
		Term goal = query.get(0);
		logQuery(goal, query);

		Term inferredGoal = inferGoal(goal, query.get(1), knowledgeBase);
		if (inferredGoal == null) {
			satisfiable = false;
		} else {
			goals = (SetTerm) goals.remove(goal).add(inferredGoal);
		}

		logInference(goal, inferredGoal);
	}

	logGoals(goals);
	return createResult(satisfiable, goals);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	Term goalKey = keyValueGoal ? goal.getKey() : goal;
	Term signatureKey = keyValueGoal ? signature.getKey() : signature;
	Term inferredKey = inferTuple(goalKey.asTuple(), signatureKey.asTuple(), knowledgeBase);

	if (inferredKey == null || !keyValueGoal) {
		return inferredKey;
	}

	Term inferredValue = infer(goal.getValue(), signature.getValue(), knowledgeBase);
	return inferredValue == null ? null : Term.keyVal(inferredKey, inferredValue);
}

private Term inferTuple(TupleTerm goal, TupleTerm signature, Term knowledgeBase) {
	List<Term> inferredTerms = new ArrayList<>();

	for (int i = 0; i < goal.size(); i++) {
		Term inferredTerm = infer(goal.get(i), signature.get(i), knowledgeBase);
		if (inferredTerm == null) {
			return null;
		}
		inferredTerms.add(inferredTerm);
	}

	return Term.tuple(inferredTerms);
}

private void logQuery(Term goal, Term query) {
	if (verbose >= 1) {
		Logger.msg(name, "Query: " + query);
		Logger.incDepth();
	}
}

private void logInference(Term goal, Term inferredGoal) {
	if (verbose >= 1) {
		if (inferredGoal == null) {
			Logger.msg(name, "Goal unreachable: " + goal);
		}
		Logger.decDepth();
		Logger.msg(name, "Usable goal: " + inferredGoal);
	}
}

private void logGoals(SetTerm goals) {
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