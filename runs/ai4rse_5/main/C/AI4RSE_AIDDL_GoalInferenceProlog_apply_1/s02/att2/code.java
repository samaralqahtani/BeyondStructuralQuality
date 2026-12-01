public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	SetTerm updatedGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		Term goal = query.get(0);
		Term signature = query.get(1);

		log("Query: " + query);
		Term inferredGoal = inferGoal(goal, signature, knowledgeBase);

		if (inferredGoal == null) {
			satisfiable = false;
			log("Goal unreachable: " + goal);
		} else {
			updatedGoals = (SetTerm) updatedGoals.remove(goal).add(inferredGoal);
		}

		log("Usable goal: " + inferredGoal);
	}

	log("New set of goals: " + updatedGoals);
	return createResult(satisfiable, updatedGoals);
}

private Term inferGoal(Term goal, Term signature, Term knowledgeBase) {
	if (!(goal instanceof KeyValueTerm)) {
		return inferTuple(goal, signature, knowledgeBase);
	}

	Term inferredKey = inferTuple(
			goal.getKey(),
			signature.getKey(),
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

	return Term.keyVal(inferredKey, inferredValue);
}

private Term inferTuple(Term goal, Term signature, Term knowledgeBase) {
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

private Term createResult(boolean satisfiable, SetTerm goals) {
	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, goals));
	return Term.list(result);
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(name, message);
	}
}