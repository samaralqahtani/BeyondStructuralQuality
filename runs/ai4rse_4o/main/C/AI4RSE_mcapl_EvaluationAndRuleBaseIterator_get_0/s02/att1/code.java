private void get() {
    logFine("Checking unification of " + logical_term + " with unifier " + un);

    if (have_been_cut || isCutRule()) {
        have_been_cut = true;
        return;
    }

    if (isTrueGBelief()) {
        current = new Unifier();
        return;
    }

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

private boolean isCutRule() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut();
}

private boolean isTrueGBelief() {
    return logical_term instanceof GBelief && ((GBelief) logical_term).isTrue();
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

private void processRuleIterator() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logFine(logical_term + " matches the head of a rule.");
    }
}

private void processBeliefIterator() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            Unifier unC = (Unifier) un.clone();
            logFine("Checking unification of " + logical_term + " and " + t);

            if (tryUnifyWithBelief(t, unC)) {
                currents.add(unC);
            }
        }
    }
}

private boolean tryUnifyWithBelief(Tuple<PredicateTerm, String> t, Unifier unC) {
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();

    if (h2 instanceof EBCompare<?>) {
        return ((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight());
    }
    return h2.unifies(u, unC);
}

private void processRuleList() {
    if (rl != null) {
        while (rl.hasNext()) {
            Unifier unC = (Unifier) un.clone();
            rule = rl.next();
            ruleC = rule.clone();
            Unifiable h = logical_term.clone();
            ruleC.standardise_apart(h, unC, varnames);

            logFine("Looking for a rule match for " + ruleC + " and " + h);

            if (ruleC.unifies(h, unC)) {
                processRuleBody(unC);
            }
        }
    }
}

private void processRuleBody(Unifier unC) {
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

private void handleLinearSelection() {
    processRuleIteratorLinear();
    processBeliefIteratorLinear();
    processRuleListLinear();
}

private void processRuleIteratorLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (isCutRule()) {
            have_been_cut = true;
            break;
        }

        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logFine(logical_term + " matches the head of a rule.");
        return;
    }
}

private void processBeliefIteratorLinear() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            Unifier unC = (Unifier) un.clone();
            logFine("Checking unification of " + logical_term + " and " + t);

            if (tryUnifyWithBelief(t, unC)) {
                current = unC;
                logFine("Unifier for " + logical_term + " and " + t + " is " + unC);
                return;
            }
        }
    }
}

private void processRuleListLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            Unifier unC = (Unifier) un.clone();
            rule = rl.next();
            ruleC = rule.clone();
            Unifiable h = logical_term.clone();
            Set<String> newVarNames = createNewVarNames(unC);
            ruleC.standardise_apart(h, new Unifier(), newVarNames);

            logFine("Looking for a rule match for " + ruleC + " and " + h);

            if (ruleC.unifies(h, unC)) {
                processRuleBodyLinear(unC);
            }
        }
    }
}

private Set<String> createNewVarNames(Unifier unC) {
    Set<String> newVarNames = varnames;
    newVarNames.addAll(unC.getVarNames());
    return newVarNames;
}

private void processRuleBodyLinear(Unifier unC) {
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
    }
}