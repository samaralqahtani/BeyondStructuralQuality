public boolean models(Model m, Formula formula) {
    CausalModel model = (CausalModel) m;

    if (isCached(model, formula)) {
        return model.cache.contains(formula);
    }

    if (formula instanceof BooleanFormula) {
        return handleBooleanFormula(model, (BooleanFormula) formula);
    }

    if (formula instanceof FormulaString) {
        return handleFormulaString(model, (FormulaString) formula);
    }

    if (formula instanceof Not) {
        return handleNot(model, (Not) formula);
    }

    if (formula instanceof Or) {
        return handleOr(model, (Or) formula);
    }

    if (formula instanceof And) {
        return handleAnd(model, (And) formula);
    }

    if (formula instanceof Impl) {
        return handleImpl(model, (Impl) formula);
    }

    if (formula instanceof I) {
        return handleI(model, (I) formula);
    }

    if (formula instanceof Affects) {
        return handleAffects(model, (Affects) formula);
    }

    if (formula instanceof AffectsPos) {
        return handleAffectsPos(model, (AffectsPos) formula);
    }

    if (formula instanceof AffectsNeg) {
        return handleAffectsNeg(model, (AffectsNeg) formula);
    }

    if (formula instanceof Causes) {
        return handleCauses(model, (Causes) formula);
    }

    if (formula instanceof PCauses) {
        return handlePCauses(model, (PCauses) formula);
    }

    if (formula instanceof SCauses) {
        return handleSCauses(model, (SCauses) formula);
    }

    if (formula instanceof Prevents) {
        return handlePrevents(model, (Prevents) formula);
    }

    if (formula instanceof Explains) {
        return handleExplains(model, (Explains) formula);
    }

    if (formula instanceof Intervention) {
        return handleIntervention(model, (Intervention) formula);
    }

    if (formula instanceof Gt) {
        return handleGt(model, (Gt) formula);
    }

    if (formula instanceof Geq) {
        return handleGeq(model, (Geq) formula);
    }

    if (formula instanceof K) {
        return handleK(model, (K) formula);
    }

    if (formula instanceof Goal) {
        return handleGoal(model, (Goal) formula);
    }

    if (formula instanceof Means) {
        return handleMeans(model, (Means) formula);
    }

    if (formula instanceof Forall) {
        return handleForall(model, (Forall) formula);
    }

    if (formula instanceof Exists) {
        return handleExists(model, (Exists) formula);
    }

    if (formula instanceof Consequence) {
        return handleConsequence(model, (Consequence) formula);
    }

    return false;
}

private boolean isCached(CausalModel model, Formula formula) {
    return (model.cache.contains(formula) && model.intervention.isEmpty()) ||
           (model.falsecache.contains(formula) && model.intervention.isEmpty());
}

