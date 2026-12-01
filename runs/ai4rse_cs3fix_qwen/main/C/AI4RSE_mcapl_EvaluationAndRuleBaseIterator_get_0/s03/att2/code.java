private void get() {
    logCheckUnification();
    current = null;

    if (shouldReturnEarly()) {
        return;
    }

    if (isGBeliefTrue()) {
        current = new Unifier();
        return;
    }

    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomSelection();
    } else {
        handleLinearSelection();
    }
}

private void logCheckUnification() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " with unifier " + un);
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

private boolean isGBeliefTrue() {
    if (logical_term instanceof GBelief) {
        GBelief gb = (GBelief) logical_term;
        return gb.isTrue();
    }
    return false;
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRandomDepth();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomDepth() {
    processRuleIteratorForRandom();
    processBeliefIteratorForRandom();
    processRuleBaseIteratorForRandom();

    if (random_depth == 1) {
        shuffleCurrentsIfNeeded();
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
            TupleResult tupleResult = processTupleForRandom(il.next());
            if (tupleResult.foundUnifier) {
                currents.add(tupleResult.unifier);
            }
        }
    }
}

private TupleResult processTupleForRandom(Tuple<PredicateTerm, String> t) {
    logCheckUnificationWithTuple(t);
    
    Unifier unC = (Unifier) un.clone();
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            logSuccessfulUnification(t);
            return new TupleResult(true, unC);
        }
    }

    if (h2.unifies(u, unC)) {
        logSuccessfulUnification(t);
        return new TupleResult(true, unC);
    }
    
    return new TupleResult(false, unC);
}

private void processRuleBaseIteratorForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleProcessingResult result = processRuleForRandom(rl.next());
            if (result.shouldCut) {
                have_been_cut = true;
                if (AJPFLogger.ltFine(logname)) {
                    AJPFLogger.fine(logname, "Rule instantiated with " + current);
                }
            }
        }
    }
}

private RuleProcessingResult processRuleForRandom(Rule nextRule) {
    Unifier unC = (Unifier) un.clone();
    rule = nextRule;
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    
    logLookingForRuleMatch(h);

    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            return processRuleWithBodyForRandom(unC);
        } else {
            current = unC;
            logRuleUnifier(rule, unC);
            return new RuleProcessingResult(false);
        }
    }
    
    return new RuleProcessingResult(false);
}

private RuleProcessingResult processRuleWithBodyForRandom(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    boolean shouldCut = current != null && 
                       ruleC.getBody() instanceof LogExpr && 
                       ((LogExpr) ruleC.getBody()).contains_cut();
                       
    return new RuleProcessingResult(shouldCut);
}

private void shuffleCurrentsIfNeeded() {
    if (currents.size() > 1) {
        AJPFCollections.shuffle(currents);
    }
}

private void handleLinearSelection() {
    if (processLinearRuleIterator()) {
        return;
    }

    checkCutCondition();
    
    if (il != null && processBeliefIteratorForLinear()) {
        return;
    }

    if (rl != null) {
        processRuleBaseIteratorForLinear();
    }
}

private boolean processLinearRuleIterator() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldCutOnRule()) {
            have_been_cut = true;
            break;
        }
        
        current = ruleIt.next();
        logRuleMatch();
        return true;
    }
    
    return false;
}

private boolean shouldCutOnRule() {
    return ruleC != null && 
           ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private void checkCutCondition() {
    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
    }
}

private boolean processBeliefIteratorForLinear() {
    while (il.hasNext()) {
        TupleResult result = processTupleForLinear(il.next());
        if (result.foundUnifier) {
            current = result.unifier;
            return true;
        }
    }
    return false;
}

private TupleResult processTupleForLinear(Tuple<PredicateTerm, String> t) {
    logCheckUnificationWithTuple(t);
    
    Unifier unC = (Unifier) un.clone();
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            logSuccessfulUnification(t);
            return new TupleResult(true, unC);
        }
    }

    if (h2.unifies(u, unC)) {
        logSuccessfulUnification(t);
        return new TupleResult(true, unC);
    }
    
    return new TupleResult(false, unC);
}

private void processRuleBaseIteratorForLinear() {
    while (rl.hasNext() && !have_been_cut) {
        if (processNextRuleForLinear()) {
            return;
        }
    }
}

private boolean processNextRuleForLinear() {
    RuleProcessingResult result = processRuleForLinear(rl.next());
    if (result.shouldCut) {
        have_been_cut = true;
    }
    
    if (current != null) {
        logRuleInstantiated();
        return true;
    }
    
    return false;
}

private RuleProcessingResult processRuleForLinear(Rule nextRule) {
    Unifier unC = createStandardisedUnifier(nextRule);
    
    logLookingForRuleMatch(logical_term.clone());

    if (nextRule.unifies(logical_term.clone(), unC)) {
        ruleC = nextRule.clone();
        return handleRuleUnificationForLinear(unC, ruleC);
    }
    
    return new RuleProcessingResult(false);
}

private Unifier createStandardisedUnifier(Rule nextRule) {
    Unifier unC = (Unifier) un.clone();
    Rule tempRuleC = nextRule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    tempRuleC.standardise_apart(h, new Unifier(), newvarnames);
    return unC;
}

private RuleProcessingResult handleRuleUnificationForLinear(Unifier unC, Rule ruleClone) {
    if (ruleClone.getBody() != null) {
        ruleIt = ruleClone.getBody().logicalConsequence(eb, rb, unC, varnames, so);
        get();
        boolean shouldCut = current != null && 
                           ruleClone.getBody() instanceof LogExpr && 
                           !((LogExpr) ruleClone.getBody()).uncut();
        return new RuleProcessingResult(shouldCut);
    } else {
        current = unC;
        logRuleUnifier(rule, unC);
        return new RuleProcessingResult(false);
    }
}

private void logCheckUnificationWithTuple(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " and " + t);
    }
}

private void logSuccessfulUnification(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + t + " is " + current);
    }
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            logical_term + " matches the head of a rule.");
    }
}

private void logLookingForRuleMatch(Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logRuleUnifier(Rule rule, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + rule + " is " + unC);
    }
}

private void logRuleInstantiated() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

private static class TupleResult {
    final boolean foundUnifier;
    final Unifier unifier;
    
    TupleResult(boolean foundUnifier, Unifier unifier) {
        this.foundUnifier = foundUnifier;
        this.unifier = unifier;
    }
}

private static class RuleProcessingResult {
    final boolean shouldCut;
    
    RuleProcessingResult(boolean shouldCut) {
        this.shouldCut = shouldCut;
    }
}