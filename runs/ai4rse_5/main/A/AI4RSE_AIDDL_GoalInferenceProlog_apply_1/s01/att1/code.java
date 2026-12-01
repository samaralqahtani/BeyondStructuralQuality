public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	boolean satisfiable = true;

	for (Term query : queries) {
		logQueryStart(query);

		try {
			Term goal = query.get(0);
			Term signature = query.get(1);
			Term inferredGoal = inferGoal(goal, signature, knowledgeBase);

			if (inferredGoal == null) {
				satisfiable = false;
				log("Goal unreachable: " + goal);
				continue;
			}

			goals = (SetTerm) goals.remove(goal).add(inferredGoal);
			log("Usable goal: " + inferredGoal);
		} finally {
			logQueryEnd();
		}
	}

	log("New set of goals: " + goals);
	return createResult(satisfiable, goals);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	if (goal instanceof KeyValueTerm) {
		return inferKeyValueGoal(goal, signature, knowledgeBase);
	}

	return inferTuple(goal.asTuple(), signature.asTuple(), knowledgeBase);
}

private Term inferKeyValueGoal(Term goal, Term signature, Term knowledgeBase) {
	Term inferredKey = inferTuple(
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

	return inferredValue == null
			? null
			: Term.keyVal(inferredKey, inferredValue);
}

private Term inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		Term knowledgeBase) {

	List<Term> inferredTerms = new ArrayList<>(goal.size());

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

private Term createResult(boolean satisfiable, SetTerm goals) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, goals));
	return Term.list(result);
}

private void logQueryStart(Term query) {
	if (verbose >= 1) {
		Logger.msg(name, "Query: " + query);
		Logger.incDepth();
	}
}

private void logQueryEnd() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(name, message);
	}
}