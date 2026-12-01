private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	return solve(
			variables,
			0,
			domains,
			constraints,
			constraintScopes,
			assignment);
}

private Substitution solve(
		List<Term> variables,
		int variableIndex,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	if (variableIndex == variables.size()) {
		trace(0, "solution=" + assignment);
		return assignment;
	}

	Term variable = variables.get(variableIndex);
	trace(1, "a=" + assignment, "x=" + variable);

	try {
		for (Term value : domains.get(variable)) {
			Substitution nextAssignment = assignment.copy();
			nextAssignment.add(variable, value);

			if (satisfiesConstraints(
					variable,
					value,
					nextAssignment,
					constraints,
					constraintScopes)) {

				Substitution solution = solve(
					variables,
					variableIndex + 1,
					domains,
					constraints,
					constraintScopes,
					nextAssignment);

				if (solution != null) {
					return solution;
				}
			}
		}
		return null;
	} finally {
		trace(-1);
	}
}

private boolean satisfiesConstraints(
		Term variable,
		Term value,
		Substitution assignment,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes) {

	List<Function> variableConstraints =
		constraints.getOrDefault(variable, EmptyList);
	List<Term> scopes =
		constraintScopes.getOrDefault(variable, EmptyTermList);

	trace(1, "v=" + value);

	try {
		for (int i = 0; i < variableConstraints.size(); i++) {
			Function constraint = variableConstraints.get(i);
			Term arguments = scopes.get(i).substitute(assignment);
			Term result = constraint.apply(arguments);

			trace(
				0,
				"Constraint: " + constraint,
				"Result: " + result);

			if (!result.getBooleanValue()) {
				return false;
			}
		}
		return true;
	} finally {
		trace(-1);
	}
}

private void trace(int depthChange, String... messages) {
	if (verbose < 1) {
		return;
	}

	for (String message : messages) {
		Logger.msg(loggerName, message);
	}

	if (depthChange > 0) {
		Logger.incDepth();
	} else if (depthChange < 0) {
		Logger.decDepth();
	}
}