private void get() {
    logFine("Checking unification of " + logical_term + " with unifier " + un);

    if (handleCutConditions()) return;

    if (handleGBelief()) return;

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

private boolean handleGBelief() {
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

        if (random_depth == 1) {
            shuffleCurrents();
        }
    }

    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void handleLinearSelection() {
    processRuleIterator();

    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
    }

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
    if (il != null) {
        while (il.hasNext()) {
            Unifier unC = (Unifier) un.clone();
            Tuple<PredicateTerm, String> t = il.next();
            logFine("Checking unification of " + logical_term + " and " + t);

            if (unifyWithBelief(t, unC)) return;
        }
    }
}

private boolean unifyWithBelief(Tuple<PredicateTerm, String> t, Unifier unC) {
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();

    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            logFine("Unifier for " + logical_term + " and " + t + " is " + unC);
            return true;
        }
    }

    if (h2.unifies(u, unC)) {
        current = unC;
        logFine("Unifier for " + logical_term + " and " + t + " is " + unC);
        return true;
    }

    return false;
}

private void processRuleList() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            Unifier unC = (Unifier) un.clone();
            rule = rl.next();
            ruleC = rule.clone();
            Unifiable h = logical_term.clone();
            Set<String> newvarnames = new HashSet<>(varnames);
            newvarnames.addAll(unC.getVarNames());
            ruleC.standardise_apart(h, new Unifier(), newvarnames);

            logFine("Looking for a rule match for " + ruleC + " and " + h);

            if (unifyWithRule(h, unC)) return;
        }
    }
}

private boolean unifyWithRule(Unifiable h, Unifier unC) {
    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
            get();

            if (current != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
                have_been_cut = true;
            }
        } else {
            current = unC;
            logFine("Unifier for " + logical_term + " and " + rule + " is " + unC);
        }

        if (current != null) {
            logFine("Rule instantiated with " + current);
            return true;
        }
    }

    return false;
}

private void shuffleCurrents() {
    if (currents.size() > 1) {
        AJPFCollections.shuffle(currents);
    }
    cit = currents.iterator();
    random_depth = 0;
}