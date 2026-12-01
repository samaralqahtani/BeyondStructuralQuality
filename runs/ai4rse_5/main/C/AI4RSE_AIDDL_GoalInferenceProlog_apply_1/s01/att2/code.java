public Term apply(Term args) {
	SetTerm goals = args.get(PlanningTerm.Goal).asSet();
	SetTerm queries = args.get(Term.sym("query")).asSet();
	Term knowledgeBase = args.get(Term.sym("kb"));
	boolean satisfiable = true;

	queryLoop:
	for (Term query : queries) {
		if (verbose >= 1) {
			Logger.msg(name, "Query: " + query);
			Logger.incDepth();
		}

		Term goal = query.get(0);
		Term signature = query.get(1);
		boolean keyValueGoal = goal instanceof KeyValueTerm;

		TupleTerm goalTuple = keyValueGoal
				? goal.getKey().asTuple()
				: goal.asTuple();
		TupleTerm signatureTuple = keyValueGoal
				? signature.getKey().asTuple()
				: signature.asTuple();

		List<Term> inferredTuple = new ArrayList<>();
		Term inferredValue = null;
		boolean reachable = true;
		boolean valueUnreachable = false;
		int componentCount = goalTuple.size() + (keyValueGoal ? 1 : 0);

		for (int i = 0; i < componentCount; i++) {
			boolean valueComponent = i == goalTuple.size();
			Term goalComponent = valueComponent
					? goal.getValue()
					: goalTuple.get(i);
			Term signatureComponent = valueComponent
					? signature.getValue()
					: signatureTuple.get(i);
			Term inferredComponent = infer(
					goalComponent, signatureComponent, knowledgeBase);

			if (inferredComponent == null) {
				reachable = false;
				valueUnreachable = valueComponent;
				break;
			}

			if (valueComponent) {
				inferredValue = inferredComponent;
			} else {
				inferredTuple.add(inferredComponent);
			}
		}

		if (!reachable) {
			satisfiable = false;
			if (verbose >= 1) {
				Logger.msg(name, "Goal unreachable: " + goal);
				Logger.decDepth();
			}
			if (valueUnreachable) {
				break queryLoop;
			}
			if (verbose >= 1) {
				Logger.msg(name, "Usable goal: null");
			}
			continue;
		}

		Term result = keyValueGoal
				? Term.keyVal(Term.tuple(inferredTuple), inferredValue)
				: Term.tuple(inferredTuple);

		if (verbose >= 1) {
			Logger.decDepth();
			Logger.msg(name, "Usable goal: " + result);
		}

		goals = (SetTerm) goals.remove(goal).add(result);
	}

	if (verbose >= 1) {
		Logger.msg(name, "New set of goals: " + goals);
	}

	LockableList result = new LockableList();
	result.add(Term.keyVal(LogicTerm.SAT, Term.bool(satisfiable)));
	result.add(Term.keyVal(PlanningTerm.Goal, goals));
	return Term.list(result);
}