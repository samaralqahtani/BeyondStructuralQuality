private void get() {
	logFine("Checking unification of " + logical_term + " with unifier " + un);
	current = null;

	if (have_been_cut || applyPendingCut()) {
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
		collectRuleResults();
		collectBeliefResults();
		collectRandomRuleResults();
		prepareRandomResults();
	}

	if (cit != null && cit.hasNext()) {
		current = cit.next();
	}
}

private void collectRuleResults() {
	while (ruleIt != null && ruleIt.hasNext()) {
		Unifier ruleUnifier = ruleIt.next();
		currents.add(ruleUnifier);
		logFine(logical_term + " matches the head of a rule.");
	}
}

private void collectBeliefResults() {
	if (il == null) {
		return;
	}

	while (il.hasNext()) {
		Unifier candidate = cloneBaseUnifier();
		Tuple<PredicateTerm, String> tuple = il.next();
		PredicateTerm predicate = tuple.getLeft();
		Unifiable term = logical_term.clone();

		logFine("Checking unification of " + logical_term + " and " + tuple);

		boolean contextMatched = unifiesWithContext(
				term, predicate, candidate, tuple.getRight());

		if (contextMatched) {
			current = candidate;
			currents.add(candidate);
			logFine("Checking unification of " + logical_term + " and " + tuple);
		}

		// Preserve the original eager unification attempt even after a
		// context-sensitive match.
		boolean normallyMatched = term.unifies(predicate, candidate);
		if (!contextMatched && normallyMatched) {
			currents.add(candidate);
			logFine("Unifier for " + logical_term + " and " + tuple
					+ " is " + candidate);
		}
	}
}

@SuppressWarnings("unchecked")
private boolean unifiesWithContext(
		Unifiable term,
		PredicateTerm predicate,
		Unifier candidate,
		String context) {

	return term instanceof EBCompare<?>
			&& ((EBCompare<PredicateTerm>) term)
					.unifieswith(predicate, candidate, context);
}

private void collectRandomRuleResults() {
	if (rl == null) {
		return;
	}

	while (rl.hasNext()) {
		Unifier candidate = cloneBaseUnifier();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable head = logical_term.clone();
		ruleC.standardise_apart(head, candidate, varnames);

		logFine("Looking for a rule match for " + ruleC + " and " + head);

		if (!ruleC.unifies(head, candidate)) {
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

		if (current != null && bodyContainsCut()) {
			have_been_cut = true;
			logRuleInstantiation();
		}
	}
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
	if (getNextRuleResult()) {
		return;
	}

	applyPendingCut();

	if (getNextBeliefResult()) {
		return;
	}

	getNextLinearRuleResult();
}

private boolean getNextRuleResult() {
	while (ruleIt != null && ruleIt.hasNext()) {
		if (applyPendingCut()) {
			break;
		}

		current = ruleIt.next();
		logFine(logical_term + " matches the head of a rule.");
		return true;
	}

	return false;
}

private boolean getNextBeliefResult() {
	if (il == null) {
		return false;
	}

	while (il.hasNext()) {
		Unifier candidate = cloneBaseUnifier();
		Tuple<PredicateTerm, String> tuple = il.next();
		PredicateTerm predicate = tuple.getLeft();
		Unifiable term = logical_term.clone();

		logFine("Checking unification of " + logical_term + " and " + tuple);

		if (unifiesWithContext(
				term, predicate, candidate, tuple.getRight())) {
			setCurrentBeliefResult(candidate, tuple);
			return true;
		}

		if (term.unifies(predicate, candidate)) {
			setCurrentBeliefResult(candidate, tuple);
			return true;
		}
	}

	return false;
}

private void setCurrentBeliefResult(
		Unifier candidate,
		Tuple<PredicateTerm, String> tuple) {

	current = candidate;
	logFine("Unifier for " + logical_term + " and " + tuple
			+ " is " + candidate);
}

private boolean getNextLinearRuleResult() {
	if (rl == null) {
		return false;
	}

	while (rl.hasNext() && !have_been_cut) {
		Unifier candidate = cloneBaseUnifier();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable head = logical_term.clone();
		Set<String> newVariableNames = varnames;
		newVariableNames.addAll(candidate.getVarNames());
		ruleC.standardise_apart(
				head, new Unifier(), newVariableNames);

		logFine("Looking for a rule match for " + ruleC + " and " + head);

		if (!ruleC.unifies(head, candidate)) {
			continue;
		}

		evaluateLinearRule(candidate);

		if (current != null) {
			logRuleInstantiation();
			return true;
		}
	}

	return false;
}

private void evaluateLinearRule(Unifier candidate) {
	if (ruleC.getBody() == null) {
		current = candidate;
		logFine("Unifier for " + logical_term + " and " + rule
				+ " is " + candidate);
		return;
	}

	ruleIt = ruleC.getBody().logicalConsequence(
			eb, rb, candidate, varnames, so);

	get();

	if (current != null && isCutBody(ruleC.getBody())) {
		have_been_cut = true;
	}
}

private boolean applyPendingCut() {
	if (!isCurrentRuleCut()) {
		return false;
	}

	have_been_cut = true;
	return true;
}

private boolean isCurrentRuleCut() {
	return ruleC != null && isCutBody(ruleC.getBody());
}

private boolean isCutBody(Object body) {
	return body instanceof LogExpr && !((LogExpr) body).uncut();
}

private boolean bodyContainsCut() {
	return ruleC != null
			&& ruleC.getBody() instanceof LogExpr
			&& ((LogExpr) ruleC.getBody()).contains_cut();
}

private Unifier cloneBaseUnifier() {
	return (Unifier) un.clone();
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