public boolean models(Model m, Formula formula) {
    CausalModel model = (CausalModel) m;
    
    // Check cache first
    if (shouldCheckCache(model, formula)) {
        return checkCache(model, formula);
    }
    
    // Handle different formula types
    if (formula instanceof BooleanFormula) {
        return handleBooleanFormula(model, formula);
    }
    
    if (formula instanceof FormulaString) {
        return handleFormulaString(model, formula);
    }
    
    if (formula instanceof Not) {
        return handleNot(model, formula);
    }
    
    if (formula instanceof Or) {
        return handleOr(model, formula);
    }
    
    if (formula instanceof And) {
        return handleAnd(model, formula);
    }
    
    if (formula instanceof Impl) {
        return handleImpl(model, formula);
    }
    
    if (formula instanceof I) {
        return handleIntention(model, formula);
    }
    
    if (formula instanceof Affects) {
        return handleAffects(model, formula);
    }
    
    if (formula instanceof AffectsPos) {
        return handleAffectsPos(model, formula);
    }
    
    if (formula instanceof AffectsNeg) {
        return handleAffectsNeg(model, formula);
    }
    
    if (formula instanceof Causes) {
        return handleCauses(model, formula);
    }
    
    if (formula instanceof PCauses) {
        return handlePCauses(model, formula);
    }
    
    if (formula instanceof SCauses) {
        return handleSCauses(model, formula);
    }
    
    if (formula instanceof Prevents) {
        return handlePrevents(model, formula);
    }
    
    if (formula instanceof Explains) {
        return handleExplains(model, formula);
    }
    
    if (formula instanceof Intervention) {
        return handleIntervention(model, formula);
    }
    
    if (formula instanceof Gt) {
        return handleGreaterThan(model, formula);
    }
    
    if (formula instanceof Geq) {
        return handleGreaterEqual(model, formula);
    }
    
    if (formula instanceof K) {
        return handleKnowledge(model, formula);
    }
    
    if (formula instanceof Goal) {
        return handleGoal(model, formula);
    }
    
    if (formula instanceof Means) {
        return handleMeans(model, formula);
    }
    
    if (formula instanceof Forall) {
        return handleForAll(model, formula);
    }
    
    if (formula instanceof Exists) {
        return handleExists(model, formula);
    }
    
    if (formula instanceof Consequence) {
        return handleConsequence(model, formula);
    }
    
    model.cacheFormula(false, formula);
    return false;
}

private boolean shouldCheckCache(CausalModel model, Formula formula) {
    return (model.cache.contains(formula) || model.falsecache.contains(formula)) 
           && model.intervention.isEmpty();
}

private boolean checkCache(CausalModel model, Formula formula) {
    if (model.cache.contains(formula)) {
        return true;
    } else if (model.falsecache.contains(formula)) {
        return false;
    }
    return false;
}

