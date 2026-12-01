public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	TupleTerm ontology = args.get(Term.sym("ontology")).asTuple();

	SetTerm newGoals = goals;
	boolean satisfiable = true;

	for (Term query : queries) {
		Term goal = query.get(0);
		Term signature = query.get(1);
		Term inferredGoal = inferGoalWithLogging(goal, signature, ontology);

		if (inferredGoal == null) {
			satisfiable = false;
		} else {
			newGoals = (SetTerm) newGoals.remove(goal).add(inferredGoal);
		}
	}

	if (verbose >= 1) {
		Logger.msg(name, "New set of goals: " + newGoals);
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, newGoals));
	return Term.list(result);
}

private Term inferGoalWithLogging(Term goal, Term signature, TupleTerm ontology) {
	if (verbose >= 1) {
		Logger.msg(name, "Query: " + Term.tuple(goal, signature));
		Logger.incDepth();
	}

	Term result;
	try {
		result = inferGoal(goal, signature, ontology);
		if (result == null && verbose >= 1) {
			Logger.msg(name, "Goal unreachable: " + goal);
		}
	} finally {
		if (verbose >= 1) {
			Logger.decDepth();
		}
	}

	if (verbose >= 1) {
		Logger.msg(name, "Usable goal: " + result);
	}
	return result;
}

private Term inferGoal(Term goal, Term signature, TupleTerm ontology) {
	boolean keyValueGoal = goal instanceof KeyValueTerm;
	TupleTerm goalTuple = keyValueGoal
			? goal.getKey().asTuple()
			: goal.asTuple();
	TupleTerm signatureTuple = keyValueGoal
			? signature.getKey().asTuple()
			: signature.asTuple();

	Term inferredTuple = inferTuple(goalTuple, signatureTuple, ontology);
	if (inferredTuple == null || !keyValueGoal) {
		return inferredTuple;
	}

	Term inferredValue = infer(goal.getValue(), signature.getValue(), ontology);
	return inferredValue == null
			? null
			: Term.keyVal(inferredTuple, inferredValue);
}

private Term inferTuple(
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

	return Term.tuple(inferredTerms);
}