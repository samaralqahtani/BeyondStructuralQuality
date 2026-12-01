private void get() {
    logFineCheckingUnification();
    current = null;
    
    if (shouldReturnDueToCut()) {
        return;
    }
    
    if (handleTrueGBelief()) {
        return;
    }
    
    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomSelection();
    } else {
        handleLinearSelection();
    }
}

private boolean shouldReturnDueToCut() {
    if (have_been_cut) {
        return true;
    }
    
    if (ruleC != null && 
        (ruleC.getBody() instanceof LogExpr) && 
        !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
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
        processRandomDepthGreaterThanZero();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomDepthGreaterThanZero() {
    processRuleIteratorForRandom();
    processIlForRandom();
    processRlForRandom();
    
    if (random_depth == 1) {
        finalizeRandomSelection();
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
    if (il == null) {
        return;
    }
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logUnificationCheck(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        boolean incurrents = false;
        
        if (h2 instanceof EBCompare<?>) {
            if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
                current = unC;
                currents.add(unC);
                incurrents = true;
            }
        }
        
        if (!incurrents && h2.unifies(u, unC)) {
            currents.add(unC);
            logUnifierFound(t, unC);
        }
    }
}

private void processRlForRandom() {
    if (rl == null) {
        return;
    }
    
    while (rl.hasNext()) {
        Unifier unC = (Unifier) un.clone();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        ruleC.standardise_apart(h, unC, varnames);
        
        logRuleMatchingAttempt();
        
        if (ruleC.unifies(h, unC)) {
            handleRuleUnificationForRandom(unC);
        }
    }
}

private void handleRuleUnificationForRandom(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(
            eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
        random_depth++;
        get();
        random_depth--;
        
        if (current != null && isRuleWithCut()) {
            have_been_cut = true;
            logRuleInstantiated();
        }
    } else {
        current = unC;
        logUnifierFound(rule, unC);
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
    
    if (shouldReturnDueToCut()) {
        return;
    }
    
    if (processIlForLinear()) {
        return;
    }
    
    processRlForLinear();
}

private boolean processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (isRuleCut()) {
            have_been_cut = true;
            return true;
        }
        
        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        logRuleMatch();
        return true;
    }
    return false;
}

private boolean processIlForLinear() {
    if (il == null) {
        return false;
    }
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logUnificationCheck(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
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
    }
    return false;
}

private void processRlForLinear() {
    if (rl == null) {
        return;
    }
    
    while (rl.hasNext() && !have_been_cut) {
        Unifier unC = (Unifier) un.clone();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        
        standardizeRuleApart(h, unC);
        logRuleMatchingAttempt();
        
        if (ruleC.unifies(h, unC)) {
            handleRuleUnificationForLinear(unC);
            if (current != null) {
                return;
            }
        }
    }
}

private void standardizeRuleApart(Unifiable h, Unifier unC) {
    Set<String> newvarnames = new HashSet<>(varnames);
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
}

private void handleRuleUnificationForLinear(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
        get();
        
        if (current != null && isRuleWithCut()) {
            have_been_cut = true;
        }
    } else {
        current = unC;
        logUnifierFound(rule, unC);
    }
    
    if (current != null) {
        logRuleInstantiated();
    }
}

private boolean isRuleCut() {
    return ruleC != null && 
           (ruleC.getBody() instanceof LogExpr) && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private boolean isRuleWithCut() {
    return ruleC != null &&
           ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            logical_term + " matches the head of a rule.");
    }
}

private void logUnificationCheck(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " and " + t);
    }
}

private void logRuleMatchingAttempt() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Looking for a rule match for " + ruleC + " and " + logical_term);
    }
}

private void logUnifierFound(Object term, Unifier unifier) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + term + " is " + unifier);
    }
}

private void logRuleInstantiated() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}