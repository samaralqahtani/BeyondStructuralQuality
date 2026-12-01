private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	return solve(variables, 0, domains, constraints, constraintScopes, substitution);
}

private Substitution solve(
		List<Term> variables,
		int variableIndex,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution substitution) {

	if (variableIndex >= variables.size()) {
		log("solution=" + substitution);
		return substitution;
	}

	Term variable = variables.get(variableIndex);
	log("a=" + substitution);
	log("x=" + variable);
	increaseLogDepth();

	try {
		for (Term value : domains.get(variable)) {
			log("v=" + value);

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
					variables,
					variableIndex + 1,
					domains,
					constraints,
					constraintScopes,
					nextSubstitution);

			if (solution != null) {
				return solution;
			}
		}

		return null;
	} finally {
		decreaseLogDepth();
	}
}

private boolean satisfiesConstraints(
		Term variable,
		Substitution substitution,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes) {

	List<Function> variableConstraints =
			constraints.getOrDefault(variable, java.util.Collections.emptyList());
	List<Term> variableScopes =
			constraintScopes.getOrDefault(variable, java.util.Collections.emptyList());

	increaseLogDepth();

	try {
		for (int i = 0; i < variableConstraints.size(); i++) {
			Function constraint = variableConstraints.get(i);
			Term arguments = variableScopes.get(i).substitute(substitution);
			Term result = constraint.apply(arguments);

			log("Constraint: " + constraint);
			log("Result: " + result);

			if (!result.getBooleanValue()) {
				return false;
			}
		}

		return true;
	} finally {
		decreaseLogDepth();
	}
}

private void log(String message) {
	if (verbose >= 1) {
		Logger.msg(this.loggerName, message);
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