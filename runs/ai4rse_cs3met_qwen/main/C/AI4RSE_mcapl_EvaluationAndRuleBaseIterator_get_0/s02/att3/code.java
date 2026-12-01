private void get() {
    logInitialCheck();
    
    current = null;
    
    if (have_been_cut) {
        return;
    }
    
    if (shouldSetCutFlag()) {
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

private void logInitialCheck() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Checking unification of " + logical_term + " with unifier " + un);
    }
}

private boolean shouldSetCutFlag() {
    return ruleC != null && 
           (ruleC.getBody() instanceof LogExpr) && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private boolean isTrueGBelief() {
    if (logical_term instanceof GBelief) {
        GBelief gb = (GBelief) logical_term;
        return gb.isTrue();
    }
    return false;
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRandomIteration();
        
        if (random_depth == 1) {
            finalizeRandomSelection();
        }
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomIteration() {
    processRuleIteratorForRandom();
    processBeliefIteratorForRandom();
    processRuleBaseIteratorForRandom();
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
            
            logBeliefCheck(t);
            
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            boolean added = tryEBCompareUnification(h2, u, unC, t);
            
            if (!added && h2.unifies(u, unC)) {
                currents.add(unC);
                logUnifierResult(t, unC);
            }
        }
    }
}

private void processRuleBaseIteratorForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleIterationData data = prepareRuleIteration();
            if (data.ruleC.unifies(data.h, data.unC)) {
                processRuleMatchForRandom(data);
            }
        }
    }
}

private void processRuleMatchForRandom(RuleIterationData data) {
    if (data.ruleC.getBody() != null) {
        ruleIt = data.ruleC.getBody().logicalConsequence(eb, rb, data.unC, varnames, AILAgent.SelectionOrder.LINEAR);
        random_depth++;
        get();
        random_depth--;
        
        if (shouldSetCutFlagAfterRuleMatch(data.ruleC)) {
            have_been_cut = true;
            logRuleInstantiation();
        }
    } else {
        current = data.unC;
        logUnifierResultForRule(data.rule, data.unC);
    }
}

private boolean shouldSetCutFlagAfterRuleMatch(Rule ruleToCheck) {
    return current != null && 
           ruleToCheck.getBody() instanceof LogExpr && 
           ((LogExpr) ruleToCheck.getBody()).contains_cut();
}

private void finalizeRandomSelection() {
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
    
    processRuleBaseIteratorForLinear();
}

private boolean processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldSetCutFlag()) {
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

private boolean processBeliefIteratorForLinear() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            Unifier unC = createCloneUnifier();
            
            logBeliefCheck(t);
            
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            if (tryEBCompareUnification(h2, u, unC, t) || h2.unifies(u, unC)) {
                current = unC;
                logUnifierResult(t, unC);
                return true;
            }
        }
    }
    
    return false;
}

private void processRuleBaseIteratorForLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            RuleIterationData data = prepareRuleIteration();
            
            if (data.ruleC.unifies(data.h, data.unC)) {
                if (!processLinearRuleMatch(data)) {
                    return;
                }
            }
        }
    }
}

private boolean processLinearRuleMatch(RuleIterationData data) {
    if (data.ruleC.getBody() != null) {
        ruleIt = data.ruleC.getBody().logicalConsequence(eb, rb, data.unC, varnames, so);
        get();
        
        if (shouldSetCutFlagAfterRuleMatch(data.ruleC)) {
            have_been_cut = true;
        }
    } else {
        current = data.unC;
        logUnifierResultForRule(data.rule, data.unC);
    }
    
    if (current != null) {
        logRuleInstantiation();
        return false;
    }
    
    return true;
}

// Helper methods to reduce duplication
private Unifier createCloneUnifier() {
    return (Unifier) un.clone();
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       logical_term + " matches the head of a rule.");
    }
}

private void logBeliefCheck(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Checking unification of " + logical_term + " and " + t);
    }
}

private void logUnifierResult(Tuple<PredicateTerm, String> t, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Unifier for " + logical_term + " and " + t + " is " + unC);
    }
}

private void logUnifierResultForRule(Rule r, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Unifier for " + logical_term + " and " + r + " is " + unC);
    }
}

private void logRuleInstantiation() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

private boolean tryEBCompareUnification(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            logUnifierResult(t, unC);
            return true;
        }
    }
    return false;
}

private RuleIterationData prepareRuleIteration() {
    Unifier unC = createCloneUnifier();
    Rule ruleLocal = rl.next();
    Rule ruleCLocal = ruleLocal.clone();
    Unifiable h = logical_term.clone();
    
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    ruleCLocal.standardise_apart(h, new Unifier(), newvarnames);
    
    logRuleMatchSearch(ruleCLocal, h);
    
    return new RuleIterationData(unC, ruleLocal, ruleCLocal, h);
}

private void logRuleMatchSearch(Rule ruleToLog, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Looking for a rule match for " + ruleToLog + " and " + h);
    }
}

// Data class to encapsulate rule iteration data
private static class RuleIterationData {
    final Unifier unC;
    final Rule rule;
    final Rule ruleC;
    final Unifiable h;
    
    RuleIterationData(Unifier unC, Rule rule, Rule ruleC, Unifiable h) {
        this.unC = unC;
        this.rule = rule;
        this.ruleC = ruleC;
        this.h = h;
    }
}