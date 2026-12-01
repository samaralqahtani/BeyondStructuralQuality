private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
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

    if (ruleC != null && (ruleC.getBody() instanceof LogExpr) && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return true;
    }
    
    return false;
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
        processRandomDepth();
    }

    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRandomDepth() {
    processRuleIteratorRandom();
    processBeliefIteratorRandom();
    processRuleBaseIteratorRandom();

    if (random_depth == 1) {
        shuffleAndResetIterator();
    }
}

private void processRuleIteratorRandom() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        logRuleMatch();
    }
}

private void processBeliefIteratorRandom() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            Unifier unC = cloneUnifier();
            
            if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
            }
            
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            boolean unified = tryEBCompareUnification(h2, u, unC, t) || h2.unifies(u, unC);
            
            if (unified) {
                currents.add(unC);
                logUnifier(t, unC);
            }
        }
    }
}

private boolean tryEBCompareUnification(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?>) {
        if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
            current = unC;
            if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
            }
            return true;
        }
    }
    return false;
}

private void processRuleBaseIteratorRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            Unifier unC = cloneUnifier();
            rule = rl.next();
            ruleC = rule.clone();
            Unifiable h = logical_term.clone();
            ruleC.standardise_apart(h, unC, varnames);
            
            logRuleSearch(h);
            
            if (ruleC.unifies(h, unC)) {
                processRuleUnificationRandom(unC);
            }
        }
    }
}

private void processRuleUnificationRandom(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
        random_depth++;
        get();
        random_depth--;
        
        if (shouldSetCutFlag()) {
            have_been_cut = true;
            logRuleInstantiation();
        }
    } else {
        current = unC;
        logUnifier(null, unC);
    }
}

private boolean shouldSetCutFlag() {
    return current != null && ruleC.getBody() instanceof LogExpr && ((LogExpr) ruleC.getBody()).contains_cut();
}

private void shuffleAndResetIterator() {
    if (currents.size() > 1) {
        AJPFCollections.shuffle(currents);
    }
    cit = currents.iterator();
    random_depth = 0;
}

private void handleLinearSelection() {
    processRuleIteratorLinear();
    
    if (shouldSetCutFlagForLinear()) {
        have_been_cut = true;
        return;
    }

    if (current == null) {
        processBeliefIteratorLinear();
    }

    if (current == null && rl != null) {
        processRuleBaseIteratorLinear();
    }
}

private void processRuleIteratorLinear() {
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
    return ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut();
}

private boolean shouldSetCutFlagForLinear() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut();
}

private void processBeliefIteratorLinear() {
    if (il != null) {
        while (il.hasNext()) {
            Tuple<PredicateTerm, String> t = il.next();
            Unifier unC = cloneUnifier();
            
            logUnificationCheck(t);
            
            PredicateTerm u = t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            if (tryEBCompareUnification(h2, u, unC, t) || h2.unifies(u, unC)) {
                current = unC;
                logUnifier(t, unC);
                return;
            }
        }
    }
}

private void processRuleBaseIteratorLinear() {
    while (rl.hasNext() && !have_been_cut) {
        Unifier unC = cloneUnifier();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        
        Set<String> newvarnames = varnames;
        newvarnames.addAll(unC.getVarNames());
        ruleC.standardise_apart(h, new Unifier(), newvarnames);
        
        logRuleSearch(h);
        
        if (ruleC.unifies(h, unC)) {
            processRuleUnificationLinear(unC);
            
            if (current != null) {
                logRuleInstantiation();
                return;
            }
        }
    }
}

private void processRuleUnificationLinear(Unifier unC) {
    if (ruleC.getBody() != null) {
        ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
        get();
        
        if (current != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
            have_been_cut = true;
        }
    } else {
        current = unC;
        logUnifier(null, unC);
    }
}

private Unifier cloneUnifier() {
    return (Unifier) un.clone();
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
    }
}

private void logRuleSearch(Unifiable h) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + ruleC + " and " + h);
    }
}

private void logUnificationCheck(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
    }
}

private void logUnifier(Tuple<PredicateTerm, String> t, Unifier unC) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        String message = (t != null) 
            ? "Unifier for " + logical_term + " and " + t + " is " + unC
            : "Unifier for " + logical_term + " and " + rule + " is " + unC;
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", message);
    }
}

private void logRuleInstantiation() {
    if (AJPFLogger.ltFine(logname)) {
        AJPFLogger.fine(logname, "Rule instantiated with " + current);
    }
}