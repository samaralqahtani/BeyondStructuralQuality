private static final String LOGGER_NAME =
		"ail.syntax.EvaluationAndRuleBaseIterator";

private void get() {
	logFine("Checking unification of " + logical_term + " with unifier " + un);
	current = null;

	if (have_been_cut || currentRuleHasActiveCut()) {
		have_been_cut = true;
		return;
	}

	if (isTrueBelief()) {
		current = new Unifier();
		return;
	}

	if (so == AILAgent.SelectionOrder.RANDOM) {
		getRandom();
	} else {
		getLinear();
	}
}

private boolean isTrueBelief() {
	return logical_term instanceof GBelief
			&& ((GBelief) logical_term).isTrue();
}

private boolean currentRuleHasActiveCut() {
	return ruleC != null
			&& ruleC.getBody() instanceof LogExpr
			&& !((LogExpr) ruleC.getBody()).uncut();
}

private void getRandom() {
	if (random_depth > 0) {
		collectRuleBodyResults();
		collectBeliefMatches();
		collectRandomRuleMatches();
		prepareRandomResults();
	}

	if (cit != null && cit.hasNext()) {
		current = cit.next();
	}
}

private void collectRuleBodyResults() {
	while (ruleIt != null && ruleIt.hasNext()) {
		currents.add(ruleIt.next());
		logFine(logical_term + " matches the head of a rule.");
	}
}

private void collectBeliefMatches() {
	if (il == null) {
		return;
	}

	while (il.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		Tuple<PredicateTerm, String> tuple = il.next();

		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm predicate = tuple.getLeft();
		Unifiable clonedTerm = logical_term.clone();

		if (unifiesWithSource(clonedTerm, predicate, candidate, tuple.getRight())
				|| clonedTerm.unifies(predicate, candidate)) {
			currents.add(candidate);
			logFine("Unifier for " + logical_term + " and " + tuple
					+ " is " + candidate);
		}
	}
}

@SuppressWarnings("unchecked")
private boolean unifiesWithSource(
		Unifiable term,
		PredicateTerm predicate,
		Unifier candidate,
		String source) {
	return term instanceof EBCompare<?>
			&& ((EBCompare<PredicateTerm>) term)
					.unifieswith(predicate, candidate, source);
}

private void collectRandomRuleMatches() {
	if (rl == null) {
		return;
	}

	while (rl.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable clonedTerm = logical_term.clone();
		ruleC.standardise_apart(clonedTerm, candidate, varnames);

		logFine("Looking for a rule match for " + ruleC
				+ " and " + clonedTerm);

		if (!ruleC.unifies(clonedTerm, candidate)) {
			continue;
		}

		if (ruleC.getBody() == null) {
			current = candidate;
			logFine("Unifier for " + logical_term + " and " + rule
					+ " is " + candidate);
			continue;
		}

		ruleIt = ruleC.getBody().logicalConsequence(
				eb,
				rb,
				candidate,
				varnames,
				AILAgent.SelectionOrder.LINEAR);

		random_depth++;
		get();
		random_depth--;

		if (current != null && currentRuleBodyContainsCut()) {
			have_been_cut = true;
			logInstantiation();
		}
	}
}

private boolean currentRuleBodyContainsCut() {
	return ruleC != null
			&& ruleC.getBody() instanceof LogExpr
			&& ((LogExpr) ruleC.getBody()).contains_cut();
}

private void prepareRandomResults() {
	if (random_depth != 1) {
		return;
	}

	if (currents.size() > 1) {
		AJPFCollections.shuffle(currents);
	}

	cit = currents.iterator();
	random_depth = 0;
}

private void getLinear() {
	if (takeNextRuleBodyResult()) {
		return;
	}

	if (currentRuleHasActiveCut()) {
		have_been_cut = true;
	}

	if (takeNextBeliefMatch()) {
		return;
	}

	takeNextLinearRuleMatch();
}

private boolean takeNextRuleBodyResult() {
	while (ruleIt != null && ruleIt.hasNext()) {
		if (currentRuleHasActiveCut()) {
			have_been_cut = true;
			return false;
		}

		current = ruleIt.next();
		logFine(logical_term + " matches the head of a rule.");
		return true;
	}

	return false;
}

private boolean takeNextBeliefMatch() {
	if (il == null) {
		return false;
	}

	while (il.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		Tuple<PredicateTerm, String> tuple = il.next();

		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm predicate = tuple.getLeft();
		Unifiable clonedTerm = logical_term.clone();

		if (unifiesWithSource(
				clonedTerm,
				predicate,
				candidate,
				tuple.getRight())
				|| clonedTerm.unifies(predicate, candidate)) {
			current = candidate;
			logFine("Unifier for " + logical_term + " and " + tuple
					+ " is " + candidate);
			return true;
		}
	}

	return false;
}

private void takeNextLinearRuleMatch() {
	if (rl == null) {
		return;
	}

	while (rl.hasNext() && !have_been_cut) {
		Unifier candidate = (Unifier) un.clone();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable clonedTerm = logical_term.clone();
		Set<String> newVariableNames = varnames;
		newVariableNames.addAll(candidate.getVarNames());

		ruleC.standardise_apart(
				clonedTerm,
				new Unifier(),
				newVariableNames);

		logFine("Looking for a rule match for " + ruleC
				+ " and " + clonedTerm);

		if (!ruleC.unifies(clonedTerm, candidate)) {
			continue;
		}

		evaluateLinearRule(candidate);

		if (current != null) {
			logInstantiation();
			return;
		}
	}
}

private void evaluateLinearRule(Unifier candidate) {
	if (ruleC.getBody() == null) {
		current = candidate;
		logFine("Unifier for " + logical_term + " and " + rule
				+ " is " + candidate);
		return;
	}

	ruleIt = ruleC.getBody().logicalConsequence(
			eb,
			rb,
			candidate,
			varnames,
			so);

	get();

	if (current != null && currentRuleHasActiveCut()) {
		have_been_cut = true;
	}
}

private void logInstantiation() {
	if (AJPFLogger.ltFine(logname)) {
		AJPFLogger.fine(logname, "Rule instantiated with " + current);
	}
}

private void logFine(String message) {
	if (AJPFLogger.ltFine(LOGGER_NAME)) {
		AJPFLogger.fine(LOGGER_NAME, message);
	}
}