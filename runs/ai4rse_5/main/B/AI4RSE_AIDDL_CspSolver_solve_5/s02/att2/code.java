private Substitution solve(
		List<Term> variables,
		Map<Term, List<Term>> domains,
		Map<Term, List<Function>> constraints,
		Map<Term, List<Term>> constraintScopes,
		Substitution assignment) {

	return new CspSearch(
			variables,
			domains,
			constraints,
			constraintScopes).search(0, assignment);
}

private final class CspSearch {
	private final List<Term> variables;
	private final Map<Term, List<Term>> domains;
	private final Map<Term, List<Function>> constraints;
	private final Map<Term, List<Term>> constraintScopes;

	private CspSearch(
			List<Term> variables,
			Map<Term, List<Term>> domains,
			Map<Term, List<Function>> constraints,
			Map<Term, List<Term>> constraintScopes) {

		this.variables = variables;
		this.domains = domains;
		this.constraints = constraints;
		this.constraintScopes = constraintScopes;
	}

	private Substitution search(int variableIndex, Substitution assignment) {
		if (variableIndex == variables.size()) {
			log("solution=", assignment);
			return assignment;
		}

		Term variable = variables.get(variableIndex);
		log("a=", assignment);
		log("x=", variable);

		increaseLogDepth();
		try {
			return findSolution(variableIndex, variable, assignment);
		} finally {
			decreaseLogDepth();
		}
	}

	private Substitution findSolution(
			int variableIndex,
			Term variable,
			Substitution assignment) {

		for (Term value : domains.get(variable)) {
			Substitution solution =
					tryValue(variableIndex, variable, value, assignment);
			if (solution != null) {
				return solution;
			}
		}
		return null;
	}

	private Substitution tryValue(
			int variableIndex,
			Term variable,
			Term value,
			Substitution assignment) {

		log("v=", value);

		Substitution nextAssignment = assignment.copy();
		nextAssignment.add(variable, value);

		if (!satisfiesConstraints(variable, nextAssignment)) {
			return null;
		}
		return search(variableIndex + 1, nextAssignment);
	}

	private boolean satisfiesConstraints(
			Term variable,
			Substitution assignment) {

		List<Function> variableConstraints =
				constraints.getOrDefault(variable, EmptyList);
		List<Term> variableScopes =
				constraintScopes.getOrDefault(variable, EmptyTermList);

		increaseLogDepth();
		try {
			for (int i = 0; i < variableConstraints.size(); i++) {
				if (!isSatisfied(
						variableConstraints.get(i),
						variableScopes.get(i),
						assignment)) {
					return false;
				}
			}
			return true;
		} finally {
			decreaseLogDepth();
		}
	}

	private boolean isSatisfied(
			Function constraint,
			Term scope,
			Substitution assignment) {

		Term arguments = scope.substitute(assignment);
		Term result = constraint.apply(arguments);

		log("Constraint: ", constraint);
		log("Result: ", result);

		return result.getBooleanValue();
	}
}

private void log(final String prefix, final Object value) {
	whenVerbose(new Runnable() {
		@Override
		public void run() {
			Logger.msg(loggerName, prefix + value);
		}
	});
}

private void increaseLogDepth() {
	whenVerbose(new Runnable() {
		@Override
		public void run() {
			Logger.incDepth();
		}
	});
}

private void decreaseLogDepth() {
	whenVerbose(new Runnable() {
		@Override
		public void run() {
			Logger.decDepth();
		}
	});
}

private void whenVerbose(Runnable action) {
	if (verbose >= 1) {
		action.run();
	}
}