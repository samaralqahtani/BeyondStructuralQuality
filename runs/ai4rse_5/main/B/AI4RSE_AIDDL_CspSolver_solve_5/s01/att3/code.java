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
	increaseLogDepth();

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

	decreaseLogDepth();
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
		log("v=" + value);

		Substitution nextAssignment = assignment.copy();
		nextAssignment.add(variable, value);

		increaseLogDepth();
		boolean consistent = satisfiesConstraints(
			variable,
			nextAssignment,
			constraints,
			constraintScopes);
		decreaseLogDepth();

		if (consistent) {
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
	}

	return null;
}

private boolean satisfiesConstraints(
		Term variable,
		Substitution assignment,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes) {

	List<Function> variableConstraints =
		constraints.getOrDefault(variable, EmptyList);
	List<Term> scopes =
		constraintScopes.getOrDefault(variable, EmptyTermList);

	for (int i = 0; i < variableConstraints.size(); i++) {
		Function constraint = variableConstraints.get(i);
		Term arguments = scopes.get(i).substitute(assignment);
		Term result = constraint.apply(arguments);

		log("Constraint: " + constraint);
		log("Result: " + result);

		if (!result.getBooleanValue()) {
			return false;
		}
	}

	return true;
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