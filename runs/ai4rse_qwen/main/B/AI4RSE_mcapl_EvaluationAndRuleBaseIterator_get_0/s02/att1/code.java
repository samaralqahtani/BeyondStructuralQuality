private void get() {
    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " with unifier " + un);
    }
    
    current = null;
    
    if (have_been_cut) {
        return;
    }
    
    if (shouldSetHaveBeenCut()) {
        have_been_cut = true;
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

private boolean shouldSetHaveBeenCut() {
    return ruleC != null && (ruleC.getBody() instanceof LogExpr) && !((LogExpr) ruleC.getBody()).uncut();
}

private void handleGBeliefCase() {
    GBelief gb = (GBelief) logical_term;
    if (gb.isTrue()) {
        current = new Unifier();
    }
}

private void handleRandomSelection() {
    if (random_depth > 0) {
        processRuleIteratorForRandom();
        processIlForRandom();
        processRlForRandom();
        finalizeRandomProcessing();
    }
    
    if (cit != null && cit.hasNext()) {
        current = cit.next();
    }
}

private void processRuleIteratorForRandom() {
    while (ruleIt != null && ruleIt.hasNext()) {
        Unifier ruleUn = ruleIt.next();
        currents.add(ruleUn);
        if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
            AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
        }
    }
}

private void processIlForRandom() {
    if (il != null) {
        while (il.hasNext()) {
            boolean incurrents = false;
            Unifier unC = (Unifier) un.clone();
            Tuple<PredicateTerm, String> t = il.next();
            
            if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
            }
            
            PredicateTerm u = (PredicateTerm) t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            if (h2 instanceof EBCompare<?>) {
                if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
                    current = unC;
                    currents.add(unC);
                    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
                    }
                    incurrents = true;
                }
            }
            
            if (!incurrents && h2.unifies(u, unC)) {
                currents.add(unC);
                if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                    AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + t + " is " + unC);
                }
            }
        }
    }
}

private void processRlForRandom() {
    if (rl != null) {
        while (rl.hasNext()) {
            Unifier unC = (Unifier) un.clone();
            rule = rl.next();
            ruleC = rule.clone();
            Unifiable h = logical_term.clone();
            ruleC.standardise_apart(h, unC, varnames);
            
            if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + ruleC + " and " + h);
            }
            
            if (ruleC.unifies(h, unC)) {
                if (ruleC.getBody() != null) {
                    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, AILAgent.SelectionOrder.LINEAR);
                    random_depth++;
                    get();
                    random_depth--;
                    
                    if (current != null && ruleC.getBody() instanceof LogExpr && ((LogExpr) ruleC.getBody()).contains_cut()) {
                        have_been_cut = true;
                        if (AJPFLogger.ltFine(logname)) {
                            AJPFLogger.fine(logname, "Rule instantiated with " + current);
                        }
                    }
                } else {
                    current = unC;
                    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + rule + " is " + unC);
                    }
                }
            }
        }
    }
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
    processRuleIteratorForLinear();
    
    if (have_been_cut) {
        return;
    }
    
    if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
        have_been_cut = true;
        return;
    }
    
    processIlForLinear();
    processRlForLinear();
}

private void processRuleIteratorForLinear() {
    while (ruleIt != null && ruleIt.hasNext()) {
        if (ruleC != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
            have_been_cut = true;
            break;
        }
        
        Unifier ruleUn = ruleIt.next();
        current = ruleUn;
        
        if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
            AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", logical_term + " matches the head of a rule.");
        }
        
        return;
    }
}

private void processIlForLinear() {
    if (il != null) {
        while (il.hasNext()) {
            Unifier unC = (Unifier) un.clone();
            Tuple<PredicateTerm, String> t = il.next();
            
            if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Checking unification of " + logical_term + " and " + t);
            }
            
            PredicateTerm u = (PredicateTerm) t.getLeft();
            Unifiable h2 = logical_term.clone();
            
            if (h2 instanceof EBCompare<?>) {
                if (((EBCompare<PredicateTerm>) h2).unifieswith(u, unC, t.getRight())) {
                    current = unC;
                    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + t + " is " + unC);
                    }
                    return;
                }
            }
            
            if (h2.unifies(u, unC)) {
                current = unC;
                if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                    AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + t + " is " + unC);
                }
                return;
            }
        }
    }
}

private void processRlForLinear() {
    if (rl != null) {
        while (rl.hasNext() && !have_been_cut) {
            Unifier unC = (Unifier) un.clone();
            rule = rl.next();
            ruleC = rule.clone();
            Unifiable h = logical_term.clone();
            Set<String> newvarnames = varnames;
            newvarnames.addAll(unC.getVarNames());
            ruleC.standardise_apart(h, new Unifier(), newvarnames);
            
            if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Looking for a rule match for " + ruleC + " and " + h);
            }
            
            if (ruleC.unifies(h, unC)) {
                if (ruleC.getBody() != null) {
                    ruleIt = ruleC.getBody().logicalConsequence(eb, rb, unC, varnames, so);
                    get();
                    
                    if (current != null && ruleC.getBody() instanceof LogExpr && !((LogExpr) ruleC.getBody()).uncut()) {
                        have_been_cut = true;
                    }
                } else {
                    current = unC;
                    if (AJPFLogger.ltFine("ail.syntax.EvaluationAndRuleBaseIterator")) {
                        AJPFLogger.fine("ail.syntax.EvaluationAndRuleBaseIterator", "Unifier for " + logical_term + " and " + rule + " is " + unC);
                    }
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
}