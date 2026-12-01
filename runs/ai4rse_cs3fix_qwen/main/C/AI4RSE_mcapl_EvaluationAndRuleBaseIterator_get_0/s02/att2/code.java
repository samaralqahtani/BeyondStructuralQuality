private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    current = null;
    
    if (have_been_cut) {
        return;
    }
    
    if (shouldSetCutFlag()) {
        have_been_cut = true;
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

private boolean shouldSetCutFlag() {
    return ruleC != null && (ruleC.getBody() instanceof LogExpr) && !((LogExpr) ruleC.getBody()).uncut();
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
        processRuleIteratorForRandom();
        processIlForRandom();
        processRlForRandom();
        
        if (random_depth == 1) {
            prepareRandomResults();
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
            IlProcessingResult result = processSingleIlItem();
            if (result.shouldAddToCurrents) {
                currents.add(result.unifier);
            }
        }
    }
}

private IlProcessingResult processSingleIlItem() {
    Unifier unC = (Unifier) un.clone();
    Tuple<PredicateTerm, String> t = il.next();
    logCheckingUnification(t);
    
    PredicateTerm u = (PredicateTerm) t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            logCheckingUnification(t);
            return new IlProcessingResult(true, unC);
        }
    }
    
    if (h2.unifies(u, unC)) {
        logUnifierFound(t, unC);
        return new IlProcessingResult(true, unC);
    }
    
    return new IlProcessingResult(false, unC);
}

private void processRlForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleProcessingResult result = processSingleRuleForRandom();
            if (result.shouldReturn) {
                return;
            }
        }
    }
}

private RuleProcessingResult processSingleRuleForRandom() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    logLookingForRuleMatch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        if (ruleC.getBody() != null) {
            processRuleWithBodyForRandom(unC);
        } else {
            current = unC;
            logUnifierFoundForRule(rule, unC);
        }
    }
    
    return new RuleProcessingResult(false);
}

private void processRuleWithBodyForRandom(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (current != null && ruleC.getBody() instanceof LogExpr && ((LogExpr) ruleC.getBody()).contains_cut()) {
        have_been_cut = true;
        logRuleInstantiated(current);
    }
}

private void prepareRandomResults() {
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
    
    if (processIlForLinear()) {
        return;
    }
    
    processRlForLinear();
}

private boolean processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldSetCutFlagForLinear()) {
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

private boolean shouldSetCutFlagForLinear() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut();
}

private boolean processIlForLinear() {
    if (il != null) {
        while (il.hasNext()) {
            if (processSingleIlItemForLinear()) {
                return true;
            }
        }
    }
    return false;
}

private boolean processSingleIlItemForLinear() {
    Unifier unC = (Unifier) un.clone();
    Tuple<PredicateTerm, String> t = il.next();
    logCheckingUnification(t);
    
    PredicateTerm u = (PredicateTerm) t.getLeft();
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
    
    return false;
}

private void processRlForLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            if (processSingleRuleForLinear()) {
                return;
            }
        }
    }
}

private boolean processSingleRuleForLinear() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = varnames;
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
    logLookingForRuleMatch(ruleC, h);
    
    if (ruleC.unifies(h, unC)) {
        return handleUnifiedRuleForLinear(unC);
    }
    
    return false;
}

private boolean handleUnifiedRuleForLinear(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
        get();
        
        if (current != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
            have_been_cut = true;
        }
    } else {
        current = unC;
        logUnifierFoundForRule(rule, unC);
    }
    
    if (current != null) {
        logRuleInstantiated(current);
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

private void logRuleInstantiated(Unifier current) {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

// Helper classes for encapsulating processing results
private static class IlProcessingResult {
    final boolean shouldAddToCurrents;
    final Unifier unifier;
    
    IlProcessingResult(boolean shouldAddToCurrents, Unifier unifier) {
        this.shouldAddToCurrents = shouldAddToCurrents;
        this.unifier = unifier;
    }
}

private static class RuleProcessingResult {
    final boolean shouldReturn;
    
    RuleProcessingResult(boolean shouldReturn) {
        this.shouldReturn = shouldReturn;
    }
}