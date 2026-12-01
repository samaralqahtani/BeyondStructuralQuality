private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	return new ConstraintSearch(domains, constraints, constraintScopes)
			.findSolution(variables, substitution);
}

private final class ConstraintSearch {

	private final Map<Term, List<Term>> domains;
	private final Map<Term, List<Function>> constraints;
	private final Map<Term, List<Term>> constraintScopes;

	private ConstraintSearch(
			Map<Term, List<Term>> domains,
			Map<Term, List<Function>> constraints,
			Map<Term, List<Term>> constraintScopes) {

		this.domains = domains;
		this.constraints = constraints;
		this.constraintScopes = constraintScopes;
	}

	private Substitution findSolution(
			List<Term> variables,
			Substitution substitution) {

		return search(variables, 0, substitution);
	}

	private Substitution search(
			List<Term> variables,
			int index,
			Substitution substitution) {

		if (index == variables.size()) {
			log("solution=" + substitution);
			return substitution;
		}

		Term variable = variables.get(index);
		log("a=" + substitution);
		log("x=" + variable);
		pushLogDepth();

		try {
			return tryValues(variables, index, variable, substitution);
		} finally {
			popLogDepth();
		}
	}

	private Substitution tryValues(
			List<Term> variables,
			int index,
			Term variable,
			Substitution substitution) {

		for (Term value : domains.get(variable)) {
			Substitution solution = tryValue(
					variables, index, variable, value, substitution);

			if (solution != null) {
				return solution;
			}
		}

		return null;
	}

	private Substitution tryValue(
			List<Term> variables,
			int index,
			Term variable,
			Term value,
			Substitution substitution) {

		log("v=" + value);

		Substitution candidate = substitution.copy();
		candidate.add(variable, value);

		if (!constraintsSatisfied(variable, candidate)) {
			return null;
		}

		return search(variables, index + 1, candidate);
	}

	private boolean constraintsSatisfied(
			Term variable,
			Substitution substitution) {

		List<Function> functions = constraints.getOrDefault(
				variable, java.util.Collections.emptyList());
		List<Term> scopes = constraintScopes.getOrDefault(
				variable, java.util.Collections.emptyList());

		pushLogDepth();

		try {
			return evaluateConstraints(functions, scopes, substitution);
		} finally {
			popLogDepth();
		}
	}

	private boolean evaluateConstraints(
			List<Function> functions,
			List<Term> scopes,
			Substitution substitution) {

		for (int index = 0; index < functions.size(); index++) {
			if (!evaluate(functions.get(index), scopes.get(index), substitution)) {
				return false;
			}
		}

		return true;
	}

	private boolean evaluate(
			Function constraint,
			Term scope,
			Substitution substitution) {

		Term arguments = scope.substitute(substitution);
		Term result = constraint.apply(arguments);

		log("Constraint: " + constraint);
		log("Result: " + result);

		return result.getBooleanValue();
	}
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(loggerName, message);
	}
}

private void pushLogDepth() {
	if (verbose >= 1) {
		Logger.incDepth();
	}
}

private void popLogDepth() {
	if (verbose >= 1) {
		Logger.decDepth();
	}
}