public boolean models(Model m, Formula formula) {
    CausalModel model = (CausalModel) m;

    if (isCached(model, formula)) {
        return model.cache.contains(formula);
    }

    boolean result = evaluateFormula(model, formula);
    model.cacheFormula(result, formula);
    return result;
}

private boolean isCached(CausalModel model, Formula formula) {
    return model.intervention.isEmpty() && (model.cache.contains(formula) || model.falsecache.contains(formula));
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
        return evaluateAffects(model, formula, "+", "-");
    } else if (formula instanceof AffectsPos) {
        return evaluateAffects(model, formula, "+");
    } else if (formula instanceof AffectsNeg) {
        return evaluateAffects(model, formula, "-");
    } else if (formula instanceof Causes) {
        return evaluateCauses(model, (Causes) formula);
    } else if (formula instanceof PCauses) {
        return evaluatePartialCauses(model, (PCauses) formula);
    } else if (formula instanceof SCauses) {
        return evaluateStrongCauses(model, formula);
    } else if (formula instanceof Prevents) {
        return evaluatePrevents(model, formula);
    } else if (formula instanceof Explains) {
        return evaluateExplains(model, formula);
    } else if (formula instanceof Intervention) {
        return evaluateIntervention(model, formula);
    } else if (formula instanceof Gt) {
        return evaluateComparison(model, formula, ">");
    } else if (formula instanceof Geq) {
        return evaluateComparison(model, formula, ">=");
    } else if (formula instanceof K) {
        return _trueInEveryAlternative(model, formula.f1);
    } else if (formula instanceof Goal) {
        return evaluateGoal(model, formula);
    } else if (formula instanceof Means) {
        return evaluateMeans(model, formula);
    } else if (formula instanceof Forall) {
        return evaluateForall(model, formula);
    } else if (formula instanceof Exists) {
        return models(model, new Not(new Forall(formula.f1, new Not(formula.f2))));
    } else if (formula instanceof Consequence) {
        return model.consequences.contains(formula.toString());
    }

    return false;
}

private boolean evaluateFormulaString(CausalModel model, FormulaString formula) {
    if (model.intervention.containsKey(formula)) {
        return model.intervention.get(formula);
    } else if (model.world.containsKey(formula)) {
        return model.world.get(formula);
    } else if (model.mechanisms.containsKey(formula.getString())) {
        return models(model, model.mechanisms.get(formula.getString()));
    }
    return false;
}

private boolean evaluateImpl(CausalModel model, Formula formula) {
    if (!models(model, formula.f1) || models(model, formula.f2)) {
        return true;
    }
    return false;
}

private boolean evaluateIntention(CausalModel model, Formula formula) {
    if (!model.intentions.isEmpty()) {
        return _intended(model.intentions.get(model.action.getString()), formula.f1);
    }
    return false;
}

private boolean evaluateAffects(CausalModel model, Formula formula, String... types) {
    String key = ((FormulaString) formula.f1).getString();
    if (model.affects.containsKey(key)) {
        for (String type : types) {
            if (_affects(model.affects.get(key), formula.f2, type)) {
                return true;
            }
        }
    }
    return false;
}

private boolean evaluateCauses(CausalModel model, Causes formula) {
    if (models(model, formula.f1) && models(model, formula.f2)) {
        if (formula.f1.equals(formula.f2) || formula.f1.equals(new Not(formula.f2))) {
            return formula.f1.equals(formula.f2);
        }
        if (!_allAreIndirectParents(model, formula.f1, formula.f2)) {
            return false;
        }
        return _findWitness(model, formula).getLeft();
    }
    return false;
}

private boolean evaluatePartialCauses(CausalModel model, PCauses formula) {
    return _partialCause(model, formula).getLeft();
}

private boolean evaluateStrongCauses(CausalModel model, Formula formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        return false;
    }

    ArrayList<Formula> conj = formula.f1 instanceof FormulaString
            ? new ArrayList<>(List.of(formula.f1))
            : new ArrayList<>(formula.f1.getAllLiteralsEvent());

    boolean hasPartialCause = conj.stream().anyMatch(c -> models(model, new PCauses(c, formula.f2)));
    if (!hasPartialCause || !models(model, new K(new Intervention(formula.f1, formula.f2)))) {
        return false;
    }

    for (HashSet<Formula> subset : model.powerset(conj)) {
        if (!subset.isEmpty() && subset.size() < conj.size()) {
            Formula conjunction = Formula.makeConjunction(subset);
            if (model.models(new SCauses(conjunction, formula.f2))) {
                return false;
            }
        }
    }
    return true;
}

