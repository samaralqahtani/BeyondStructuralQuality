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
        return handleBinaryFormula(model, (Or) formula, true);
    }

    if (formula instanceof And) {
        return handleBinaryFormula(model, (And) formula, false);
    }

    if (formula instanceof Impl) {
        return handleImplFormula(model, (Impl) formula);
    }

    if (formula instanceof I) {
        return handleIntentionFormula(model, (I) formula);
    }

    if (formula instanceof Affects) {
        return handleAffectsFormula(model, (Affects) formula);
    }

    if (formula instanceof AffectsPos || formula instanceof AffectsNeg) {
        return handleAffectsPolarityFormula(model, formula);
    }

    if (formula instanceof Causes) {
        return handleCausesFormula(model, (Causes) formula);
    }

    if (formula instanceof PCauses) {
        return handlePartialCausesFormula(model, (PCauses) formula);
    }

    if (formula instanceof SCauses) {
        return handleSufficientCausesFormula(model, (SCauses) formula);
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

    if (formula instanceof Gt || formula instanceof Geq) {
        return handleComparisonFormula(model, formula);
    }

    if (formula instanceof K) {
        return handleKnowledgeFormula(model, (K) formula);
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

private boolean handleNotFormula(CausalModel model, Not formula) {
    boolean result = !models(model, formula.f1);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleBinaryFormula(CausalModel model, Formula formula, boolean isOr) {
    boolean result = isOr ? (models(model, formula.f1) || models(model, formula.f2))
                          : (models(model, formula.f1) && models(model, formula.f2));
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleImplFormula(CausalModel model, Impl formula) {
    if (!models(model, formula.f1) || models(model, formula.f2)) {
        model.cacheFormula(true, formula);
        return true;
    }
    model.cacheFormula(false, formula);
    return false;
}

private boolean handleIntentionFormula(CausalModel model, I formula) {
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

private boolean handleAffectsPolarityFormula(CausalModel model, Formula formula) {
    String polarity = formula instanceof AffectsPos ? "+" : "-";
    boolean result = _affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, polarity);
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleCausesFormula(CausalModel model, Causes formula) {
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
        Tuple<Boolean, ArrayList<Formula>> witness = _findWitness(model, formula);
        model.cacheFormula(witness.getLeft(), formula);
        return witness.getLeft();
    }
    return false;
}

private boolean handlePartialCausesFormula(CausalModel model, PCauses formula) {
    Tuple<Boolean, Formula> result = _partialCause(model, formula);
    model.cacheFormula(result.getLeft(), formula);
    return result.getLeft();
}

private boolean handleSufficientCausesFormula(CausalModel model, SCauses formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        model.cacheFormula(false, formula);
        return false;
    }

    ArrayList<Formula> conjunction = formula.f1 instanceof FormulaString
            ? new ArrayList<>(java.util.Collections.singletonList(formula.f1))
            : formula.f1.getAllLiteralsEvent();

    boolean hasPartialCause = conjunction.stream()
            .anyMatch(c -> models(model, new PCauses(c, formula.f2)));

    if (!hasPartialCause || !models(model, new K(new Intervention(formula.f1, formula.f2)))) {
        model.cacheFormula(false, formula);
        return false;
    }

    boolean found = model.powerset(conjunction).stream()
            .filter(s -> s.size() > 0 && s.size() < conjunction.size())
            .anyMatch(s -> models(model, new SCauses(Formula.makeConjunction(s), formula.f2)));

    model.cacheFormula(!found, formula);
    return !found;
}

private boolean handlePreventsFormula(CausalModel model, Prevents formula) {
    ArrayList<Formula> prevented = formula instanceof FormulaString
            ? new ArrayList<>(java.util.Collections.singletonList(formula))
            : formula.getAllLiteralsEvent();

    for (Formula e : prevented) {
        Formula f = e instanceof FormulaString ? new Not(e) : e.f1;
        if (models(model, new Causes(formula.f1, f))) {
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

    ArrayList<Formula> conjunction = formula.f1 instanceof FormulaString
            ? new ArrayList<>(java.util.Collections.singletonList(formula.f1))
            : formula.f1.getAllLiteralsEvent();

    if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty() ||
        !models(model, new Not(new K(formula.f1)))) {
        model.cacheFormula(false, formula);
        return false;
    }

    model.cacheFormula(true, formula);
    return true;
}

private boolean handleInterventionFormula(CausalModel model, Intervention formula) {
    ArrayList<Formula> intervention = formula.f1 instanceof FormulaString
            ? new ArrayList<>(java.util.Collections.singletonList(formula.f1))
            : formula.f1.getAllLiteralsEvent();

    model.setNewIntervention(intervention);
    boolean result = models(model, formula.f2);
    model.clearIntervention();
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleComparisonFormula(CausalModel model, Formula formula) {
    TermFormula termFormula1 = (TermFormula) formula.f1;
    TermFormula termFormula2 = (TermFormula) formula.f2;

    double value1 = evaluateTerm(model, termFormula1.getTerm());
    double value2 = evaluateTerm(model, termFormula2.getTerm());

    boolean result = formula instanceof Gt ? value1 > value2 : value1 >= value2;
    model.cacheFormula(result, formula);
    return result;
}

private boolean handleKnowledgeFormula(CausalModel model, K formula) {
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
        if (isMeansFormulaValid(model, formula, candidate)) {
            model.cacheFormula(true, formula);
            return true;
        }
    }

    model.cacheFormula(false, formula);
    return false;
}

private boolean isMeansFormulaValid(CausalModel model, Means formula, Formula candidate) {
    String formulaString = ((FormulaString) formula.f1).getString();

    if ("Reading-1".equals(formulaString) && model.goals.containsKey(model.action.getString())) {
        for (String goal : model.goals.get(model.action.getString())) {
            if (models(model, new And(new Affects(candidate, formula.f2), new Causes(candidate, new FormulaString(goal))))) {
                return true;
            }
        }
    }

    if ("Reading-2".equals(formulaString) && models(model, new Affects(candidate, formula.f2))) {
        return true;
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
    Formula combinedFormula = null;

    for (String element : domain) {
        Formula substituted = substituteVariable(formula.f1, element, formula.f2);
        combinedFormula = combinedFormula == null ? substituted : new And(substituted, combinedFormula);
    }

    return combinedFormula;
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