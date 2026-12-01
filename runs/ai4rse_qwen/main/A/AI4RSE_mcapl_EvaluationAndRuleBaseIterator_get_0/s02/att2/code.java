private void get() {
    logFineDetails();
    current = null;
    
    if (shouldReturnEarly()) {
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

private void logFineDetails() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " with unifier " + un);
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
    
    return false;
}

private boolean isRuleCut() {
    return ruleC != null && 
           (ruleC.getBody() instanceof LogExpr) && 
           !((LogExpr) ruleC.getBody()).uncut();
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
        processRandomLogic();
    }
    
    if (hasCurrentFromCollection()) {
        current = cit.next();
    }
}

private void processRandomLogic() {
    processRuleIteratorRandom();
    processIlRandom();
    processRlRandom();
    finalizeRandomProcessing();
}

private void processRuleIteratorRandom() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logRuleMatch();
    }
}

private void processIlRandom() {
    if (il != null) {
        while (il.hasNext()) {
            IlProcessingResult result = processIlItem(il.next());
            if (result.shouldAddToCurrents) {
                currents.add(result.unifier);
            }
        }
    }
}

private IlProcessingResult processIlItem(Tuple<PredicateTerm, String> tuple) {
    logTupleCheck(tuple);
    
    Unifier unC = (Unifier) un.clone();
    PredicateTerm predicateTerm = tuple.getLeft();
    Unifiable clonedTerm = logical_term.clone();
    
    if (clonedTerm instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) clonedTerm).unifieswith(predicateTerm, unC, tuple.getRight())) {
            current = unC;
            return new IlProcessingResult(true, unC);
        }
    }
    
    if (clonedTerm.unifies(predicateTerm, unC)) {
        logUnifierDetails(tuple, unC);
        return new IlProcessingResult(true, unC);
    }
    
    return new IlProcessingResult(false, unC);
}

private void processRlRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleProcessingResult result = processRuleItem(rl.next());
            if (result.foundUnifier && isRuleWithCut()) {
                have_been_cut = true;
                logRuleInstantiation();
            }
        }
    }
}

private RuleProcessingResult processRuleItem(Rule ruleItem) {
    Unifier unC = (Unifier) un.clone();
    rule = ruleItem;
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    
    logRuleSearch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
            random_depth++;
            get();
            random_depth--;
            return new RuleProcessingResult(true);
        } else {
            current = unC;
            logUnifierDetails(rule, unC);
            return new RuleProcessingResult(true);
        }
    }
    
    return new RuleProcessingResult(false);
}

private void finalizeRandomProcessing() {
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
        if (isRuleCut()) {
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

private boolean processIlLinear() {
    if (il != null) {
        while (il.hasNext()) {
            IlProcessingResult result = processIlItem(il.next());
            if (result.shouldAddToCurrents) {
                current = result.unifier;
                return true;
            }
        }
    }
    return false;
}

private void processRlLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            if (processRuleInLinearMode(rl.next())) {
                return;
            }
        }
    }
}

private boolean processRuleInLinearMode(Rule ruleItem) {
    Unifier unC = (Unifier) un.clone();
    rule = ruleItem;
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
    
    logRuleSearch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
            get();
            
            if (current != null && isRuleWithCut()) {
                have_been_cut = true;
            }
        } else {
            current = unC;
            logUnifierDetails(rule, unC);
        }
        
        if (current != null) {
            logRuleInstantiation();
            return true;
        }
    }
    
    return false;
}

private boolean hasCurrentFromCollection() {
    return cit != null && cit.hasNext();
}

private boolean isRuleWithCut() {
    return ruleC.getBody() instanceof LogExpr && 
           !((LogExpr) ruleC.getBody()).uncut();
}

private void logTupleCheck(Tuple<PredicateTerm, String> tuple) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " and " + tuple);
    }
}

private void logRuleSearch(Unifiable ruleC, Unifiable h) {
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

private void logUnifierDetails(Object target, Unifier unifier) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + target + " is " + unifier);
    }
}

private void logRuleInstantiation() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

private static class IlProcessingResult {
    final boolean shouldAddToCurrents;
    final Unifier unifier;
    
    IlProcessingResult(boolean shouldAddToCurrents, Unifier unifier) {
        this.shouldAddToCurrents = shouldAddToCurrents;
        this.unifier = unifier;
    }
}

private static class RuleProcessingResult {
    final boolean foundUnifier;
    
    RuleProcessingResult(boolean foundUnifier) {
        this.foundUnifier = foundUnifier;
    }
}