public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

	boolean satisfiable = true;

	for (Term query : queries) {
		logQuery(query);

		Term goal = query.get(0);
		InferenceOutcome outcome;

		try {
			outcome = inferGoal(goal, query.get(1), ontology);
			if (!outcome.isSuccessful()) {
				logUnreachable(goal);
			}
		} finally {
			endQueryLogging();
		}

		if (!outcome.isSuccessful()) {
			satisfiable = false;

			if (outcome.shouldStop()) {
				break;
			}

			logUsableGoal(null);
			continue;
		}

		logUsableGoal(outcome.getResult());
		goals = (SetTerm) goals.remove(goal).add(outcome.getResult());
	}

	logNewGoals(goals);
	return createResult(satisfiable, goals);
}

private InferenceOutcome inferGoal(Term goal, Term signature, TupleTerm ontology) {
	boolean keyValuePair = goal instanceof KeyValueTerm;

	TupleTerm goalTuple = getTuple(goal, keyValuePair);
	TupleTerm signatureTuple = getTuple(signature, keyValuePair);
	List<Term> inferredTuple = inferTuple(goalTuple, signatureTuple, ontology);

	if (inferredTuple == null) {
		return InferenceOutcome.failure(false);
	}

	if (!keyValuePair) {
		return InferenceOutcome.success(Term.tuple(inferredTuple));
	}

	Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
	if (inferredValue == null) {
		return InferenceOutcome.failure(true);
	}

	return InferenceOutcome.success(
		Term.keyVal(Term.tuple(inferredTuple), inferredValue)
	);
}

private TupleTerm getTuple(Term term, boolean keyValuePair) {
	return keyValuePair ? term.getKey().asTuple() : term.asTuple();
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

private void endQueryLogging() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}

private void logUnreachable(Term goal) {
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

private static final class InferenceOutcome {
	private final Term result;
	private final boolean stop;

	private InferenceOutcome(Term result, boolean stop) {
		this.result = result;
		this.stop = stop;
	}

	private static InferenceOutcome success(Term result) {
		return new InferenceOutcome(result, false);
	}

	private static InferenceOutcome failure(boolean stop) {
		return new InferenceOutcome(null, stop);
	}

	private boolean isSuccessful() {
		return result != null;
	}

	private Term getResult() {
		return result;
	}

	private boolean shouldStop() {
		return stop;
	}
}