private boolean evaluatePrevents(CausalModel model, Formula formula) {
    ArrayList<Formula> prevented = formula instanceof FormulaString
            ? new ArrayList<>(List.of(formula))
            : new ArrayList<>(formula.getAllLiteralsEvent());

    for (Formula e : prevented) {
        Formula f = e instanceof FormulaString ? new Not(e) : e.f1;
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

    ArrayList<Formula> conj = formula.f1 instanceof FormulaString
            ? new ArrayList<>(List.of(formula.f1))
            : new ArrayList<>(formula.f1.getAllLiteralsEvent());

    if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty() ||
            !models(model, new Not(new K(formula.f1)))) {
        return false;
    }
    return true;
}

private boolean evaluateIntervention(CausalModel model, Formula formula) {
    ArrayList<Formula> intervention = formula.f1 instanceof FormulaString
            ? new ArrayList<>(List.of(formula.f1))
            : new ArrayList<>(formula.f1.getAllLiteralsEvent());

    model.setNewIntervention(intervention);
    boolean result = models(model, formula.f2);
    model.clearIntervention();
    return result;
}

private boolean evaluateComparison(CausalModel model, Formula formula, String operator) {
    double left = evaluateTerm(model, ((TermFormula) formula.f1).getTerm());
    double right = evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    return operator.equals(">") ? left > right : left >= right;
}

private boolean evaluateGoal(CausalModel model, Formula formula) {
    boolean foundPositive = false;
    for (String goal : model.goals.get(model.action.getString())) {
        if (models(model, new AffectsNeg(new FormulaString(goal), formula.f1))) {
            return false;
        }
        if (!foundPositive && models(model, new AffectsPos(new FormulaString(goal), formula.f1))) {
            foundPositive = true;
        }
    }
    return foundPositive;
}

private boolean evaluateMeans(CausalModel model, Formula formula) {
    ArrayList<Formula> consequences = new ArrayList<>(List.of(model.action));
    consequences.addAll(model.getDirectConsequences());

    for (Formula consequence : consequences) {
        if (evaluateMeansForReading(model, formula, consequence)) {
            return true;
        }
    }
    return false;
}

private boolean evaluateMeansForReading(CausalModel model, Formula formula, Formula consequence) {
    String reading = ((FormulaString) formula.f1).getString();
    if ("Reading-1".equals(reading)) {
        return evaluateReading1(model, formula, consequence);
    } else if ("Reading-2".equals(reading)) {
        return models(model, new Affects(consequence, formula.f2));
    }
    return false;
}

private boolean evaluateReading1(CausalModel model, Formula formula, Formula consequence) {
    if (model.goals.containsKey(model.action.getString())) {
        for (String goal : model.goals.get(model.action.getString())) {
            if (models(model, new And(new Affects(consequence, formula.f2), new Causes(consequence, new FormulaString(goal))))) {
                return true;
            }
        }
    }
    return false;
}

private boolean evaluateForall(CausalModel model, Formula formula) {
    Formula conjunction = null;
    List<String> domain = getDomainOfQuantification(model, formula);

    for (String element : domain) {
        Formula substituted = substituteVariable(formula.f1, element, formula.f2);
        conjunction = conjunction == null ? substituted : new And(substituted, conjunction);
    }
    return models(model, conjunction);
}

private List<String> getDomainOfQuantification(CausalModel model, Formula formula) {
    if (!formula.retrictedtopatients() && !formula.retrictedtoevents()) {
        return model.domainOfQuantification;
    } else if (formula.retrictedtopatients()) {
        return model.patients;
    } else {
        List<String> events = new ArrayList<>();
        events.addAll(model.actions);
        events.addAll(model.background);
        events.addAll(model.consequences);
        return events;
    }
}