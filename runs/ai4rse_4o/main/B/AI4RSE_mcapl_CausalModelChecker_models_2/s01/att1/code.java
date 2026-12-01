public boolean models(Model m, Formula formula) {
    CausalModel model = (CausalModel) m;

    if (isCached(model, formula)) {
        return getCachedResult(model, formula);
    }

    boolean result = evaluateFormula(model, formula);
    model.cacheFormula(result, formula);
    return result;
}

private boolean isCached(CausalModel model, Formula formula) {
    return (model.cache.contains(formula) || model.falsecache.contains(formula)) && model.intervention.isEmpty();
}

private boolean getCachedResult(CausalModel model, Formula formula) {
    return model.cache.contains(formula);
}

private boolean evaluateFormula(CausalModel model, Formula formula) {
    if (formula instanceof BooleanFormula) {
        return ((BooleanFormula) formula).getBoolean();
    } else if (formula instanceof FormulaString) {
        return evaluateFormulaString(model, (FormulaString) formula);
    } else if (formula instanceof Not) {
        return !models(model, formula.f1);
    } else if (formula instanceof Or) {
        return models(model, formula.f1) || models(model, formula.f2);
    } else if (formula instanceof And) {
        return models(model, formula.f1) && models(model, formula.f2);
    } else if (formula instanceof Impl) {
        return evaluateImpl(model, formula);
    } else if (formula instanceof I) {
        return evaluateIntention(model, formula);
    } else if (formula instanceof Affects) {
        return evaluateAffects(model, (Affects) formula);
    } else if (formula instanceof AffectsPos) {
        return evaluateAffectsPos(model, (AffectsPos) formula);
    } else if (formula instanceof AffectsNeg) {
        return evaluateAffectsNeg(model, (AffectsNeg) formula);
    } else if (formula instanceof Causes) {
        return evaluateCauses(model, (Causes) formula);
    } else if (formula instanceof PCauses) {
        return evaluatePCauses(model, (PCauses) formula);
    } else if (formula instanceof SCauses) {
        return evaluateSCauses(model, (SCauses) formula);
    } else if (formula instanceof Prevents) {
        return evaluatePrevents(model, formula);
    } else if (formula instanceof Explains) {
        return evaluateExplains(model, formula);
    } else if (formula instanceof Intervention) {
        return evaluateIntervention(model, (Intervention) formula);
    } else if (formula instanceof Gt) {
        return evaluateGt(model, (Gt) formula);
    } else if (formula instanceof Geq) {
        return evaluateGeq(model, (Geq) formula);
    } else if (formula instanceof K) {
        return _trueInEveryAlternative(model, formula.f1);
    } else if (formula instanceof Goal) {
        return evaluateGoal(model, (Goal) formula);
    } else if (formula instanceof Means) {
        return evaluateMeans(model, (Means) formula);
    } else if (formula instanceof Forall) {
        return evaluateForall(model, (Forall) formula);
    } else if (formula instanceof Exists) {
        return evaluateExists(model, (Exists) formula);
    } else if (formula instanceof Consequence) {
        return model.consequences.contains(formula.toString());
    }

    return false;
}

private boolean evaluateFormulaString(CausalModel model, FormulaString formula) {
    if (model.intervention.containsKey(formula)) {
        return model.intervention.get(formula);
    }
    if (model.world.containsKey(formula)) {
        return model.world.get(formula);
    }
    if (model.mechanisms.containsKey(formula.getString())) {
        return models(model, model.mechanisms.get(formula.getString()));
    }
    return false;
}

private boolean evaluateImpl(CausalModel model, Formula formula) {
    return !models(model, formula.f1) || models(model, formula.f2);
}

private boolean evaluateIntention(CausalModel model, Formula formula) {
    if (!model.intentions.isEmpty()) {
        return _intended(model.intentions.get(model.action.getString()), formula.f1);
    }
    return false;
}

private boolean evaluateAffects(CausalModel model, Affects formula) {
    if (model.affects.containsKey(((FormulaString) formula.f1).getString())) {
        return _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "+")
                || _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "-");
    }
    return false;
}

private boolean evaluateAffectsPos(CausalModel model, AffectsPos formula) {
    return _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "+");
}

private boolean evaluateAffectsNeg(CausalModel model, AffectsNeg formula) {
    return _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "-");
}

private boolean evaluateCauses(CausalModel model, Causes formula) {
    if (models(model, formula.f1) && models(model, formula.f2)) {
        if (formula.f1.equals(formula.f2)) {
            return true;
        }
        if (formula.f1.equals(new Not(formula.f2))) {
            return false;
        }
        if (!_allAreIndirectParents(model, formula.f1, formula.f2)) {
            return false;
        }
        Tuple<Boolean, ArrayList<Formula>> bw = _findWitness(model, formula);
        return bw.getLeft();
    }
    return false;
}

private boolean evaluatePCauses(CausalModel model, PCauses formula) {
    Tuple<Boolean, Formula> bc = _partialCause(model, formula);
    return bc.getLeft();
}

