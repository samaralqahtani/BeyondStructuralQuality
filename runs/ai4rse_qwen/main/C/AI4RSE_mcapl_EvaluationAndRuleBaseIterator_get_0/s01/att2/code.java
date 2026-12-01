private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    current = null;

    if (shouldReturnEarly()) {
        return;
    }

    if (logical_term instanceof GBelief) {
        GBelief gb = (GBelief) logical_term;
        if (gb.isTrue()) {
            current = new Unifier();
            return;
        }
    }

    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomSelection();
    } else {
        handleLinearSelection();
    }
}

private boolean shouldReturnEarly() {
    if (have_been_cut) {
        return true;
    }

    if (ruleC != null && (ruleC.getBody() instanceof LogExpr) && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    
    return false;
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRandomDepthGreaterThanZero();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomDepthGreaterThanZero() {
    processRuleIteratorForRandom();
    processBeliefIteratorForRandom();
    processRuleBaseIteratorForRandom();

    if (random_depth == 1) {
        shuffleCurrentsIfNecessary();
        cit = currents.iterator();
        random_depth = 0;
    }
}

private void processRuleIteratorForRandom() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logRuleMatch();
    }
}

private void processBeliefIteratorForRandom() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            Unifier unC = cloneUnifier();
            processBeliefTuple(t, unC);
        }
    }
}

private void processBeliefTuple(Tuple<PredicateTerm, String> t, Unifier unC) {
    logCheckingUnification(t);
    
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    boolean incurrents = false;
    
    if (h2 instanceof EBCompare<?>) {
        incurrents = processEBCompare(h2, u, unC, t);
    }

    if (!incurrents && h2.unifies(u, unC)) {
        currents.add(unC);
        logUnifierFound(t, unC);
    }
}

private boolean processEBCompare(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
        current = unC;
        currents.add(unC);
        logCheckingUnification(t);
        return true;
    }
    return false;
}

private void processRuleBaseIteratorForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleIterationData data = prepareRuleIteration();
            if (data.ruleC.unifies(data.h, data.unC)) {
                processRuleUnification(data);
            }
        }
    }
}

private RuleIterationData prepareRuleIteration() {
    Unifier unC = cloneUnifier();
    rule = rl.next();
    Rule ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    logLookingForRuleMatch(ruleC, h);
    return new RuleIterationData(unC, ruleC, h);
}

private void processRuleUnification(RuleIterationData data) {
    if (data.ruleC.getBody() != null) {
        processRuleWithBody(data);
    } else {
        current = data.unC;
        logUnifierFoundForRule(data.ruleC, data.unC);
    }
}

private void processRuleWithBody(RuleIterationData data) {
    ruleIt = data.ruleC.getBody().logicalConsequence(eb, rb, data.unC, varnames, AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (shouldSetCutForRuleWithBody(data)) {
        have_been_cut = true;
        logRuleInstantiated();
    }
}

private boolean shouldSetCutForRuleWithBody(RuleIterationData data) {
    return current != null && data.ruleC.getBody() instanceof LogExpr && ((LogExpr) data.ruleC.getBody()).contains_cut();
}

private void shuffleCurrentsIfNecessary() {
    if (currents.size() > 1) {
        AJPFCollections.shuffle(currents);
    }
}

private void handleLinearSelection() {
    if (processLinearRuleIterator()) {
        return;
    }

    checkForCutInRuleC();
    
    if (il != null) {
        if (processLinearBeliefIterator()) {
            return;
        }
    }

    if (rl != null) {
        processLinearRuleBaseIterator();
    }
}

private boolean processLinearRuleIterator() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldBreakOnUncut()) {
            have_been_cut = true;
            break;
        }
        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logRuleMatch();
        return true;
    }
    return false;
}

private boolean shouldBreakOnUncut() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut();
}

private void checkForCutInRuleC() {
    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
    }
}

private boolean processLinearBeliefIterator() {
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = cloneUnifier();
        logCheckingUnification(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        if (processLinearBeliefUnification(h2, u, unC, t)) {
            return true;
        }
    }
    return false;
}

private boolean processLinearBeliefUnification(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            logUnifierFound(t, unC);
            return true;
        }
    }

    if (h2.unifies(u, unC)) {
        current = unC;
        logUnifierFound(t, unC);
        return true;
    }
    
    return false;
}

private void processLinearRuleBaseIterator() {
    while (rl.hasNext() && !have_been_cut) {
        RuleIterationData data = prepareLinearRuleIteration();
        if (data.ruleC.unifies(data.h, data.unC)) {
            processLinearRuleUnification(data);
            if (current != null) {
                logRuleInstantiated();
                return;
            }
        }
    }
}

private RuleIterationData prepareLinearRuleIteration() {
    Unifier unC = cloneUnifier();
    rule = rl.next();
    Rule ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
    logLookingForRuleMatch(ruleC, h);
    return new RuleIterationData(unC, ruleC, h);
}

private void processLinearRuleUnification(RuleIterationData data) {
    if (data.ruleC.getBody() != null) {
        ruleIt = data.ruleC.getBody().logicalConsequence(eb, rb, data.unC, varnames, so);
        get();
        if (shouldSetCutForRuleWithBody(data)) {
            have_been_cut = true;
        }
    } else {
        current = data.unC;
        logUnifierFoundForRule(data.ruleC, data.unC);
    }
}

private Unifier cloneUnifier() {
    return (Unifier) un.clone();
}

private void logCheckingUnification(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
    }
}

private void logUnifierFound(Tuple<PredicateTerm, String> t, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + t + " is " + unC);
    }
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
    }
}

private void logLookingForRuleMatch(Rule ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logUnifierFoundForRule(Rule rule, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + rule + " is " + unC);
    }
}

private void logRuleInstantiated() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

private static class RuleIterationData {
    final Unifier unC;
    final Rule ruleC;
    final Unifiable h;
    
    RuleIterationData(Unifier unC, Rule ruleC, Unifiable h) {
        this.unC = unC;
        this.ruleC = ruleC;
        this.h = h;
    }
}