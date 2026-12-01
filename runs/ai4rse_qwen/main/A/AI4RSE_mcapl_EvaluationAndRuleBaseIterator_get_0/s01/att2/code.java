private void get() {
    logFineCheckingUnification();
    current = null;
    
    if (shouldReturnEarly()) {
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
    
    if (isRuleCut()) {
        have_been_cut = true;
        return true;
    }
    
    if (handleTrueGBelief()) {
        return true;
    }
    
    return false;
}

private void logFineCheckingUnification() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " with unifier " + un);
    }
}

private boolean isRuleCut() {
    return ruleC != null && 
           (ruleC.getBody() instanceof LogExpr) && 
           !((LogExpr) ruleC.getBody()).uncut();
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
        processRandomLogic();
        finalizeRandomSelection();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomLogic() {
    processRuleIteratorRandom();
    processIlRandom();
    processRlRandom();
}

private void processRuleIteratorRandom() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logRuleMatch();
    }
}

private void processIlRandom() {
    if (il == null) return;
    
    while (il.hasNext()) {
        processIlElementRandom();
    }
}

private void processIlElementRandom() {
    Unifier unC = (Unifier) un.clone();
    Tuple<PredicateTerm, String> t = il.next();
    logCheckingUnification(t);
    
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (tryEBCompareUnification(h2, u, unC, t)) {
        currents.add(unC);
        return;
    }
    
    if (h2.unifies(u, unC)) {
        currents.add(unC);
        logUnifierFound(t, unC);
    }
}

private boolean tryEBCompareUnification(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (!(h2 instanceof EBCompare<?>)) {
        return false;
    }
    
    if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
        current = unC;
        return true;
    }
    
    return false;
}

private void processRlRandom() {
    if (rl == null) return;
    
    while (rl.hasNext()) {
        processRlElementRandom();
    }
}

private void processRlElementRandom() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    logLookingForRuleMatch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            handleRuleWithBodyRandom(unC);
        } else {
            current = unC;
            logUnifierFound(rule, unC);
        }
    }
}

private void handleRuleWithBodyRandom(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (current != null && 
        ruleC.getBody() instanceof LogExpr && 
        ((LogExpr) ruleC.getBody()).contains_cut()) {
        have_been_cut = true;
        logRuleInstantiated();
    }
}

private void finalizeRandomSelection() {
    if (random_depth == 1) {
        if (currents.size() > 1) {
            AJPFCollections.shuffle(currents);
        }
        cit = currents.iterator();
        random_depth = 0;
    }
}

private void handleLinearSelection() {
    if (processRuleIteratorLinear()) {
        return;
    }
    
    if (isRuleCut()) {
        have_been_cut = true;
        return;
    }
    
    if (processIlLinear()) {
        return;
    }
    
    processRlLinear();
}

private boolean processRuleIteratorLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (checkRuleCutInLoop()) {
            return true;
        }
        
        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logRuleMatch();
        return true;
    }
    return false;
}

private boolean checkRuleCutInLoop() {
    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    return false;
}

private boolean processIlLinear() {
    if (il == null) return false;
    
    while (il.hasNext()) {
        if (processIlElementLinear()) {
            return true;
        }
    }
    return false;
}

private boolean processIlElementLinear() {
    Unifier unC = (Unifier) un.clone();
    Tuple<PredicateTerm, String> t = il.next();
    logCheckingUnification(t);
    
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (tryEBCompareUnificationLinear(h2, u, unC, t)) {
        return true;
    }
    
    if (h2.unifies(u, unC)) {
        current = unC;
        logUnifierFound(t, unC);
        return true;
    }
    
    return false;
}

private boolean tryEBCompareUnificationLinear(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (!(h2 instanceof EBCompare<?>)) {
        return false;
    }
    
    if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
        current = unC;
        logUnifierFound(t, unC);
        return true;
    }
    
    return false;
}

private void processRlLinear() {
    if (rl == null) return;
    
    while (rl.hasNext() && !have_been_cut) {
        if (processRlElementLinear()) {
            return;
        }
    }
}

private boolean processRlElementLinear() {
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
            
            if (current != null && 
                ruleC.getBody() instanceof LogExpr && 
                !((LogExpr) ruleC.getBody()).uncut()) {
                have_been_cut = true;
            }
        } else {
            current = unC;
            logUnifierFound(rule, unC);
        }
        
        if (current != null) {
            logRuleInstantiated();
            return true;
        }
    }
    
    return false;
}

private void logCheckingUnification(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " and " + t);
    }
}

private void logLookingForRuleMatch(Unifiable ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            logical_term + " matches the head of a rule.");
    }
}

private void logUnifierFound(Object target, Unifier unifier) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + target + " is " + unifier);
    }
}

private void logRuleInstantiated() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}