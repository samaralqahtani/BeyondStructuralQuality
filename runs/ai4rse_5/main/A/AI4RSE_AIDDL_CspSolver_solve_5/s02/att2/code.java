private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	return solve(
			variables,
			0,
			domains,
			constraints,
			constraintScopes,
			substitution);
}

private Substitution solve(
		List<Term> variables,
		int variableIndex,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	if (variableIndex == variables.size()) {
		trace(() -> Logger.msg(loggerName, "solution=" + substitution));
		return substitution;
	}

	Term variable = variables.get(variableIndex);
	trace(() -> {
		Logger.msg(loggerName, "a=" + substitution);
		Logger.msg(loggerName, "x=" + variable);
	});
	increaseTraceDepth();

	try {
		for (Term value : domains.get(variable)) {
			Substitution candidate = assign(substitution, variable, value);

			trace(() -> Logger.msg(loggerName, "v=" + value));

			if (!satisfiesConstraints(
					variable,
					candidate,
					constraints,
					constraintScopes)) {
				continue;
			}

			Substitution solution = solve(
					variables,
					variableIndex + 1,
					domains,
					constraints,
					constraintScopes,
					candidate);

			if (solution != null) {
				return solution;
			}
		}

		return null;
	} finally {
		decreaseTraceDepth();
	}
}

private Substitution assign(
		Substitution substitution,
		Term variable,
		Term value) {

	Substitution candidate = substitution.copy();
	candidate.add(variable, value);
	return candidate;
}

private boolean satisfiesConstraints(
		Term variable,
		Substitution substitution,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes) {

	List<Function> functions = constraints.getOrDefault(variable, EmptyList);
	List<Term> scopes = constraintScopes.getOrDefault(variable, EmptyTermList);

	increaseTraceDepth();
	try {
		for (int index = 0; index < functions.size(); index++) {
			if (!evaluateConstraint(
					functions.get(index),
					scopes.get(index),
					substitution)) {
				return false;
			}
		}
		return true;
	} finally {
		decreaseTraceDepth();
	}
}

private boolean evaluateConstraint(
		Function constraint,
		Term scope,
		Substitution substitution) {

	Term arguments = scope.substitute(substitution);
	Term result = constraint.apply(arguments);

	trace(() -> {
		Logger.msg(loggerName, "Constraint: " + constraint);
		Logger.msg(loggerName, "Result: " + result);
	});

	return result.getBooleanValue();
}

private void trace(Runnable action) {
	if (verbose >= 1) {
		action.run();
	}
}

private void increaseTraceDepth() {
	trace(Logger::incDepth);
}

private void decreaseTraceDepth() {
	trace(Logger::decDepth);
}