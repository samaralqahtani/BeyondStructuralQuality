public boolean models(Model m, Formula formula) {
    CausalModel model = (CausalModel) m;

    if (isFormulaCached(model, formula)) {
        return model.cache.contains(formula);
    }

    if (formula instanceof BooleanFormula) {
        return handleBooleanFormula(model, (BooleanFormula) formula);
    }

    if (formula instanceof FormulaString) {
        return handleFormulaString(model, (FormulaString) formula);
    }

    if (formula instanceof Not) {
        return handleNotFormula(model, (Not) formula);
    }

    if (formula instanceof Or) {
        return handleOrFormula(model, (Or) formula);
    }

    if (formula instanceof And) {
        return handleAndFormula(model, (And) formula);
    }

    if (formula instanceof Impl) {
        return handleImplFormula(model, (Impl) formula);
    }

    if (formula instanceof I) {
        return handleIFormula(model, (I) formula);
    }

    if (formula instanceof Affects) {
        return handleAffectsFormula(model, (Affects) formula);
    }

    if (formula instanceof AffectsPos) {
        return handleAffectsPosFormula(model, (AffectsPos) formula);
    }

    if (formula instanceof AffectsNeg) {
        return handleAffectsNegFormula(model, (AffectsNeg) formula);
    }

    if (formula instanceof Causes) {
        return handleCausesFormula(model, (Causes) formula);
    }

    if (formula instanceof PCauses) {
        return handlePCausesFormula(model, (PCauses) formula);
    }

    if (formula instanceof SCauses) {
        return handleSCausesFormula(model, (SCauses) formula);
    }

    if (formula instanceof Prevents) {
        return handlePreventsFormula(model, (Prevents) formula);
    }

    if (formula instanceof Explains) {
        return handleExplainsFormula(model, (Explains) formula);
    }

    if (formula instanceof Intervention) {
        return handleInterventionFormula(model, (Intervention) formula);
    }

    if (formula instanceof Gt) {
        return handleGtFormula(model, (Gt) formula);
    }

    if (formula instanceof Geq) {
        return handleGeqFormula(model, (Geq) formula);
    }

    if (formula instanceof K) {
        return handleKFormula(model, (K) formula);
    }

    if (formula instanceof Goal) {
        return handleGoalFormula(model, (Goal) formula);
    }

    if (formula instanceof Means) {
        return handleMeansFormula(model, (Means) formula);
    }

    if (formula instanceof Forall) {
        return handleForallFormula(model, (Forall) formula);
    }

    if (formula instanceof Exists) {
        return handleExistsFormula(model, (Exists) formula);
    }

    if (formula instanceof Consequence) {
        return handleConsequenceFormula(model, (Consequence) formula);
    }

    return false;
}

private boolean isFormulaCached(CausalModel model, Formula formula) {
    return (model.cache.contains(formula) && model.intervention.isEmpty()) ||
           (model.falsecache.contains(formula) && model.intervention.isEmpty());
}

