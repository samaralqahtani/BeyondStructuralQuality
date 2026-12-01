private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	return search(
			variables,
			0,
			domains,
			constraints,
			constraintScopes,
			assignment);
}

private Substitution search(
		List<Term> variables,
		int variableIndex,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	if (variableIndex == variables.size()) {
		log("solution=" + assignment);
		return assignment;
	}

	Term variable = variables.get(variableIndex);
	log("a=" + assignment);
	log("x=" + variable);
	increaseLogDepth();

	try {
		for (Term value : domains.get(variable)) {
			Substitution solution = tryValue(
					variables,
					variableIndex,
					variable,
					value,
					domains,
					constraints,
					constraintScopes,
					assignment);

			if (solution != null) {
				return solution;
			}
		}
		return null;
	} finally {
		decreaseLogDepth();
	}
}

private Substitution tryValue(
		List<Term> variables,
		int variableIndex,
		Term variable,
		Term value,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	log("v=" + value);

	Substitution nextAssignment = assignment.copy();
	nextAssignment.add(variable, value);

	increaseLogDepth();
	try {
		if (!constraintsSatisfied(
				variable,
				nextAssignment,
				constraints,
				constraintScopes)) {
			return null;
		}
	} finally {
		decreaseLogDepth();
	}

	return search(
			variables,
			variableIndex + 1,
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

	List<Function> functions = constraints.getOrDefault(variable, EmptyList);
	List<Term> scopes = constraintScopes.getOrDefault(variable, EmptyTermList);

	for (int index = 0; index < functions.size(); index++) {
		if (!constraintSatisfied(
				functions.get(index),
				scopes.get(index),
				assignment)) {
			return false;
		}
	}
	return true;
}

private boolean constraintSatisfied(
		Function constraint,
		Term scope,
		Substitution assignment) {

	Term arguments = scope.substitute(assignment);
	Term result = constraint.apply(arguments);

	log("Constraint: " + constraint);
	log("Result: " + result);

	return result.getBooleanValue();
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(loggerName, message);
	}
}

private void increaseLogDepth() {
	if (verbose >= 1) {
		Logger.incDepth();
	}
}

private void decreaseLogDepth() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}