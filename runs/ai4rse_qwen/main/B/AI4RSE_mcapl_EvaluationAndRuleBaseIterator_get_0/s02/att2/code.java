private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    
    current = null;
    
    if (have_been_cut || shouldSetHaveBeenCut()) {
        have_been_cut = have_been_cut || shouldSetHaveBeenCut();
        return;
    }
    
    if (isTrueGBelief()) {
        current = new Unifier();
        return;
    }
    
    if (so == AILAgent.SelectionOrder.RANDOM) {
        handleRandomMode();
    } else {
        handleLinearMode();
    }
}

private boolean shouldSetHaveBeenCut() {
    return ruleC != null && (ruleC.getBody() instanceof LogExpr) && !((LogExpr) ruleC.getBody()).uncut();
}

private boolean isTrueGBelief() {
    return logical_term instanceof GBelief && ((GBelief) logical_term).isTrue();
}

private void handleRandomMode() {
    if (random_depth > 0) {
        processRandomIteration();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomIteration() {
    processRuleIteratorRandomly();
    processIlRandomly();
    processRlRandomly();
    finalizeRandomProcessing();
}

private void processRuleIteratorRandomly() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logRuleMatch();
    }
}

private void processIlRandomly() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            logTupleCheck(t);
            
            Unifier unC = (Unifier) un.clone();
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            boolean added = false;
            if (h2 instanceof EBCompare<?>) {
                added = handleEBCompare(unC, t, u, h2);
            }
            
            if (!added && h2.unifies(u, unC)) {
                currents.add(unC);
                logUnifierResult(t, unC);
            }
        }
    }
}

private boolean handleEBCompare(Unifier unC, Tuple<PredicateTerm, String> t, PredicateTerm u, Unifiable h2) {
    if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
        current = unC;
        currents.add(unC);
        logTupleCheck(t);
        return true;
    }
    return false;
}

private void processRlRandomly() {
    if (rl != null) {
        while (rl.hasNext()) {
            RuleAndUnifier ruleUnifier = prepareRuleForUnification();
            if (ruleUnifier.ruleC.unifies(ruleUnifier.h, ruleUnifier.unC)) {
                processRuleUnificationRandom(ruleUnifier);
            }
        }
    }
}

private RuleAndUnifier prepareRuleForUnification() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    Rule ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    ruleC.standardise_apart(h, unC, varnames);
    logRuleSearch(ruleC, h);
    return new RuleAndUnifier(ruleC, h, unC);
}

private void processRuleUnificationRandom(RuleAndUnifier ruleUnifier) {
    if (ruleUnifier.ruleC.getBody() != null) {
        ruleIt = ruleUnifier.ruleC.getBody().logicalConsequence(
            eb, rb, ruleUnifier.unC, varnames, AILAgent.SelectionOrder.LINEAR);
        random_depth++;
        get();
        random_depth--;
        
        if (shouldSetCutAfterEvaluation(ruleUnifier)) {
            have_been_cut = true;
            logRuleInstantiation(ruleUnifier.unC);
        }
    } else {
        current = ruleUnifier.unC;
        logUnifierResultForRule(ruleUnifier.rule, ruleUnifier.unC);
    }
}

private boolean shouldSetCutAfterEvaluation(RuleAndUnifier ruleUnifier) {
    return current != null && ruleUnifier.ruleC.getBody() instanceof LogExpr && 
           ((LogExpr) ruleUnifier.ruleC.getBody()).contains_cut();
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

private void handleLinearMode() {
    if (processRuleIteratorLinearly()) {
        return;
    }
    
    if (have_been_cut || shouldSetHaveBeenCut()) {
        have_been_cut = have_been_cut || shouldSetHaveBeenCut();
        return;
    }
    
    if (processIlLinearly()) {
        return;
    }
    
    processRlLinearly();
}

private boolean processRuleIteratorLinearly() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (shouldBreakOnCutInRuleIterator()) {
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

private boolean shouldBreakOnCutInRuleIterator() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut();
}

private boolean processIlLinearly() {
    if (il != null) {
        while (il.hasNext()) {
            TupleAndUnifier tupleUnifier = prepareTupleForUnification();
            logTupleCheck(tupleUnifier.t);
            
            if (checkUnification(tupleUnifier)) {
                return true;
            }
        }
    }
    return false;
}

private TupleAndUnifier prepareTupleForUnification() {
    Unifier unC = (Unifier) un.clone();
    Tuple<PredicateTerm, String> t = il.next();
    PredicateTerm u = t.getLeft();
    Unifiable h2 = logical_term.clone();
    return new TupleAndUnifier(t, unC, u, h2);
}

private boolean checkUnification(TupleAndUnifier tupleUnifier) {
    if (tupleUnifier.h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) tupleUnifier.h2).unifieswith(
                tupleUnifier.u, tupleUnifier.unC, tupleUnifier.t.getRight())) {
            current = tupleUnifier.unC;
            logUnifierResult(tupleUnifier.t, tupleUnifier.unC);
            return true;
        }
    }
    
    if (tupleUnifier.h2.unifies(tupleUnifier.u, tupleUnifier.unC)) {
        current = tupleUnifier.unC;
        logUnifierResult(tupleUnifier.t, tupleUnifier.unC);
        return true;
    }
    
    return false;
}

