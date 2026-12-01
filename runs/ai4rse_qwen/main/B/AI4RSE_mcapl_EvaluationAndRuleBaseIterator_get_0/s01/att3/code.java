private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    
    current = null;
    
    if (have_been_cut) {
        return;
    }
    
    if (shouldSetHaveBeenCut()) {
        have_been_cut = true;
        return;
    }
    
    if (handleGBeliefTruth()) {
        return;
    }
    
    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomSelection();
    } else {
        handleLinearSelection();
    }
}

private boolean shouldSetHaveBeenCut() {
    return ruleC != null && 
           (ruleC.getBody() instanceof LogExpr) && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private boolean handleGBeliefTruth() {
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
        processIlForRandom();
        processRlForRandom();
        
        if (random_depth == 1) {
            finalizeRandomSelection();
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

private void processIlForRandom() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            logCheckingUnification(t);
            
            Unifier unC = (Unifier) un.clone();
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            boolean unified = tryUnifyWithEBCompare(h2, u, unC, t) || 
                              tryStandardUnify(h2, u, unC);
                              
            if (unified) {
                currents.add(unC);
            }
        }
    }
}

private void processRlForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            Unifier unC = createUnifierClone();
            RuleData ruleData = getNextRule();
            
            Unifiable h = logical_term.clone();
            ruleData.ruleC.standardise_apart(h, unC, varnames);
            
            logLookingForRuleMatch(ruleData.ruleC, h);
            
            if (ruleData.ruleC.unifies(h, unC)) {
                if (handleRuleBody(unC, ruleData)) {
                    return;
                }
            }
        }
    }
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
    
    if (shouldSetHaveBeenCut()) {
        have_been_cut = true;
        return;
    }
    
    if (processIlForLinear()) {
        return;
    }
    
    processRlForLinear();
}

private boolean processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldBreakDueToCut()) {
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

private boolean processIlForLinear() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            logCheckingUnification(t);
            
            Unifier unC = createUnifierClone();
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            if (tryUnifyWithEBCompare(h2, u, unC, t) || 
                tryStandardUnify(h2, u, unC)) {
                current = unC;
                logSuccessfulUnification(t, unC);
                return true;
            }
        }
    }
    return false;
}

private void processRlForLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            Unifier unC = createUnifierClone();
            RuleData ruleData = getNextRule();
            
            prepareRuleForUnification(ruleData, unC);
            
            if (ruleData.ruleC.unifies(logical_term.clone(), unC)) {
                if (handleRuleBody(unC, ruleData)) {
                    return;
                }
            }
        }
    }
}

// Helper methods
private boolean shouldBreakDueToCut() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private Unifier createUnifierClone() {
    return (Unifier) un.clone();
}

private RuleData getNextRule() {
    rule = rl.next();
    Rule ruleC = rule.clone();
    return new RuleData(rule, ruleC);
}

private void prepareRuleForUnification(RuleData ruleData, Unifier unC) {
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    ruleData.ruleC.standardise_apart(h, new Unifier(), newvarnames);
    logLookingForRuleMatch(ruleData.ruleC, h);
}

private boolean handleRuleBody(Unifier unC, RuleData ruleData) {
    if (ruleData.ruleC.getBody() != null) {
        ruleIt = ruleData.ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, 
                     so == AILAgent.SelectionOrder.RANDOM ? AILAgent.SelectionOrder.LINEAR : so);
        
        if (so == AILAgent.SelectionOrder.RANDOM) {
            random_depth++;
            get();
            random_depth--;
        } else {
            get();
        }
        
        if (shouldSetCutAfterRuleEvaluation(ruleData)) {
            have_been_cut = true;
            logRuleInstantiated(unC);
        }
    } else {
        current = unC;
        logSuccessfulRuleUnification(ruleData.rule, unC);
    }
    
    if (current != null) {
        logRuleInstantiated(unC);
        return true;
    }
    
    return false;
}

private boolean shouldSetCutAfterRuleEvaluation(RuleData ruleData) {
    return current != null && ruleData.ruleC.getBody() instanceof LogExpr && 
           ((LogExpr) ruleData.ruleC.getBody()).contains_cut();
}

private boolean tryUnifyWithEBCompare(Unifiable h2, PredicateTerm u, Unifier unC, 
                                     Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            return true;
        }
    }
    return false;
}

private boolean tryStandardUnify(Unifiable h2, PredicateTerm u, Unifier unC) {
    if (h2.unifies(u, unC)) {
        current = unC;
        return true;
    }
    return false;
}

// Logging helper methods
private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       logical_term + " matches the head of a rule.");
    }
}

private void logCheckingUnification(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Checking unification of " + logical_term + " and " + t);
    }
}

private void logLookingForRuleMatch(Rule ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logSuccessfulUnification(Tuple<PredicateTerm, String> t, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Unifier for " + logical_term + " and " + t + " is " + unC);
    }
}

private void logSuccessfulRuleUnification(Rule rule, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
                       "Unifier for " + logical_term + " and " + rule + " is " + unC);
    }
}

private void logRuleInstantiated(Unifier unC) {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

// Data class to encapsulate rule data
private static class RuleData {
    final Rule rule;
    final Rule ruleC;
    
    RuleData(Rule rule, Rule ruleC) {
        this.rule = rule;
        this.ruleC = ruleC;
    }
}