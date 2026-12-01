private void get() {
	logFine("Checking unification of " + logical_term + " with unifier " + un);
	current = null;

	if (have_been_cut || applyPendingCut()) {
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

private void getRandom() {
	if (random_depth > 0) {
		collectRandomRuleResults();
		collectRandomEvaluationResults();
		collectRandomRuleMatches();
		prepareRandomIterator();
	}

	if (cit != null && cit.hasNext()) {
		current = cit.next();
	}
}

private void collectRandomRuleResults() {
	while (ruleIt != null && ruleIt.hasNext()) {
		currents.add(ruleIt.next());
		logFine(logical_term + " matches the head of a rule.");
	}
}

private void collectRandomEvaluationResults() {
	if (il == null) {
		return;
	}

	while (il.hasNext()) {
		Unifier candidate = cloneBaseUnifier();
		Tuple<PredicateTerm, String> tuple = il.next();
		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm predicate = tuple.getLeft();
		Unifiable term = logical_term.clone();

		if (matchesEvaluationBase(term, predicate, candidate, tuple.getRight())) {
			currents.add(candidate);
			logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
		}
	}
}

private boolean matchesEvaluationBase(
		Unifiable term,
		PredicateTerm predicate,
		Unifier candidate,
		String source) {
	if (term instanceof EBCompare<?>) {
		@SuppressWarnings("unchecked")
		EBCompare<PredicateTerm> comparison = (EBCompare<PredicateTerm>) term;
		if (comparison.unifieswith(predicate, candidate, source)) {
			current = candidate;
			return true;
		}
	}

	return term.unifies(predicate, candidate);
}

private void collectRandomRuleMatches() {
	if (rl == null) {
		return;
	}

	while (rl.hasNext()) {
		Unifier candidate = cloneBaseUnifier();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable term = logical_term.clone();
		ruleC.standardise_apart(term, candidate, varnames);
		logFine("Looking for a rule match for " + ruleC + " and " + term);

		if (!ruleC.unifies(term, candidate)) {
			continue;
		}

		if (ruleC.getBody() == null) {
			current = candidate;
			currents.add(candidate);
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
	if (selectNextRuleResult()) {
		return;
	}

	applyPendingCut();

	if (selectNextEvaluationResult()) {
		return;
	}

	selectNextRuleMatch();
}

private boolean selectNextRuleResult() {
	while (ruleIt != null && ruleIt.hasNext()) {
		if (applyPendingCut()) {
			return false;
		}

		current = ruleIt.next();
		logFine(logical_term + " matches the head of a rule.");
		return true;
	}

	return false;
}

private boolean selectNextEvaluationResult() {
	if (il == null) {
		return false;
	}

	while (il.hasNext()) {
		Unifier candidate = cloneBaseUnifier();
		Tuple<PredicateTerm, String> tuple = il.next();
		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm predicate = tuple.getLeft();
		Unifiable term = logical_term.clone();

		if (matchesEvaluationBase(term, predicate, candidate, tuple.getRight())) {
			current = candidate;
			logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
			return true;
		}
	}

	return false;
}

private void selectNextRuleMatch() {
	if (rl == null) {
		return;
	}

	while (rl.hasNext() && !have_been_cut) {
		Unifier candidate = cloneBaseUnifier();
		rule = rl.next();
		ruleC = rule.clone();

		Unifiable term = logical_term.clone();
		Set<String> newVarNames = varnames;
		newVarNames.addAll(candidate.getVarNames());
		ruleC.standardise_apart(term, new Unifier(), newVarNames);

		logFine("Looking for a rule match for " + ruleC + " and " + term);

		if (!ruleC.unifies(term, candidate)) {
			continue;
		}

		if (ruleC.getBody() == null) {
			current = candidate;
			logFine("Unifier for " + logical_term + " and " + rule + " is " + candidate);
		} else {
			evaluateLinearRuleBody(candidate);
		}

		if (current != null) {
			logRuleInstantiation();
			return;
		}
	}
}

private void evaluateLinearRuleBody(Unifier candidate) {
	ruleIt = ruleC.getBody().logicalConsequence(eb, rb, candidate, varnames, so);
	get();

	if (current != null && isPendingCut()) {
		have_been_cut = true;
	}
}

private boolean isTrueBelief() {
	return logical_term instanceof GBelief && ((GBelief) logical_term).isTrue();
}

private boolean applyPendingCut() {
	if (!isPendingCut()) {
		return false;
	}

	have_been_cut = true;
	return true;
}

private boolean isPendingCut() {
	return ruleC != null
			&& ruleC.getBody() instanceof LogExpr
			&& !((LogExpr) ruleC.getBody()).uncut();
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
	String logger = "ail.syntax.EvaluationAndRuleBaseIterator";
	if (AJPFLogger.ltFine(logger)) {
		AJPFLogger.fine(logger, message);
	}
}