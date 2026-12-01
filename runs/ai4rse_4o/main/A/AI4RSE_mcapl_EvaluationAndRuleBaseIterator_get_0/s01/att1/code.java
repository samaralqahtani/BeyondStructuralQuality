private void get() {
    logFine("Checking unification of " + logical_term + " with unifier " + un);

    if (handleCutConditions()) return;

    if (handleTrueGBelief()) return;

    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomSelection();
    } else {
        handleLinearSelection();
    }
}

private void logFine(String message) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", message);
    }
}

private boolean handleCutConditions() {
    if (have_been_cut) return true;

    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    return false;
}

private boolean handleTrueGBelief() {
    if (logical_term instanceof GBelief) {
        GBelief gb = (GBelief) logical_term;
        if (gb.isTrue()) {
            current = new Unifier();
            return true;
        }
    }
    return false;
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRuleIterator();
        processBeliefIterator();
        processRuleList();
        shuffleCurrentsIfNeeded();
    }

    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void handleLinearSelection() {
    processRuleIterator();
    processBeliefIterator();
    processRuleList();
}

private void processRuleIterator() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (handleCutConditions()) break;

        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logFine(logical_term + " matches the head of a rule.");
        return;
    }
}

private void processBeliefIterator() {
    if (il == null) return;

    while (il.hasNext()) {
        Unifier unC = (Unifier) un.clone();
        Tuple<PredicateTerm, String> t = il.next();
        logFine("Checking unification of " + logical_term + " and " + t);

        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();

        if (tryUnification(h2, u, unC, t.getRight())) return;
    }
}

private boolean tryUnification(Unifiable h2, PredicateTerm u, Unifier unC, String context) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, context)) {
            current = unC;
            logFine("Unifier for " + logical_term + " and " + u + " is " + unC);
            return true;
        }
    } else if (h2.unifies(u, unC)) {
        current = unC;
        logFine("Unifier for " + logical_term + " and " + u + " is " + unC);
        return true;
    }
    return false;
}

private void processRuleList() {
    if (rl == null) return;

    while (rl.hasNext() && !have_been_cut) {
        Unifier unC = (Unifier) un.clone();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();

        ruleC.standardise_apart(h, unC, varnames);

        logFine("Looking for a rule match for " + ruleC + " and " + h);

        if (ruleC.unifies(h, unC)) {
            handleRuleBody(unC);
            if (current != null) return;
        }
    }
}

private void handleRuleBody(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
        random_depth++;
        get();
        random_depth--;

        if (current != null && ruleC.getBody() instanceof LogExpr && ((LogExpr) ruleC.getBody()).contains_cut()) {
            have_been_cut = true;
            logFine("Rule instantiated with " + current);
        }
    } else {
        current = unC;
        logFine("Unifier for " + logical_term + " and " + rule + " is " + unC);
    }
}

private void shuffleCurrentsIfNeeded() {
    if (random_depth == 1 && currents.size() > 1) {
        AJPFCollections.shuffle(currents);
        cit = currents.iterator();
        random_depth = 0;
    }
}