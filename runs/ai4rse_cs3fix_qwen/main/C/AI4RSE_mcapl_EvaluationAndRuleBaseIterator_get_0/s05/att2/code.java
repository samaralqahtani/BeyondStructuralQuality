private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    
    current = null;
    
    if (have_been_cut) {
        return;
    }
    
    if (isCutApplied()) {
        return;
    }
    
    if (handleTrueBelief()) {
        return;
    }
    
    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomSelection();
    } else {
        handleLinearSelection();
    }
}

private boolean isCutApplied() {
    if (ruleC != null && (ruleC.getBody() instanceof LogExpr) && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    return false;
}

private boolean handleTrueBelief() {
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
        processRuleIteratorForRandom();
        processBeliefIteratorForRandom();
        processRuleBaseForRandom();
        
        if (random_depth == 1) {
            shuffleAndResetCurrents();
        }
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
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
            Unifier unC = createCloneUnifier();
            
            logUnificationCheck(t);
            
            PredicateTerm u = (PredicateTerm) t.getLeft();
            Unifiable h2 = logical_term.clone();
            boolean added = false;
            
            if (h2 instanceof EBCompare<?>) {
                if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
                    current = unC;
                    currents.add(unC);
                    added = true;
                }
            }
            
            if (!added && h2.unifies(u, unC)) {
                currents.add(unC);
                logUnifierResult(t, unC);
            }
        }
    }
}

private void processRuleBaseForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleProcessingResult result = processSingleRuleRandom();
            if (result.shouldReturn) {
                return;
            }
        }
    }
}

private RuleProcessingResult processSingleRuleRandom() {
    Unifier unC = createCloneUnifier();
    rule = rl.next();
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    
    logRuleSearch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            return handleRuleWithBodyRandom(unC);
        } else {
            return handleRuleWithoutBodyRandom(unC);
        }
    }
    
    return new RuleProcessingResult(false);
}

private RuleProcessingResult handleRuleWithBodyRandom(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (current != null && ruleC.getBody() instanceof LogExpr && ((LogExpr) ruleC.getBody()).contains_cut()) {
        have_been_cut = true;
        logRuleInstantiation();
    }
    
    return new RuleProcessingResult(false);
}

private RuleProcessingResult handleRuleWithoutBodyRandom(Unifier unC) {
    current = unC;
    logUnifierResultForRule(rule, unC);
    return new RuleProcessingResult(false);
}

private void shuffleAndResetCurrents() {
    if (currents.size() > 1) {
        AJPFCollections.shuffle(currents);
    }
    cit = currents.iterator();
    random_depth = 0;
}

private void handleLinearSelection() {
    if (processRuleIteratorForLinear()) {
        return;
    }
    
    if (have_been_cut) {
        return;
    }
    
    if (processBeliefIteratorForLinear()) {
        return;
    }
    
    processRuleBaseForLinear();
}

private boolean processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldApplyCutForLinear()) {
            break;
        }
        
        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logRuleMatch();
        return true;
    }
    
    return false;
}

private boolean shouldApplyCutForLinear() {
    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    return false;
}

private boolean processBeliefIteratorForLinear() {
    if (il != null) {
        while (il.hasNext()) {
            ProcessBeliefResult result = processSingleBelief();
            if (result.foundUnifier) {
                current = result.unifier;
                return true;
            }
        }
    }
    
    return false;
}

private ProcessBeliefResult processSingleBelief() {
    Tuple<PredicateTerm, String> t = il.next();
    Unifier unC = createCloneUnifier();
    
    logUnificationCheck(t);
    
    PredicateTerm u = (PredicateTerm) t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            logUnifierResult(t, unC);
            return new ProcessBeliefResult(true, unC);
        }
    }
    
    if (h2.unifies(u, unC)) {
        logUnifierResult(t, unC);
        return new ProcessBeliefResult(true, unC);
    }
    
    return new ProcessBeliefResult(false, null);
}

private void processRuleBaseForLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            if (processSingleRuleLinear()) {
                return;
            }
        }
    }
}

private boolean processSingleRuleLinear() {
    Unifier unC = createCloneUnifier();
    rule = rl.next();
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
    
    logRuleSearch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        return handleUnifiedRuleLinear(unC);
    }
    
    return false;
}

private boolean handleUnifiedRuleLinear(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
        get();
        
        if (current != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
            have_been_cut = true;
        }
    } else {
        current = unC;
        logUnifierResultForRule(rule, unC);
    }
    
    if (current != null) {
        logRuleInstantiation();
        return true;
    }
    
    return false;
}

// Helper methods for logging
private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
    }
}

private void logUnificationCheck(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
    }
}

private void logUnifierResult(Tuple<PredicateTerm, String> t, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + t + " is " + unC);
    }
}

private void logRuleSearch(Rule ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logUnifierResultForRule(Rule rule, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + rule + " is " + unC);
    }
}

private void logRuleInstantiation() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

private Unifier createCloneUnifier() {
    return (Unifier) un.clone();
}

// Helper classes for return values
private static class RuleProcessingResult {
    final boolean shouldReturn;
    
    RuleProcessingResult(boolean shouldReturn) {
        this.shouldReturn = shouldReturn;
    }
}

private static class ProcessBeliefResult {
    final boolean foundUnifier;
    final Unifier unifier;
    
    ProcessBeliefResult(boolean foundUnifier, Unifier unifier) {
        this.foundUnifier = foundUnifier;
        this.unifier = unifier;
    }
}