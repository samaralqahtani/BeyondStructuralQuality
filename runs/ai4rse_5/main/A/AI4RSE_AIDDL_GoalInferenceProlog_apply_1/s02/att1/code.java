public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	boolean satisfiable = true;

	for (Term query : queries) {
		boolean loggingEnabled = verbose >= 1;
		if (loggingEnabled) {
			Logger.msg(name, "Query: " + query);
			Logger.incDepth();
		}

		Term goal = query.get(0);
		Term result;

		try {
			result = inferGoal(goal, query.get(1), knowledgeBase);
			if (result == null) {
				satisfiable = false;
				if (loggingEnabled) {
					Logger.msg(name, "Goal unreachable: " + goal);
				}
			}
		} finally {
			if (loggingEnabled) {
				Logger.decDepth();
			}
		}

		if (loggingEnabled) {
			Logger.msg(name, "Usable goal: " + result);
		}

		if (result != null) {
			goals = (SetTerm) goals.remove(goal).add(result);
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
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = keyValueGoal ? goal.getKey().asTuple() : goal.asTuple();
	TupleTerm signatureTuple = keyValueGoal
			? signature.getKey().asTuple()
			: signature.asTuple();

	List<Term> inferredTuple = inferTuple(goalTuple, signatureTuple, knowledgeBase);
	if (inferredTuple == null) {
		return null;
	}

	if (!keyValueGoal) {
		return Term.tuple(inferredTuple);
	}

	Term inferredValue = infer(
			goal.getValue(),
			signature.getValue(),
			knowledgeBase);

	return inferredValue == null
			? null
			: Term.keyVal(Term.tuple(inferredTuple), inferredValue);
}

private List<Term> inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		Term knowledgeBase) {

	List<Term> result = new ArrayList<>(goal.size());

	for (int i = 0; i < goal.size(); i++) {
		Term inferred = infer(goal.get(i), signature.get(i), knowledgeBase);
		if (inferred == null) {
			return null;
		}
		result.add(inferred);
	}

	return result;
}