private boolean handleBooleanFormula(CausalModel model, BooleanFormula formula) {
    boolean result = formula.getBoolean();
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleFormulaString(CausalModel model, FormulaString formula) {
    if (model.intervention.containsKey(formula)) {
        return model.intervention.get(formula);
    }
    if (model.world.containsKey(formula)) {
        return model.world.get(formula);
    }
    if (model.mechanisms.containsKey(formula.getString())) {
        boolean result = models(model, model.mechanisms.get(formula.getString()));
        model.cacheFormula(result, formula);
        return result;
    }
    return false;
}

private boolean handleNot(CausalModel model, Not formula) {
    boolean result = !models(model, formula.f1);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleOr(CausalModel model, Or formula) {
    boolean result = models(model, formula.f1) || models(model, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleAnd(CausalModel model, And formula) {
    boolean result = models(model, formula.f1) && models(model, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleImpl(CausalModel model, Impl formula) {
    boolean result = !models(model, formula.f1) || models(model, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleI(CausalModel model, I formula) {
    if (!model.intentions.isEmpty()) {
        boolean result = _intended(model.intentions.get(model.action.getString()), formula.f1);
        model.cacheFormula(result, formula);
        return result;
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleAffects(CausalModel model, Affects formula) {
    if (model.affects.containsKey(((FormulaString) formula.f1).getString())) {
        boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "+") ||
                         _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "-");
        model.cacheFormula(result, formula);
        return result;
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleAffectsPos(CausalModel model, AffectsPos formula) {
    boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "+");
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleAffectsNeg(CausalModel model, AffectsNeg formula) {
    boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "-");
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleCauses(CausalModel model, Causes formula) {
    if (models(model, formula.f1) && models(model, formula.f2)) {
        if (formula.f1.equals(formula.f2) || formula.f1.equals(new Not(formula.f2))) {
            boolean result = formula.f1.equals(formula.f2);
            model.cacheFormula(result, formula);
            return result;
        }
        if (!_allAreIndirectParents(model, formula.f1, formula.f2)) {
            model.cacheFormula(false, formula);
            return false;
        }
        Tuple<Boolean, ArrayList<Formula>> witness = _findWitness(model, (Causes) formula);
        model.cacheFormula(witness.getLeft(), formula);
        return witness.getLeft();
    }
    return false;
}

private boolean handlePCauses(CausalModel model, PCauses formula) {
    Tuple<Boolean, Formula> partialCause = _partialCause(model, formula);
    boolean result = partialCause.getLeft();
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleSCauses(CausalModel model, SCauses formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }

    ArrayList<Formula> conjunction = getConjunction(formula.f1);
    if (!hasPartialCause(model, conjunction, formula.f2) ||
        !models(model, new K(new Intervention(formula.f1, formula.f2))) ||
        hasSubCause(model, conjunction, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }

    model.cacheFormula(true, formula);
    return true;
}

private ArrayList<Formula> getConjunction(Formula formula) {
    ArrayList<Formula> conjunction = new ArrayList<>();
    if (formula instanceof FormulaString) {
        conjunction.add(formula);
    } else {
        conjunction.addAll(formula.getAllLiteralsEvent());
    }
    return conjunction;
}

private boolean hasPartialCause(CausalModel model, ArrayList<Formula> conjunction, Formula f2) {
    for (Formula c : conjunction) {
        if (models(model, new PCauses(c, f2))) {
            return true;
        }
    }
    return false;
}

private boolean hasSubCause(CausalModel model, ArrayList<Formula> conjunction, Formula f2) {
    for (HashSet<Formula> subset : model.powerset(conjunction)) {
        if (subset.size() > 0 && subset.size() < conjunction.size()) {
            Formula subFormula = Formula.makeConjunction(subset);
            if (model.models(new SCauses(subFormula, f2))) {
                return true;
            }
        }
    }
    return false;
}

private boolean handlePrevents(CausalModel model, Prevents formula) {
    ArrayList<Formula> prevented = getConjunction(formula.f1);
    for (Formula e : prevented) {
        Formula negated = (e instanceof FormulaString) ? new Not(e) : e.f1;
        if (models(model, new Causes(formula.f1, negated))) {
            model.cacheFormula(true, formula);
            return true;
        }
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleExplains(CausalModel model, Explains formula) {
    if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2) ||
        model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty() ||
        models(model, new Not(new K(formula.f1)))) {
        model.cacheFormula(false, formula);
        return false;
    }
    model.cacheFormula(true, formula);
    return true;
}

private boolean handleIntervention(CausalModel model, Intervention formula) {
    ArrayList<Formula> intervention = getConjunction(formula.f1);
    model.setNewIntervention(intervention);
    boolean result = models(model, formula.f2);
    model.clearIntervention();
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleGt(CausalModel model, Gt formula) {
    boolean result = evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) >
                     evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleGeq(CausalModel model, Geq formula) {
    boolean result = evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) >=
                     evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleK(CausalModel model, K formula) {
    boolean result = _trueInEveryAlternative(model, formula.f1);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleGoal(CausalModel model, Goal formula) {
    boolean foundPositive = false;
    for (String goal : model.goals.get(model.action.getString())) {
        if (models(model, new AffectsNeg(new FormulaString(goal), formula.f1))) {
            model.cacheFormula(false, formula);
            return false;
        }
        if (!foundPositive && models(model, new AffectsPos(new FormulaString(goal), formula.f1))) {
            foundPositive = true;
        }
    }
    return foundPositive;
}

private boolean handleMeans(CausalModel model, Means formula) {
    ArrayList<Formula> consequences = new ArrayList<>();
    consequences.add(model.action);
    consequences.addAll(model.getDirectConsequences());

    for (Formula consequence : consequences) {
        if (isMeansSatisfied(model, formula, consequence)) {
            model.cacheFormula(true, formula);
            return true;
        }
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean isMeansSatisfied(CausalModel model, Means formula, Formula consequence) {
    String formulaString = ((FormulaString) formula.f1).getString();
    if ("Reading-1".equals(formulaString)) {
        return model.goals.containsKey(model.action.getString()) &&
               model.goals.get(model.action.getString()).stream().anyMatch(goal ->
                   models(model, new And(new Affects(consequence, formula.f2), new Causes(consequence, new FormulaString(goal)))));
    }
    if ("Reading-2".equals(formulaString)) {
        return models(model, new Affects(consequence, formula.f2));
    }
    return false;
}

private boolean handleForall(CausalModel model, Forall formula) {
    Formula combinedFormula = combineForall(model, formula);
    boolean result = models(model, combinedFormula);
    model.cacheFormula(result, formula);
    return result;
}

private Formula combineForall(CausalModel model, Forall formula) {
    ArrayList<String> domain = getDomainForForall(model, formula);
    Formula combined = null;
    for (String element : domain) {
        Formula substituted = substituteVariable(formula.f1, element, formula.f2);
        combined = (combined == null) ? substituted : new And(substituted, combined);
    }
    return combined;
}

private ArrayList<String> getDomainForForall(CausalModel model, Forall formula) {
    if (!formula.retrictedtopatients() && !formula.retrictedtoevents()) {
        return new ArrayList<>(model.domainOfQuantification);
    }
    if (formula.retrictedtopatients()) {
        return new ArrayList<>(model.patients);
    }
    ArrayList<String> events = new ArrayList<>();
    events.addAll(model.actions);
    events.addAll(model.background);
    events.addAll(model.consequences);
    return events;
}

private boolean handleExists(CausalModel model, Exists formula) {
    Formula negatedForall = new Not(new Forall(formula.f1, new Not(formula.f2)));
    boolean result = models(model, negatedForall);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleConsequence(CausalModel model, Consequence formula) {
    boolean result = model.consequences.contains(formula.toString());
    model.cacheFormula(result, formula);
    return result;
}