private void processRlLinearly() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            RuleAndExtendedUnifier ruleUnifier = prepareRuleForLinearUnification();
            logRuleSearch(ruleUnifier.ruleC, ruleUnifier.h);
            
            if (ruleUnifier.ruleC.unifies(ruleUnifier.h, ruleUnifier.unC)) {
                if (processRuleBodyLinear(ruleUnifier)) {
                    return;
                }
            }
        }
    }
}

private RuleAndExtendedUnifier prepareRuleForLinearUnification() {
    Unifier unC = (Unifier) un.clone();
    rule = rl.next();
    Rule ruleC = rule.clone();
    Unifiable h = logical_term.clone();
    Set<String> newvarnames = new java.util.HashSet<>(varnames);
    newvarnames.addAll(unC.getVarNames());
    ruleC.standardise_apart(h, new Unifier(), newvarnames);
    return new RuleAndExtendedUnifier(ruleC, h, unC, newvarnames);
}

private boolean processRuleBodyLinear(RuleAndExtendedUnifier ruleUnifier) {
    if (ruleUnifier.ruleC.getBody() != null) {
        ruleIt = ruleUnifier.ruleC.getBody().logicalConsequence(eb, rb, ruleUnifier.unC, varnames, so);
        get();
        
        if (shouldSetCutAfterEvaluation(ruleUnifier)) {
            have_been_cut = true;
        }
    } else {
        current = ruleUnifier.unC;
        logUnifierResultForRule(ruleUnifier.ruleC, ruleUnifier.unC);
    }
    
    if (current != null) {
        logRuleInstantiation(current);
        return true;
    }
    
    return false;
}

// Helper classes to reduce parameter passing
private static class RuleAndUnifier {
    final Rule ruleC;
    final Unifiable h;
    final Unifier unC;
    final Rule rule;
    
    RuleAndUnifier(Rule ruleC, Unifiable h, Unifier unC) {
        this.ruleC = ruleC;
        this.h = h;
        this.unC = unC;
        this.rule = null;
    }
}

private static class RuleAndExtendedUnifier extends RuleAndUnifier {
    final Set<String> newvarnames;
    
    RuleAndExtendedUnifier(Rule ruleC, Unifiable h, Unifier unC, Set<String> newvarnames) {
        super(ruleC, h, unC);
        this.newvarnames = newvarnames;
    }
}

private static class TupleAndUnifier {
    final Tuple<PredicateTerm, String> t;
    final Unifier unC;
    final PredicateTerm u;
    final Unifiable h2;
    
    TupleAndUnifier(Tuple<PredicateTerm, String> t, Unifier unC, PredicateTerm u, Unifiable h2) {
        this.t = t;
        this.unC = unC;
        this.u = u;
        this.h2 = h2;
    }
}

// Logging helper methods
private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
    }
}

private void logTupleCheck(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
    }
}

private void logUnifierResult(Tuple<PredicateTerm, String> t, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + t + " is " + unC);
    }
}

private void logUnifierResultForRule(Object ruleObj, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + ruleObj + " is " + unC);
    }
}

private void logRuleSearch(Rule ruleC, Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logRuleInstantiation(Unifier unC) {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + unC);
    }
}