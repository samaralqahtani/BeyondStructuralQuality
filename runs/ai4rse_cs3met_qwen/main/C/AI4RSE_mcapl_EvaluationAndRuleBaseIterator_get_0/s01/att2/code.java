private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " with unifier " + un);
    }
    
    current = null;

    if (shouldReturnEarly()) {
        return;
    }

    if (logical_term instanceof GBelief) {
        handleGBeliefCase();
        if (current != null) {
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
    
    if (ruleC != null && (ruleC.getBody() instanceof LogExpr) && 
        !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    
    return false;
}

private void handleGBeliefCase() {
    GBelief gb = (GBelief) logical_term;
    if (gb.isTrue()) {
        current = new Unifier();
    }
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRandomDepthGreaterThanZero();
    } else {
        processRandomDepthZero();
    }
}

private void processRandomDepthGreaterThanZero() {
    processRuleIteratorForRandom();
    processBeliefIteratorForRandom();
    processRuleBaseIteratorForRandom();

    if (random_depth == 1) {
        if (currents.size() > 1) {
            AJPFCollections.shuffle(currents);
        }
        cit = currents.iterator();
        random_depth = 0;
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomDepthZero() {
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
    if (il == null) return;
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logCheckingUnification(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        boolean addedToCurrents = false;
        if (h2 instanceof EBCompare<?>) {
            addedToCurrents = handleEBCompareCase(h2, u, unC, t);
        }
        
        if (!addedToCurrents && h2.unifies(u, unC)) {
            currents.add(unC);
            logUnifierFound(t, unC);
        }
    }
}

private boolean handleEBCompareCase(Unifiable h2, PredicateTerm u, Unifier unC, 
                                   Tuple<PredicateTerm, String> t) {
    if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
        current = unC;
        currents.add(unC);
        logCheckingUnification(t);
        return true;
    }
    return false;
}

private void processRuleBaseIteratorForRandom() {
    if (rl == null) return;
    
    while (rl.hasNext()) {
        Unifier unC = (Unifier) un.clone();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        ruleC.standardise_apart(h, unC, varnames);
        
        logLookingForRuleMatch(ruleC, h);
        
        if (ruleC.unifies(h, unC)) {
            if (ruleC.getBody() != null) {
                handleRuleWithBody(unC);
            } else {
                handleRuleWithoutBody(unC);
            }
        }
    }
}

private void handleRuleWithBody(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, 
                                                 AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (current != null && ruleC.getBody() instanceof LogExpr && 
        ((LogExpr) ruleC.getBody()).contains_cut()) {
        have_been_cut = true;
        logRuleInstantiated();
    }
}

private void handleRuleWithoutBody(Unifier unC) {
    current = unC;
    logUnifierFound(rule, unC);
}

private void handleLinearSelection() {
    processRuleIteratorForLinear();
    
    if (shouldSetCutFlag()) {
        have_been_cut = true;
        return;
    }
    
    if (current == null) {
        processBeliefIteratorForLinear();
    }
    
    if (current == null && rl != null) {
        processRuleBaseIteratorForLinear();
    }
}

private boolean shouldSetCutFlag() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private void processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldBreakOnCut()) {
            have_been_cut = true;
            break;
        }
        
        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logRuleMatch();
        return;
    }
}

private boolean shouldBreakOnCut() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private void processBeliefIteratorForLinear() {
    if (il == null) return;
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logCheckingUnification(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        if (handleLinearEBCompareCase(h2, u, unC, t)) {
            return;
        }
        
        if (h2.unifies(u, unC)) {
            current = unC;
            logUnifierFound(t, unC);
            return;
        }
    }
}

private boolean handleLinearEBCompareCase(Unifiable h2, PredicateTerm u, Unifier unC,
                                         Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            logUnifierFound(t, unC);
            return true;
        }
    }
    return false;
}

private void processRuleBaseIteratorForLinear() {
    while (rl.hasNext() && !have_been_cut) {
        Unifier unC = (Unifier) un.clone();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        
        Set<String> newvarnames = varnames;
        newvarnames.addAll(unC.getVarNames());
        ruleC.standardise_apart(h, new Unifier(), newvarnames);
        
        logLookingForRuleMatch(ruleC, h);
        
        if (ruleC.unifies(h, unC)) {
            if (ruleC.getBody() != null) {
                ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
                get();
                
                if (current != null && ruleC.getBody() instanceof LogExpr && 
                    !((LogExpr) ruleC.getBody()).uncut()) {
                    have_been_cut = true;
                }
            } else {
                handleRuleWithoutBody(unC);
            }
            
            if (current != null) {
                logRuleInstantiated();
                return;
            }
        }
    }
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