private boolean evaluateSCauses(CausalModel model, SCauses formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        return false;
    }

    ArrayList<Formula> conj = getConjunction(formula.f1);
    if (!hasPartialCause(model, conj, formula.f2)) {
        return false;
    }

    if (!models(model, new K(new Intervention(formula.f1, formula.f2)))) {
        return false;
    }

    return !hasSubCause(model, conj, formula.f2);
}

private ArrayList<Formula> getConjunction(Formula formula) {
    ArrayList<Formula> conj = new ArrayList<>();
    if (formula instanceof FormulaString) {
        conj.add(formula);
    } else {
        conj.addAll(formula.getAllLiteralsEvent());
    }
    return conj;
}

private boolean hasPartialCause(CausalModel model, ArrayList<Formula> conj, Formula f2) {
    for (Formula c : conj) {
        if (models(model, new PCauses(c, f2))) {
            return true;
        }
    }
    return false;
}

private boolean hasSubCause(CausalModel model, ArrayList<Formula> conj, Formula f2) {
    for (HashSet<Formula> s : model.powerset(conj)) {
        if (s.size() > 0 && s.size() < conj.size()) {
            Formula f = Formula.makeConjunction(s);
            if (model.models(new SCauses(f, f2))) {
                return true;
            }
        }
    }
    return false;
}

private boolean evaluatePrevents(CausalModel model, Formula formula) {
    ArrayList<Formula> prevented = getConjunction(formula.f1);
    for (Formula e : prevented) {
        Formula f = (e instanceof FormulaString) ? new Not(e) : e.f1;
        if (models(model, new Causes(formula.f1, f))) {
            return true;
        }
    }
    return false;
}

private boolean evaluateExplains(CausalModel model, Formula formula) {
    if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
        return false;
    }

    ArrayList<Formula> conj = getConjunction(formula.f1);
    if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty()) {
        return false;
    }

    return models(model, new Not(new K(formula.f1)));
}

private boolean evaluateIntervention(CausalModel model, Intervention formula) {
    ArrayList<Formula> i = getConjunction(formula.f1);
    model.setNewIntervention(i);
    boolean result = models(model, formula.f2);
    model.clearIntervention();
    return result;
}

private boolean evaluateGt(CausalModel model, Gt formula) {
    return evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) > evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
}

private boolean evaluateGeq(CausalModel model, Geq formula) {
    return evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) >= evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
}

private boolean evaluateGoal(CausalModel model, Goal formula) {
    boolean foundPos = false;
    for (String i : model.goals.get(model.action.getString())) {
        if (models(model, new AffectsNeg(new FormulaString(i), formula.f1))) {
            return false;
        }
        if (!foundPos && models(model, new AffectsPos(new FormulaString(i), formula.f1))) {
            foundPos = true;
        }
    }
    return foundPos;
}

private boolean evaluateMeans(CausalModel model, Means formula) {
    ArrayList<Formula> l = new ArrayList<>();
    l.add(model.action);
    l.addAll(model.getDirectConsequences());
    for (Formula i : l) {
        if (evaluateMeansCondition(model, formula, i)) {
            return true;
        }
    }
    return false;
}

private boolean evaluateMeansCondition(CausalModel model, Means formula, Formula i) {
    if (((FormulaString) formula.f1).getString().equals("Reading-1")) {
        return evaluateReading1(model, formula, i);
    } else if (((FormulaString) formula.f1).getString().equals("Reading-2")) {
        return models(model, new Affects(i, formula.f2));
    }
    return false;
}

private boolean evaluateReading1(CausalModel model, Means formula, Formula i) {
    if (model.goals.containsKey(model.action.getString())) {
        for (String g : model.goals.get(model.action.getString())) {
            if (models(model, new And(new Affects(i, formula.f2), new Causes(i, new FormulaString(g))))) {
                return true;
            }
        }
    }
    return false;
}

private boolean evaluateForall(CausalModel model, Forall formula) {
    Formula f = createForallFormula(model, formula);
    return models(model, f);
}

private Formula createForallFormula(CausalModel model, Forall formula) {
    Formula f = null;
    ArrayList<String> domain = getDomain(model, formula);
    for (String e : domain) {
        Formula s = substituteVariable(formula.f1, e, formula.f2);
        f = (f == null) ? s : new And(s, f);
    }
    return f;
}

private ArrayList<String> getDomain(CausalModel model, Forall formula) {
    if (!formula.retrictedtopatients() && !formula.retrictedtoevents()) {
        return new ArrayList<>(model.domainOfQuantification);
    } else if (formula.retrictedtopatients()) {
        return new ArrayList<>(model.patients);
    } else {
        ArrayList<String> events = new ArrayList<>();
        events.addAll(model.actions);
        events.addAll(model.background);
        events.addAll(model.consequences);
        return events;
    }
}

private boolean evaluateExists(CausalModel model, Exists formula) {
    Formula f = new Not(new Forall(formula.f1, new Not(formula.f2)));
    return models(model, f);
}