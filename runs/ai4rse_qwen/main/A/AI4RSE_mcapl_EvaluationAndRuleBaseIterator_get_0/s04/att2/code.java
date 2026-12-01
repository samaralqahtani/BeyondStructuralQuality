private void get() {
    logFineCheckingUnification();
    current = null;
    
    if (shouldReturnEarly()) {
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
        processRandomLogic();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomLogic() {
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
    if (il == null) return;
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logTupleChecking(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        boolean incurrents = processEBCompare(h2, u, unC, t);
        
        if (!incurrents && h2.unifies(u, unC)) {
            currents.add(unC);
            logUnifierFound();
        }
    }
}

private boolean processEBCompare(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (!(h2 instanceof EBCompare<?>)) {
        return false;
    }
    
    if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
        current = unC;
        currents.add(unC);
        return true;
    }
    
    return false;
}

private void processRlForRandom() {
    if (rl == null) return;
    
    while (rl.hasNext()) {
        RuleAndUnifierPair pair = prepareRuleForProcessing();
        if (pair.ruleC.unifies(pair.h, pair.unC)) {
            processUnifiedRuleForRandom(pair.unC, pair.ruleC);
        }
    }
}

private RuleAndUnifierPair prepareRuleForProcessing() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    Rule ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    
    logRuleMatchingAttempt(ruleC, h);
    
    return new RuleAndUnifierPair(ruleC, h, unC);
}

private void processUnifiedRuleForRandom(Unifier unC, Rule ruleC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
        random_depth++;
        get();
        random_depth--;
        
        if (shouldSetCutAfterRuleEvaluation(ruleC)) {
            have_been_cut = true;
            logRuleInstantiation();
        }
    } else {
        current = unC;
        logUnifierFound();
    }
}

private boolean shouldSetCutAfterRuleEvaluation(Rule ruleC) {
    return current != null && 
           ruleC.getBody() instanceof LogExpr && 
           ((LogExpr) ruleC.getBody()).contains_cut();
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
    
    if (isRuleCut()) {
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

private boolean processIlForLinear() {
    if (il == null) return false;
    
    while (il.hasNext()) {
        TupleProcessingResult result = processTupleForLinear(il.next());
        if (result.found) {
            current = result.unifier;
            logUnifierFound();
            return true;
        }
    }
    
    return false;
}

private TupleProcessingResult processTupleForLinear(Tuple<PredicateTerm, String> t) {
    Unifier unC = (Unifier) un.clone();
    
    logTupleChecking(t);
    
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            return new TupleProcessingResult(true, unC);
        }
    }
    
    if (h2.unifies(u, unC)) {
        return new TupleProcessingResult(true, unC);
    }
    
    return new TupleProcessingResult(false, null);
}

private void processRlForLinear() {
    if (rl == null) return;
    
    while (rl.hasNext() && !have_been_cut) {
        RuleAndUnifierPair pair = prepareRuleForLinearProcessing();
        if (pair.ruleC.unifies(pair.h, pair.unC)) {
            if (processRuleInLinearMode(pair)) {
                return;
            }
        }
    }
}

private RuleAndUnifierPair prepareRuleForLinearProcessing() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    Rule ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = new HashSet<>(varnames);
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
    
    logRuleMatchingAttempt(ruleC, h);
    
    return new RuleAndUnifierPair(ruleC, h, unC);
}

private boolean processRuleInLinearMode(RuleAndUnifierPair pair) {
    if (pair.ruleC.getBody() != null) {
        ruleIt = pair.ruleC.getBody().logicalConsequence(eb, rb, pair.unC, varnames, so);
        get();
        
        if (current != null && pair.ruleC.getBody() instanceof LogExpr && 
            !((LogExpr) pair.ruleC.getBody()).uncut()) {
            have_been_cut = true;
        }
    } else {
        current = pair.unC;
        logUnifierFound();
    }
    
    if (current != null) {
        logRuleInstantiation();
        return true;
    }
    
    return false;
}

private void logTupleChecking(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Checking unification of " + logical_term + " and " + t);
    }
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            logical_term + " matches the head of a rule.");
    }
}

private void logRuleMatchingAttempt(Unifiable ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logUnifierFound() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", 
            "Unifier for " + logical_term + " and " + rule + " is " + current);
    }
}

private void logRuleInstantiation() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}

// Helper classes to encapsulate related data
private static class RuleAndUnifierPair {
    final Rule ruleC;
    final Unifiable h;
    final Unifier unC;
    
    RuleAndUnifierPair(Rule ruleC, Unifiable h, Unifier unC) {
        this.ruleC = ruleC;
        this.h = h;
        this.unC = unC;
    }
}

private static class TupleProcessingResult {
    final boolean found;
    final Unifier unifier;
    
    TupleProcessingResult(boolean found, Unifier unifier) {
        this.found = found;
        this.unifier = unifier;
    }
}