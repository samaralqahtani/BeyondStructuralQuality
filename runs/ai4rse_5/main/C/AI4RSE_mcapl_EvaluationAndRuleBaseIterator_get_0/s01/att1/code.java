private void get() {
    logFine("Checking unification of " + logical_term + " with unifier " + un);
    current = null;

    if (have_been_cut || markCutIfTriggered()) {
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
        collectRuleResults();
        collectEvaluationResults();
        collectRandomRuleResults();
        initialiseRandomIterator();
    }

    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void collectRuleResults() {
    while (ruleIt != null && ruleIt.hasNext()) {
        currents.add(ruleIt.next());
        logFine(logical_term + " matches the head of a rule.");
    }
}

private void collectEvaluationResults() {
    if (il == null) {
        return;
    }

    while (il.hasNext()) {
        Unifier candidate = cloneBaseUnifier();
        Tuple<PredicateTerm, String> tuple = il.next();
        logFine("Checking unification of " + logical_term + " and " + tuple);

        PredicateTerm predicate = tuple.getLeft();
        Unifiable term = logical_term.clone();

        if (unifiesEvaluationTerm(term, predicate, candidate, tuple.getRight())) {
            currents.add(candidate);
            logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
        }
    }
}

@SuppressWarnings("unchecked")
private boolean unifiesEvaluationTerm(
        Unifiable term,
        PredicateTerm predicate,
        Unifier candidate,
        String evaluationBaseName) {

    if (term instanceof EBCompare<?>) {
        EBCompare<PredicateTerm> comparison = (EBCompare<PredicateTerm>) term;
        if (comparison.unifieswith(predicate, candidate, evaluationBaseName)) {
            current = candidate;
            return true;
        }
    }

    return term.unifies(predicate, candidate);
}

private void collectRandomRuleResults() {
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

        if (current != null && bodyContainsCut(ruleC)) {
            have_been_cut = true;
            logRuleInstantiation();
        }
    }
}

private void initialiseRandomIterator() {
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

    markCutIfTriggered();

    if (selectNextEvaluationResult()) {
        return;
    }

    selectNextRule();
}

private boolean selectNextRuleResult() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (markCutIfTriggered()) {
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

        if (unifiesEvaluationTerm(term, predicate, candidate, tuple.getRight())) {
            current = candidate;
            logFine("Unifier for " + logical_term + " and " + tuple + " is " + candidate);
            return true;
        }
    }

    return false;
}

private void selectNextRule() {
    if (rl == null) {
        return;
    }

    while (rl.hasNext() && !have_been_cut) {
        Unifier candidate = cloneBaseUnifier();
        rule = rl.next();
        ruleC = rule.clone();

        Unifiable term = logical_term.clone();
        Set<String> newVariableNames = varnames;
        newVariableNames.addAll(candidate.getVarNames());
        ruleC.standardise_apart(term, new Unifier(), newVariableNames);

        logFine("Looking for a rule match for " + ruleC + " and " + term);

        if (!ruleC.unifies(term, candidate)) {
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

    if (current != null && isTriggeredCut(ruleC)) {
        have_been_cut = true;
    }
}

private boolean isTrueBelief() {
    return logical_term instanceof GBelief && ((GBelief) logical_term).isTrue();
}

private boolean markCutIfTriggered() {
    if (!isTriggeredCut(ruleC)) {
        return false;
    }

    have_been_cut = true;
    return true;
}

private boolean isTriggeredCut(Rule candidateRule) {
    return candidateRule != null
            && candidateRule.getBody() instanceof LogExpr
            && !((LogExpr) candidateRule.getBody()).uncut();
}

private boolean bodyContainsCut(Rule candidateRule) {
    return candidateRule != null
            && candidateRule.getBody() instanceof LogExpr
            && ((LogExpr) candidateRule.getBody()).contains_cut();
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