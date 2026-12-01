private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	if (variables.isEmpty()) {
		log("solution=" + assignment);
		return assignment;
	}

	Term variable = variables.remove(0);
	log("a=" + assignment);
	log("x=" + variable);
	changeLogDepth(1);

	Substitution solution = findSolution(
			variable,
			variables,
			domains,
			constraints,
			constraintScopes,
			assignment);

	if (solution == null) {
		variables.add(variable);
	}

	changeLogDepth(-1);
	return solution;
}

private Substitution findSolution(
		Term variable,
		List<Term> remainingVariables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	for (Term value : domains.get(variable)) {
		Substitution solution = tryAssignment(
				variable,
				value,
				remainingVariables,
				domains,
				constraints,
				constraintScopes,
				assignment);

		if (solution != null) {
			return solution;
		}
	}
	return null;
}

private Substitution tryAssignment(
		Term variable,
		Term value,
		List<Term> remainingVariables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	log("v=" + value);

	Substitution nextAssignment = assignment.copy();
	nextAssignment.add(variable, value);

	if (!constraintsSatisfied(
			variable, nextAssignment, constraints, constraintScopes)) {
		return null;
	}

	return solve(
			remainingVariables,
			domains,
			constraints,
			constraintScopes,
			nextAssignment);
}

private boolean constraintsSatisfied(
		Term variable,
		Substitution assignment,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes) {

	List<Function> applicableConstraints =
			constraints.getOrDefault(variable, EmptyList);
	List<Term> applicableScopes =
			constraintScopes.getOrDefault(variable, EmptyTermList);

	changeLogDepth(1);
	try {
		for (int i = 0; i < applicableConstraints.size(); i++) {
			Function constraint = applicableConstraints.get(i);
			Term arguments = applicableScopes.get(i).substitute(assignment);
			Term result = constraint.apply(arguments);

			log("Constraint: " + constraint);
			log("Result: " + result);

			if (!result.getBooleanValue()) {
				return false;
			}
		}
		return true;
	} finally {
		changeLogDepth(-1);
	}
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(loggerName, message);
	}
}

private void changeLogDepth(int change) {
	if (verbose >= 1) {
		if (change > 0) {
			Logger.incDepth();
		} else {
			Logger.decDepth();
		}
	}
}