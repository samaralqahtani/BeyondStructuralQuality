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

	Term variable = variables.get(0);
	List<Term> remainingVariables = variables.subList(1, variables.size());

	log("a=" + assignment);
	log("x=" + variable);
	increaseLogDepth();

	try {
		for (Term value : domains.get(variable)) {
			log("v=" + value);

			Substitution nextAssignment = assignment.copy();
			nextAssignment.add(variable, value);

			if (!constraintsSatisfied(
					variable, nextAssignment, constraints, constraintScopes)) {
				continue;
			}

			Substitution solution = solve(
					remainingVariables,
					domains,
					constraints,
					constraintScopes,
					nextAssignment);

			if (solution != null) {
				return solution;
			}
		}
		return null;
	} finally {
		decreaseLogDepth();
	}
}

private boolean constraintsSatisfied(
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