private boolean handleBooleanFormula(CausalModel model, BooleanFormula formula) {
    boolean value = formula.getBoolean();
    model.cacheFormula(value, formula);
    return value;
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

private boolean handleNotFormula(CausalModel model, Not formula) {
    boolean result = !models(model, formula.f1);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleOrFormula(CausalModel model, Or formula) {
    boolean result = models(model, formula.f1) || models(model, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleAndFormula(CausalModel model, And formula) {
    boolean result = models(model, formula.f1) && models(model, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleImplFormula(CausalModel model, Impl formula) {
    boolean result = !models(model, formula.f1) || models(model, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleIFormula(CausalModel model, I formula) {
    if (!model.intentions.isEmpty()) {
        boolean result = _intended(model.intentions.get(model.action.getString()), formula.f1);
        model.cacheFormula(result, formula);
        return result;
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleAffectsFormula(CausalModel model, Affects formula) {
    if (model.affects.containsKey(((FormulaString) formula.f1).getString())) {
        boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "+") ||
                         _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "-");
        model.cacheFormula(result, formula);
        return result;
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleAffectsPosFormula(CausalModel model, AffectsPos formula) {
    boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "+");
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleAffectsNegFormula(CausalModel model, AffectsNeg formula) {
    boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, "-");
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleCausesFormula(CausalModel model, Causes formula) {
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
        Tuple<Boolean, ArrayList<Formula>> witness = _findWitness(model, (Causes) formula);
        boolean result = witness.getLeft();
        model.cacheFormula(result, formula);
        return result;
    }
    return false;
}

private boolean handlePCausesFormula(CausalModel model, PCauses formula) {
    Tuple<Boolean, Formula> partialCause = _partialCause(model, formula);
    boolean result = partialCause.getLeft();
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleSCausesFormula(CausalModel model, SCauses formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }
    ArrayList<Formula> conjunction = extractConjunction(formula.f1);
    if (!hasPartialCause(model, conjunction, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }
    if (!models(model, new K(new Intervention(formula.f1, formula.f2)))) {
        model.cacheFormula(false, formula);
        return false;
    }
    boolean result = !hasSubCause(model, conjunction, formula.f2);
    model.cacheFormula(result, formula);
    return result;
}

private ArrayList<Formula> extractConjunction(Formula formula) {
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

private boolean handlePreventsFormula(CausalModel model, Prevents formula) {
    ArrayList<Formula> prevented = extractConjunction(formula.f1);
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

private boolean handleExplainsFormula(CausalModel model, Explains formula) {
    if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }
    if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty()) {
        model.cacheFormula(false, formula);
        return false;
    }
    if (!models(model, new Not(new K(formula.f1)))) {
        model.cacheFormula(false, formula);
        return false;
    }
    model.cacheFormula(true, formula);
    return true;
}

private boolean handleInterventionFormula(CausalModel model, Intervention formula) {
    ArrayList<Formula> intervention = extractConjunction(formula.f1);
    model.setNewIntervention(intervention);
    boolean result = models(model, formula.f2);
    model.clearIntervention();
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleGtFormula(CausalModel model, Gt formula) {
    boolean result = evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) >
                     evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleGeqFormula(CausalModel model, Geq formula) {
    boolean result = evaluateTerm(model, ((TermFormula) formula.f1).getTerm()) >=
                     evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleKFormula(CausalModel model, K formula) {
    boolean result = _trueInEveryAlternative(model, formula.f1);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleGoalFormula(CausalModel model, Goal formula) {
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

private boolean handleMeansFormula(CausalModel model, Means formula) {
    ArrayList<Formula> candidates = new ArrayList<>();
    candidates.add(model.action);
    candidates.addAll(model.getDirectConsequences());
    for (Formula candidate : candidates) {
        if (isMeansSatisfied(model, formula, candidate)) {
            model.cacheFormula(true, formula);
            return true;
        }
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean isMeansSatisfied(CausalModel model, Means formula, Formula candidate) {
    if (formula.f1 instanceof FormulaString) {
        String f1String = ((FormulaString) formula.f1).getString();
        if (f1String.equals("Reading-1") && model.goals.containsKey(model.action.getString())) {
            for (String goal : model.goals.get(model.action.getString())) {
                if (models(model, new And(new Affects(candidate, formula.f2), new Causes(candidate, new FormulaString(goal))))) {
                    return true;
                }
            }
        } else if (f1String.equals("Reading-2") && models(model, new Affects(candidate, formula.f2))) {
            return true;
        }
    }
    return false;
}

private boolean handleForallFormula(CausalModel model, Forall formula) {
    Formula combinedFormula = combineQuantifiedFormulas(model, formula);
    boolean result = models(model, combinedFormula);
    model.cacheFormula(result, formula);
    return result;
}

private Formula combineQuantifiedFormulas(CausalModel model, Forall formula) {
    ArrayList<String> domain = getQuantificationDomain(model, formula);
    Formula combined = null;
    for (String element : domain) {
        Formula substituted = substituteVariable(formula.f1, element, formula.f2);
        combined = (combined == null) ? substituted : new And(substituted, combined);
    }
    return combined;
}

private ArrayList<String> getQuantificationDomain(CausalModel model, Forall formula) {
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

private boolean handleExistsFormula(CausalModel model, Exists formula) {
    Formula negatedForall = new Not(new Forall(formula.f1, new Not(formula.f2)));
    boolean result = models(model, negatedForall);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleConsequenceFormula(CausalModel model, Consequence formula) {
    boolean result = model.consequences.contains(formula.toString());
    model.cacheFormula(result, formula);
    return result;
}