private boolean handleBooleanFormula(CausalModel model, Formula formula) {
    boolean b = ((BooleanFormula) formula).getBoolean();
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleFormulaString(CausalModel model, Formula formula) {
    FormulaString fs = (FormulaString) formula;
    
    if (model.intervention.containsKey(formula)) {
        return model.intervention.get(formula);
    }
    
    if (model.world.containsKey(formula)) {
        return model.world.get(formula);
    }
    
    if (model.mechanisms.containsKey(fs.getString())) {
        boolean b = models(model, model.mechanisms.get(fs.getString()));
        model.cacheFormula(b, formula);
        return b;
    }
    
    return false;
}

private boolean handleNot(CausalModel model, Formula formula) {
    boolean b = !models(model, formula.f1);
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleOr(CausalModel model, Formula formula) {
    boolean b = (models(model, formula.f1) || models(model, formula.f2));
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleAnd(CausalModel model, Formula formula) {
    boolean b = (models(model, formula.f1) && models(model, formula.f2));
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleImpl(CausalModel model, Formula formula) {
    if (!models(model, formula.f1)) {
        model.cacheFormula(true, formula);
        return true;
    } else if (models(model, formula.f2)) {
        model.cacheFormula(true, formula);
        return true;
    } else {
        model.cacheFormula(false, formula);
        return false;
    }
}

private boolean handleIntention(CausalModel model, Formula formula) {
    if (!model.intentions.isEmpty()) {
        boolean b = _intended(model.intentions.get(model.action.getString()), formula.f1);
        model.cacheFormula(b, formula);
        return b;
    } else {
        model.cacheFormula(false, formula);
        return false;
    }
}

private boolean handleAffects(CausalModel model, Formula formula) {
    FormulaString fs = (FormulaString) formula.f1;
    if (model.affects.containsKey(fs.getString())) {
        boolean b = _affects(model.affects.get(fs.getString()), formula.f2, "+") 
                   || _affects(model.affects.get(fs.getString()), formula.f2, "-");
        model.cacheFormula(b, formula);
        return b;
    } else {
        model.cacheFormula(false, formula);
        return false;
    }
}

private boolean handleAffectsPos(CausalModel model, Formula formula) {
    FormulaString fs = (FormulaString) formula.f1;
    boolean b = _affects(model.affects.get(fs.getString()), formula.f2, "+");
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleAffectsNeg(CausalModel model, Formula formula) {
    FormulaString fs = (FormulaString) formula.f1;
    boolean b = _affects(model.affects.get(fs.getString()), formula.f2, "-");
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleCauses(CausalModel model, Formula formula) {
    if (models(model, formula.f1) && models(model, formula.f2)) {
        if (formula.f1.equals(formula.f2)) {
            model.cacheFormula(true, formula);
            return true;
        }
        if (formula.f1.equals(new Not(formula.f2))) {
            model.cacheFormula(false, formula);
            return false;
        }
        if (!_allAreIndirectParents(model, formula.f1, formula.f2)) {
            model.cacheFormula(false, formula);
            return false;
        }

        Tuple<Boolean, ArrayList<Formula>> bw = _findWitness(model, (Causes) formula);
        if (bw.getLeft()) {
            model.cacheFormula(true, formula);
            return true;
        }
        model.cacheFormula(false, formula);
        return false;
    }
    
    model.cacheFormula(false, formula);
    return false;
}

private boolean handlePCauses(CausalModel model, Formula formula) {
    Tuple<Boolean, Formula> bc = _partialCause(model, (PCauses) formula);
    boolean b = bc.getLeft();
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleSCauses(CausalModel model, Formula formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }

    ArrayList<Formula> conj = new ArrayList<>();
    if (formula.f1 instanceof FormulaString) {
        conj.add(formula.f1);
    } else {
        conj.addAll(formula.f1.getAllLiteralsEvent());
    }

    boolean b_c = false;
    for (Formula c : conj) {
        if (models(model, new PCauses(c, formula.f2))) {
            b_c = true;
            break;
        }
    }

    if (!b_c) {
        model.cacheFormula(false, formula);
        return false;
    }

    if (!models(model, new K(new Intervention(formula.f1, formula.f2)))) {
        model.cacheFormula(false, formula);
        return false;
    }

    boolean found = false;
    for (HashSet<Formula> s : model.powerset(conj)) {
        if (s.size() > 0 && s.size() < conj.size()) {
            Formula f = Formula.makeConjunction(s);
            if (models(model, new SCauses(f, formula.f2))) {
                found = true;
                break;
            }
        }
    }

    if (!found) {
        model.cacheFormula(true, formula);
        return true;
    }
    return false;
}

private boolean handlePrevents(CausalModel model, Formula formula) {
    ArrayList<Formula> prevented = new ArrayList<>();
    if (formula instanceof FormulaString) {
        prevented.add(formula);
    } else {
        prevented.addAll(formula.getAllLiteralsEvent());
    }

    for (Formula e : prevented) {
        Formula f;
        if (e instanceof FormulaString) {
            f = new Not(e);
        } else {
            f = e.f1;
        }

        if (models(model, new Causes(formula.f1, f))) {
            model.cacheFormula(true, formula);
            return true;
        }
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleExplains(CausalModel model, Formula formula) {
    if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }

    ArrayList<Formula> conj = new ArrayList<>();
    if (formula.f1 instanceof FormulaString) {
        conj.add(formula.f1);
    } else {
        conj.addAll(formula.f1.getAllLiteralsEvent());
    }

    if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).size() == 0) {
        model.cacheFormula(false, formula);
        return false;
    }

    if (!(models(model, new Not(new K(formula.f1))))) {
        model.cacheFormula(false, formula);
        return false;
    }
    model.cacheFormula(true, formula);
    return true;
}

private boolean handleIntervention(CausalModel model, Formula formula) {
    ArrayList<Formula> i = new ArrayList<>();
    if (formula.f1 instanceof FormulaString) {
        i.add(formula.f1);
    } else {
        i.addAll(formula.f1.getAllLiteralsEvent());
    }
    model.setNewIntervention(i);
    boolean b = models(model, formula.f2);
    model.clearIntervention();
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleGreaterThan(CausalModel model, Formula formula) {
    boolean b = evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) 
               > evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleGreaterEqual(CausalModel model, Formula formula) {
    boolean result = evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) 
                    >= evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleKnowledge(CausalModel model, Formula formula) {
    boolean b = _trueInEveryAlternative(model, formula.f1);
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleGoal(CausalModel model, Formula formula) {
    boolean foundPos = false;
    for (String i : model.goals.get(model.action.getString())) {
        if (models(model, new AffectsNeg(new FormulaString(i), formula.f1))) {
            model.cacheFormula(false, formula);
            return false;
        }

        if (!foundPos && models(model, new AffectsPos(new FormulaString(i), formula.f1))) {
            model.cacheFormula(true, formula);
            foundPos = true;
        }
    }
    return foundPos;
}

private boolean handleMeans(CausalModel model, Formula formula) {
    ArrayList<Formula> l = new ArrayList<>();
    l.add(model.action);
    l.addAll(model.getDirectConsequences());
    for (Formula i : l) {
        if (((FormulaString) formula.f1).getString().equals("Reading-1")) {
            if (model.goals.containsKey(model.action.getString())) {
                for (String g : model.goals.get(model.action.getString())) {
                    if (models(model, new And(new Affects(i, formula.f2), new Causes(i, new FormulaString(g))))) {
                        model.cacheFormula(true, formula);
                        return true;
                    }
                }
            }
        }

        if (((FormulaString) formula.f1).getString().equals("Reading-2")) {
            if (models(model, new Affects(i, formula.f2))) {
                model.cacheFormula(true, formula);
                return true;
            }
        }
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleForAll(CausalModel model, Formula formula) {
    Formula f = null;
    if (!formula.retrictedtopatients() && !formula.retrictedtoevents()) {
        for (String e : model.domainOfQuantification) {
            Formula s = substituteVariable(formula.f1, e, formula.f2);
            if (f == null) {
                f = s;
            } else {
                f = new And(s, f);
            }
        }
    } else if (formula.retrictedtopatients()) {
        for (String e : model.patients) {
            Formula s = substituteVariable(formula.f1, e, formula.f2);
            if (f == null) {
                f = s;
            } else {
                f = new And(s, f);
            }
        }
    } else {
        ArrayList<String> events = new ArrayList<>();
        events.addAll(model.actions);
        events.addAll(model.background);
        events.addAll(model.consequences);
        for (String e : events) {
            Formula s = substituteVariable(formula.f1, e, formula.f2);
            if (f == null) {
                f = s;
            } else {
                f = new And(s, f);
            }
        }
    }
    boolean result = models(model, f);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleExists(CausalModel model, Formula formula) {
    Formula f = new Not(new Forall(formula.f1, new Not(formula.f2)));
    boolean b = models(model, f);
    model.cacheFormula(b, formula);
    return b;
}

private boolean handleConsequence(CausalModel model, Formula formula) {
    boolean b = model.consequences.contains(formula.toString());
    model.cacheFormula(b, formula);
    return b;
}