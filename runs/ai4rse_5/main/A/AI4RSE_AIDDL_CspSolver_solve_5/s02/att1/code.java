private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	if (variables.isEmpty()) {
		logSolution(substitution);
		return substitution;
	}

	Term variable = variables.get(0);
	List<Term> remainingVariables = variables.subList(1, variables.size());

	logVariable(variable, substitution);
	increaseLogDepth();

	try {
		return findSolution(
				variable,
				remainingVariables,
				domains,
				constraints,
				constraintScopes,
				substitution);
	} finally {
		decreaseLogDepth();
	}
}

private Substitution findSolution(
		Term variable,
		List<Term> remainingVariables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	for (Term value : domains.get(variable)) {
		logValue(value);

		Substitution nextSubstitution = substitution.copy();
		nextSubstitution.add(variable, value);

		if (!satisfiesConstraints(
				variable,
				nextSubstitution,
				constraints,
				constraintScopes)) {
			continue;
		}

		Substitution solution = solve(
				remainingVariables,
				domains,
				constraints,
				constraintScopes,
				nextSubstitution);

		if (solution != null) {
			return solution;
		}
	}

	return null;
}

private boolean satisfiesConstraints(
		Term variable,
		Substitution substitution,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes) {

	List<Function> variableConstraints =
			constraints.getOrDefault(variable, EmptyList);
	List<Term> variableScopes =
			constraintScopes.getOrDefault(variable, EmptyTermList);

	increaseLogDepth();
	try {
		for (int i = 0; i < variableConstraints.size(); i++) {
			Function constraint = variableConstraints.get(i);
			Term arguments = variableScopes.get(i).substitute(substitution);
			Term result = constraint.apply(arguments);

			logConstraintResult(constraint, result);

			if (!result.getBooleanValue()) {
				return false;
			}
		}
		return true;
	} finally {
		decreaseLogDepth();
	}
}

private void logSolution(Substitution solution) {
	if (verbose >= 1) {
		Logger.msg(this.loggerName, "solution=" + solution);
	}
}

private void logVariable(Term variable, Substitution substitution) {
	if (verbose >= 1) {
		Logger.msg(this.loggerName, "a=" + substitution);
		Logger.msg(this.loggerName, "x=" + variable);
	}
}

private void logValue(Term value) {
	if (verbose >= 1) {
		Logger.msg(this.loggerName, "v=" + value);
	}
}

private void logConstraintResult(Function constraint, Term result) {
	if (verbose >= 1) {
		Logger.msg(this.loggerName, "Constraint: " + constraint);
		Logger.msg(this.loggerName, "Result: " + result);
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