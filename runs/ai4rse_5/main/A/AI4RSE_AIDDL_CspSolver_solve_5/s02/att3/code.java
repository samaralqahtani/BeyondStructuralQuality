private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	return new SearchProblem(variables, domains, constraints, constraintScopes)
			.findSolution(0, substitution);
}

private final class SearchProblem {

	private final List<Term> variables;
	private final Map<Term, List<Term>> domains;
	private final Map<Term, List<Function>> constraints;
	private final Map<Term, List<Term>> constraintScopes;

	private SearchProblem(
			List<Term> variables,
			Map<Term, List<Term>> domains,
			Map<Term, List<Function>> constraints,
			Map<Term, List<Term>> constraintScopes) {

		this.variables = variables;
		this.domains = domains;
		this.constraints = constraints;
		this.constraintScopes = constraintScopes;
	}

	private Substitution findSolution(int variableIndex, Substitution substitution) {
		if (variableIndex >= variables.size()) {
			logSolution(substitution);
			return substitution;
		}

		Term variable = variables.get(variableIndex);
		logSearchStep(substitution, variable);
		increaseLogDepth();

		try {
			return findSolutionForDomain(variableIndex, variable, substitution);
		} finally {
			decreaseLogDepth();
		}
	}

	private Substitution findSolutionForDomain(
			int variableIndex,
			Term variable,
			Substitution substitution) {

		for (Term value : domains.get(variable)) {
			Substitution candidate = createCandidate(substitution, variable, value);

			logValue(value);
			if (satisfiesConstraints(variable, candidate)) {
				Substitution solution = findSolution(variableIndex + 1, candidate);
				if (solution != null) {
					return solution;
				}
			}
		}

		return null;
	}

	private Substitution createCandidate(
			Substitution substitution,
			Term variable,
			Term value) {

		Substitution candidate = substitution.copy();
		candidate.add(variable, value);
		return candidate;
	}

	private boolean satisfiesConstraints(
			Term variable,
			Substitution substitution) {

		List<Function> variableConstraints =
				constraints.getOrDefault(variable, EmptyList);
		List<Term> scopes =
				constraintScopes.getOrDefault(variable, EmptyTermList);

		increaseLogDepth();
		try {
			return allConstraintsSatisfied(
					variableConstraints,
					scopes,
					substitution);
		} finally {
			decreaseLogDepth();
		}
	}

	private boolean allConstraintsSatisfied(
			List<Function> variableConstraints,
			List<Term> scopes,
			Substitution substitution) {

		for (int index = 0; index < variableConstraints.size(); index++) {
			if (!isSatisfied(
					variableConstraints.get(index),
					scopes.get(index),
					substitution)) {
				return false;
			}
		}
		return true;
	}

	private boolean isSatisfied(
			Function constraint,
			Term scope,
			Substitution substitution) {

		Term arguments = scope.substitute(substitution);
		Term result = constraint.apply(arguments);

		logConstraint(constraint, result);
		return result.getBooleanValue();
	}
}

private void logSolution(Substitution substitution) {
	trace(() -> Logger.msg(loggerName, "solution=" + substitution));
}

private void logSearchStep(Substitution substitution, Term variable) {
	trace(() -> {
		Logger.msg(loggerName, "a=" + substitution);
		Logger.msg(loggerName, "x=" + variable);
	});
}

private void logValue(Term value) {
	trace(() -> Logger.msg(loggerName, "v=" + value));
}

private void logConstraint(Function constraint, Term result) {
	trace(() -> {
		Logger.msg(loggerName, "Constraint: " + constraint);
		Logger.msg(loggerName, "Result: " + result);
	});
}

private void increaseLogDepth() {
	trace(Logger::incDepth);
}

private void decreaseLogDepth() {
	trace(Logger::decDepth);
}

private void trace(Runnable action) {
	if (verbose >= 1) {
		action.run();
	}
}