private void get() {
	logFine("Checking unification of " + logical_term + " with unifier " + un);
	current = null;

	if (have_been_cut || isCurrentRuleCut()) {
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
	return logical_term instanceof GBelief && ((GBelief) logical_term).isTrue();
}

private boolean isCurrentRuleCut() {
	return ruleC != null
			&& ruleC.getBody() instanceof LogExpr
			&& !((LogExpr) ruleC.getBody()).uncut();
}

private void getRandom() {
	if (random_depth > 0) {
		collectRandomRuleResults();
		collectRandomEvaluationResults();
		collectRandomRules();
		prepareRandomIterator();
	}

	if (cit != null && cit.hasNext()) {
		current = cit.next();
	}
}

private void collectRandomRuleResults() {
	while (ruleIt != null && ruleIt.hasNext()) {
		Unifier ruleUnifier = ruleIt.next();
		currents.add(ruleUnifier);
		logFine(logical_term + " matches the head of a rule.");
	}
}

private void collectRandomEvaluationResults() {
	if (il == null) {
		return;
	}

	while (il.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		Tuple<PredicateTerm, String> tuple = il.next();

		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm evaluationTerm = tuple.getLeft();
		Unifiable clonedTerm = logical_term.clone();
		boolean comparisonMatched = false;

		if (clonedTerm instanceof EBCompare<?>) {
			comparisonMatched = ((EBCompare<PredicateTerm>) clonedTerm)
					.unifieswith(evaluationTerm, candidate, tuple.getRight());

			if (comparisonMatched) {
				current = candidate;
				currents.add(candidate);
				logFine("Checking unification of " + logical_term + " and " + tuple);
			}
		}

		boolean ordinaryMatch = clonedTerm.unifies(evaluationTerm, candidate);
		if (!comparisonMatched && ordinaryMatch) {
			currents.add(candidate);
			logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
		}
	}
}

private void collectRandomRules() {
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
		try {
			get();
		} finally {
			random_depth--;
		}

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
	if (selectLinearRuleResult()) {
		return;
	}

	if (isCurrentRuleCut()) {
		have_been_cut = true;
	}

	if (selectLinearEvaluationResult()) {
		return;
	}

	selectLinearRule();
}

private boolean selectLinearRuleResult() {
	while (ruleIt != null && ruleIt.hasNext()) {
		if (isCurrentRuleCut()) {
			have_been_cut = true;
			break;
		}

		current = ruleIt.next();
		logFine(logical_term + " matches the head of a rule.");
		return true;
	}

	return false;
}

private boolean selectLinearEvaluationResult() {
	if (il == null) {
		return false;
	}

	while (il.hasNext()) {
		Unifier candidate = (Unifier) un.clone();
		Tuple<PredicateTerm, String> tuple = il.next();

		logFine("Checking unification of " + logical_term + " and " + tuple);

		PredicateTerm evaluationTerm = tuple.getLeft();
		Unifiable clonedTerm = logical_term.clone();

		if (clonedTerm instanceof EBCompare<?>
				&& ((EBCompare<PredicateTerm>) clonedTerm)
						.unifieswith(evaluationTerm, candidate, tuple.getRight())) {
			setCurrentEvaluationResult(candidate, tuple);
			return true;
		}

		if (clonedTerm.unifies(evaluationTerm, candidate)) {
			setCurrentEvaluationResult(candidate, tuple);
			return true;
		}
	}

	return false;
}

private void setCurrentEvaluationResult(
		Unifier candidate,
		Tuple<PredicateTerm, String> tuple) {
	current = candidate;
	logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
}

private void selectLinearRule() {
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

	ruleIt = ruleC.getBody().logicalConsequence(eb, rb, candidate, varnames, so);
	get();

	if (current != null && isCurrentRuleCut()) {
		have_been_cut = true;
	}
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