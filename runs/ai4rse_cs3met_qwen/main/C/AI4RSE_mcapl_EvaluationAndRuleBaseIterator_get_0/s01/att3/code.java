private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " with unifier " + un);
    }
    
    current = null;

    if (shouldReturnEarly()) {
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

private boolean shouldReturnEarly() {
    if (have_been_cut) {
        return true;
    }
    
    if (ruleC != null && (ruleC.getBody() instanceof LogExpr) && 
        !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    
    return false;
}

private boolean isTrueGBelief() {
    return logical_term instanceof GBelief && ((GBelief) logical_term).isTrue();
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRandomDepthPositive();
    }
    
    if (hasCurrentFromIterator()) {
        current = cit.next();
    }
}

private void processRandomDepthPositive() {
    collectRuleUnifiers();
    collectBeliefUnifiers();
    collectRuleBaseUnifiers();
    
    if (random_depth == 1) {
        shuffleAndResetCurrents();
    }
}

private void collectRuleUnifiers() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logRuleMatch();
    }
}

private void collectBeliefUnifiers() {
    if (il == null) return;
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = cloneUnifier();
        
        logCheckingUnification(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        boolean unified = tryEBCompareUnification(h2, u, unC, t) || 
                          h2.unifies(u, unC);
                          
        if (unified) {
            currents.add(unC);
            logUnifierFound(t, unC);
        }
    }
}

private boolean tryEBCompareUnification(Unifiable h2, PredicateTerm u, 
                                       Unifier unC, Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            return true;
        }
    }
    return false;
}

private void collectRuleBaseUnifiers() {
    if (rl == null) return;
    
    while (rl.hasNext()) {
        Unifier unC = cloneUnifier();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        ruleC.standardise_apart(h, unC, varnames);
        
        logLookingForRuleMatch(ruleC, h);
        
        if (ruleC.unifies(h, unC)) {
            processRuleUnification(unC);
        }
    }
}

private void processRuleUnification(Unifier unC) {
    if (ruleC.getBody() != null) {
        handleRuleWithBody(unC);
    } else {
        current = unC;
        logUnifierFound(rule, unC);
    }
}

private void handleRuleWithBody(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, 
                                                 AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (shouldSetCutFlag()) {
        have_been_cut = true;
        logRuleInstantiated();
    }
}

private void shuffleAndResetCurrents() {
    if (currents.size() > 1) {
        AJPFCollections.shuffle(currents);
    }
    cit = currents.iterator();
    random_depth = 0;
}

private boolean hasCurrentFromIterator() {
    return cit != null && cit.hasNext();
}

private void handleLinearSelection() {
    if (processRuleIteratorLinear()) {
        return;
    }
    
    if (shouldSetCutFlag()) {
        have_been_cut = true;
        return;
    }
    
    if (processBeliefIteratorLinear()) {
        return;
    }
    
    processRuleBaseIteratorLinear();
}

private boolean processRuleIteratorLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldBreakOnCut()) {
            have_been_cut = true;
            return true;
        }
        
        current = ruleIt.next();
        logRuleMatch();
        return true;
    }
    return false;
}

private boolean shouldBreakOnCut() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private boolean processBeliefIteratorLinear() {
    if (il == null) return false;
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = cloneUnifier();
        
        logCheckingUnification(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        if (tryLinearEBCompareUnification(h2, u, unC, t)) {
            return true;
        }
        
        if (h2.unifies(u, unC)) {
            current = unC;
            logUnifierFound(t, unC);
            return true;
        }
    }
    return false;
}

private boolean tryLinearEBCompareUnification(Unifiable h2, PredicateTerm u, 
                                             Unifier unC, Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            logUnifierFound(t, unC);
            return true;
        }
    }
    return false;
}

private void processRuleBaseIteratorLinear() {
    if (rl == null) return;
    
    while (rl.hasNext() && !have_been_cut) {
        Unifier unC = cloneUnifier();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        
        Set<String> newvarnames = varnames;
        newvarnames.addAll(unC.getVarNames());
        ruleC.standardise_apart(h, new Unifier(), newvarnames);
        
        logLookingForRuleMatch(ruleC, h);
        
        if (ruleC.unifies(h, unC)) {
            processLinearRuleUnification(unC);
            if (current != null) {
                if (AJPFLogger.ltFine(logname)) {
                    AJPFLogger.fine(logname, "Rule instantiated with " + current);
                }
                return;
            }
        }
    }
}

private void processLinearRuleUnification(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
        get();
        
        if (shouldSetCutFlag()) {
            have_been_cut = true;
        }
    } else {
        current = unC;
        logUnifierFound(rule, unC);
    }
}

private boolean shouldSetCutFlag() {
    return current != null && ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private Unifier cloneUnifier() {
    return (Unifier) un.clone();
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

private void logCheckingUnification(Object rule) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " and " + rule);
    }
}

private void logUnifierFound(Object first, Unifier unifier) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + first + " is " + unifier);
    }
}

private void logLookingForRuleMatch(Object ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logRuleInstantiated() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}