private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    current = null;

    if (shouldReturnEarly()) {
        return;
    }

    if (logical_term instanceof GBelief gb && gb.isTrue()) {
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

private void handleRandomSelection() {
    if (random_depth > 0) {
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

private void processBeliefIteratorForRandom() {
    if (il == null) return;
    
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logUnificationCheck(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        boolean unified = tryUnifyEBCompare(h2, u, unC, t) || h2.unifies(u, unC);
        if (unified) {
            currents.add(unC);
            logUnifierFound(t, unC);
        }
    }
}

private void processRuleBaseIteratorForRandom() {
    if (rl == null) return;
    
    while (rl.hasNext()) {
        Unifier unC = (Unifier) un.clone();
        rule = rl.next();
        ruleC = rule.clone();
        Unifiable h = logical_term.clone();
        ruleC.standardise_apart(h, unC, varnames);
        
        logRuleSearch(ruleC, h);
        
        if (ruleC.unifies(h, unC)) {
            if (ruleC.getBody() != null) {
                handleRuleWithBody(unC);
            } else {
                current = unC;
                logUnifierFound(rule, unC);
            }
        }
    }
}

private void handleRuleWithBody(Unifier unC) {
    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
    random_depth++;
    get();
    random_depth--;
    
    if (current != null && ruleC.getBody() instanceof LogExpr logExpr && logExpr.contains_cut()) {
        have_been_cut = true;
        if (AJPFLogger.ltFine(logname)) {
            AJPFLogger.fine(logname, "Rule instantiated with " + current);
        }
    }
}

private void handleLinearSelection() {
    if (processRuleIteratorForLinear()) {
        return;
    }

    checkCutCondition();
    
    if (il != null && processBeliefIteratorForLinear()) {
        return;
    }

    if (rl != null) {
        processRuleBaseIteratorForLinear();
    }
}

private boolean processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (isCutInRuleBody()) {
            have_been_cut = true;
            break;
        }
        current = ruleIt.next();
        logRuleMatch();
        return true;
    }
    return false;
}

private boolean isCutInRuleBody() {
    return ruleC != null && ruleC.getBody() instanceof LogExpr logExpr && !logExpr.uncut();
}

private void checkCutCondition() {
    if (isCutInRuleBody()) {
        have_been_cut = true;
    }
}

private boolean processBeliefIteratorForLinear() {
    while (il.hasNext()) {
        Tuple<PredicateTerm, String> t = il.next();
        Unifier unC = (Unifier) un.clone();
        
        logUnificationCheck(t);
        
        PredicateTerm u = t.getLeft();
        Unifiable h2 = logical_term.clone();
        
        if (tryUnifyEBCompare(h2, u, unC, t) || h2.unifies(u, unC)) {
            current = unC;
            logUnifierFound(t, unC);
            return true;
        }
    }
    return false;
}

private boolean tryUnifyEBCompare(Unifiable h2, PredicateTerm u, Unifier unC, Tuple<PredicateTerm, String> t) {
    if (h2 instanceof EBCompare<?> ebCompare) {
        if (((EBCompare<PredicateTerm>) ebCompare).unifieswith(u, unC, t.getRight())) {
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
        
        logRuleSearch(ruleC, h);
        
        if (ruleC.unifies(h, unC)) {
            if (ruleC.getBody() != null) {
                ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
                get();
                
                if (current != null && isCutInRuleBody()) {
                    have_been_cut = true;
                }
            } else {
                current = unC;
                logUnifierFound(rule, unC);
            }

            if (current != null) {
                if (AJPFLogger.ltFine(logname)) {
                    AJPFLogger.fine(logname, "Rule instantiated with " + current);
                }
                return;
            }
        }
    }
}

private void logUnificationCheck(Tuple<PredicateTerm, String> t) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
    }
}

private void logUnifierFound(Object target, Unifier unifier) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + target + " is " + unifier);
    }
}

private void logRuleMatch() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
    }
}

private void logRuleSearch(Rule rule, Unifiable head) {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + rule + " and " + head);
    }
}