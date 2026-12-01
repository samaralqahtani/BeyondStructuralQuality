private void get() {
	logFine("Checking unification of " + logical_term + " with unifier " + un);
	current = null;

	if (have_been_cut || markCutIfRequired()) {
		return;
	}

	if (logical_term instanceof GBelief && ((GBelief) logical_term).isTrue()) {
		current = new Unifier();
		return;
	}

	if (so == AILAgent.SelectionOrder.RANDOM) {
		getRandom();
	} else {
		getLinear();
	}
}

private void getRandom() {
	if (random_depth > 0) {
		collectRuleIteratorResults();
		collectEvaluationBaseResults();
		collectRandomRuleResults();
		prepareRandomIterator();
	}

	if (cit != null && cit.hasNext()) {
		current = cit.next();
	}
}

private void collectRuleIteratorResults() {
	while (ruleIt != null && ruleIt.hasNext()) {
		Unifier ruleUnifier = ruleIt.next();
		currents.add(ruleUnifier);
		logFine(logical_term + " matches the head of a rule.");
	}
}

private void collectEvaluationBaseResults() {
	if (il == null) {
		return;
	}

	while (il.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		Tuple<PredicateTerm, String> tuple = il.next();
		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm term = tuple.getLeft();
		Unifiable clonedTerm = logical_term.clone();
		boolean alreadyAdded = false;

		if (clonedTerm instanceof EBCompare<?>) {
			alreadyAdded = unifyEvaluationBaseComparison(
					clonedTerm, term, candidate, tuple.getRight());
		}

		if (!alreadyAdded && clonedTerm.unifies(term, candidate)) {
			currents.add(candidate);
			logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
		}
	}
}

@SuppressWarnings("unchecked")
private boolean unifyEvaluationBaseComparison(
		Unifiable clonedTerm,
		PredicateTerm term,
		Unifier candidate,
		String sourceName) {
	EBCompare<PredicateTerm> comparison = (EBCompare<PredicateTerm>) clonedTerm;
	if (!comparison.unifieswith(term, candidate, sourceName)) {
		return false;
	}

	current = candidate;
	currents.add(candidate);
	logFine("Checking unification of " + logical_term + " and "
			+ new Tuple<PredicateTerm, String>(term, sourceName));
	return true;
}

private void collectRandomRuleResults() {
	if (rl == null) {
		return;
	}

	while (rl.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable clonedTerm = logical_term.clone();
		ruleC.standardise_apart(clonedTerm, candidate, varnames);
		logFine("Looking for a rule match for " + ruleC + " and " + clonedTerm);

		if (!ruleC.unifies(clonedTerm, candidate)) {
			continue;
		}

		if (ruleC.getBody() == null) {
			current = candidate;
			logFine("Unifier for " + logical_term + " and " + rule + " is " + candidate);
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

		if (current != null
				&& ruleC.getBody() instanceof LogExpr
				&& ((LogExpr) ruleC.getBody()).contains_cut()) {
			have_been_cut = true;
			logRuleInstantiation();
		}
	}
}

private void prepareRandomIterator() {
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
	if (getNextRuleIteratorResult()) {
		return;
	}

	markCutIfRequired();

	if (getNextEvaluationBaseResult()) {
		return;
	}

	getNextLinearRuleResult();
}

private boolean getNextRuleIteratorResult() {
	while (ruleIt != null && ruleIt.hasNext()) {
		if (markCutIfRequired()) {
			break;
		}

		current = ruleIt.next();
		logFine(logical_term + " matches the head of a rule.");
		return true;
	}

	return false;
}

private boolean getNextEvaluationBaseResult() {
	if (il == null) {
		return false;
	}

	while (il.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		Tuple<PredicateTerm, String> tuple = il.next();
		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm term = tuple.getLeft();
		Unifiable clonedTerm = logical_term.clone();

		if (unifiesEvaluationBaseTerm(clonedTerm, term, candidate, tuple.getRight())) {
			current = candidate;
			logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
			return true;
		}
	}

	return false;
}

@SuppressWarnings("unchecked")
private boolean unifiesEvaluationBaseTerm(
		Unifiable clonedTerm,
		PredicateTerm term,
		Unifier candidate,
		String sourceName) {
	if (clonedTerm instanceof EBCompare<?>
			&& ((EBCompare<PredicateTerm>) clonedTerm)
					.unifieswith(term, candidate, sourceName)) {
		return true;
	}

	return clonedTerm.unifies(term, candidate);
}

private void getNextLinearRuleResult() {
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
		ruleC.standardise_apart(clonedTerm, new Unifier(), newVariableNames);

		logFine("Looking for a rule match for " + ruleC + " and " + clonedTerm);

		if (!ruleC.unifies(clonedTerm, candidate)) {
			continue;
		}

		evaluateLinearRule(candidate);
		if (current != null) {
			logRuleInstantiation();
			return;
		}
	}
}

private void evaluateLinearRule(Unifier candidate) {
	if (ruleC.getBody() == null) {
		current = candidate;
		logFine("Unifier for " + logical_term + " and " + rule + " is " + candidate);
		return;
	}

	ruleIt = ruleC.getBody().logicalConsequence(
			eb,
			rb,
			candidate,
			varnames,
			so);

	get();

	if (current != null && isCurrentRuleCut()) {
		have_been_cut = true;
	}
}

private boolean markCutIfRequired() {
	if (!isCurrentRuleCut()) {
		return false;
	}

	have_been_cut = true;
	return true;
}

private boolean isCurrentRuleCut() {
	return ruleC != null
			&& ruleC.getBody() instanceof LogExpr
			&& !((LogExpr) ruleC.getBody()).uncut();
}

private void logRuleInstantiation() {
	if (AJPFLogger.ltFine(logname)) {
		AJPFLogger.fine(logname, "Rule instantiated with " + current);
	}
}

private void logFine(String message) {
	String loggerName = "ail.syntax.EvaluationAndRuleBaseIterator";
	if (AJPFLogger.ltFine(loggerName)) {
		AJPFLogger.fine(loggerName, message);
	}
}