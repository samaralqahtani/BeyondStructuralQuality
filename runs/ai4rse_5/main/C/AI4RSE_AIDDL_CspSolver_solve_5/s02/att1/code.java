private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	if (variables.isEmpty()) {
		logSolution(assignment);
		return assignment;
	}

	Term variable = variables.remove(0);
	logVariable(variable, assignment);

	try {
		for (Term value : domains.get(variable)) {
			Substitution solution = tryValue(
					variable,
					value,
					variables,
					domains,
					constraints,
					constraintScopes,
					assignment);

			if (solution != null) {
				return solution;
			}
		}

		variables.add(variable);
		return null;
	} finally {
		decreaseLogDepth();
	}
}

private Substitution tryValue(
		Term variable,
		Term value,
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	logValue(value);

	Substitution nextAssignment = assignment.copy();
	nextAssignment.add(variable, value);

	if (!areConstraintsSatisfied(
			variable, nextAssignment, constraints, constraintScopes)) {
		return null;
	}

	return solve(
			variables,
			domains,
			constraints,
			constraintScopes,
			nextAssignment);
}

private boolean areConstraintsSatisfied(
		Term variable,
		Substitution assignment,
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
			Term arguments = variableScopes.get(i).substitute(assignment);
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
		Logger.msg(loggerName, "solution=" + solution);
	}
}

private void logVariable(Term variable, Substitution assignment) {
	if (verbose >= 1) {
		Logger.msg(loggerName, "a=" + assignment);
		Logger.msg(loggerName, "x=" + variable);
		Logger.incDepth();
	}
}

private void logValue(Term value) {
	if (verbose >= 1) {
		Logger.msg(loggerName, "v=" + value);
	}
}

private void logConstraintResult(Function constraint, Term result) {
	if (verbose >= 1) {
		Logger.msg(loggerName, "Constraint: " + constraint);
		Logger.msg(loggerName, "Result: " + result);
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