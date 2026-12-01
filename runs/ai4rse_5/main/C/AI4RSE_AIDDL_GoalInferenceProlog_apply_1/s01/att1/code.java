public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));

	boolean satisfiable = true;

	for (Term query : queries) {
		logQuery(query);

		InferenceResult inferenceResult;
		try {
			inferenceResult = inferGoal(query, knowledgeBase);
		} finally {
			endQueryLogging();
		}

		if (!inferenceResult.isSuccessful()) {
			satisfiable = false;
			if (inferenceResult.shouldAbort()) {
				break;
			}
		} else {
			Term originalGoal = query.get(0);
			Term inferredGoal = inferenceResult.getGoal();
			goals = (SetTerm) goals.remove(originalGoal).add(inferredGoal);
		}

		logUsableGoal(inferenceResult.getGoal());
	}

	logNewGoals(goals);
	return createResult(satisfiable, goals);
}

private InferenceResult inferGoal(Term query, Term knowledgeBase) {
	Term goal = query.get(0);
	Term signature = query.get(1);
	boolean keyValueGoal = goal instanceof KeyValueTerm;

	TupleTerm goalTuple = getTuple(goal, keyValueGoal);
	TupleTerm signatureTuple = getTuple(signature, keyValueGoal);
	List<Term> inferredTuple = inferTuple(goalTuple, signatureTuple, knowledgeBase);

	if (inferredTuple == null) {
		logUnreachableGoal(goal);
		return InferenceResult.failure(false);
	}

	if (!keyValueGoal) {
		return InferenceResult.success(Term.tuple(inferredTuple));
	}

	Term inferredValue = infer(goal.getValue(), signature.getValue(), knowledgeBase);
	if (inferredValue == null) {
		logUnreachableGoal(goal);
		return InferenceResult.failure(true);
	}

	return InferenceResult.success(
			Term.keyVal(Term.tuple(inferredTuple), inferredValue));
}

private TupleTerm getTuple(Term term, boolean keyValueTerm) {
	return keyValueTerm ? term.getKey().asTuple() : term.asTuple();
}

private List<Term> inferTuple(
		TupleTerm goal,
		TupleTerm signature,
		Term knowledgeBase) {
	List<Term> result = new ArrayList<>();

	for (int i = 0; i < goal.size(); i++) {
		Term inferredTerm = infer(goal.get(i), signature.get(i), knowledgeBase);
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

private void endQueryLogging() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private void logUnreachableGoal(Term goal) {
	if (verbose >= 1) {
		Logger.msg(name, "Goal unreachable: " + goal);
	}
}

private void logUsableGoal(Term goal) {
	if (verbose >= 1) {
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

private static final class InferenceResult {
	private final Term goal;
	private final boolean abort;

	private InferenceResult(Term goal, boolean abort) {
		this.goal = goal;
		this.abort = abort;
	}

	private static InferenceResult success(Term goal) {
		return new InferenceResult(goal, false);
	}

	private static InferenceResult failure(boolean abort) {
		return new InferenceResult(null, abort);
	}

	private Term getGoal() {
		return goal;
	}

	private boolean isSuccessful() {
		return goal != null;
	}

	private boolean shouldAbort() {
		return abort;
	}
}