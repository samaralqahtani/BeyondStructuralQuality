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
        return evaluateI(model, formula);
    } else if (formula instanceof Affects) {
        return evaluateAffects(model, formula, "+", "-");
    } else if (formula instanceof AffectsPos) {
        return evaluateAffects(model, formula, "+");
    } else if (formula instanceof AffectsNeg) {
        return evaluateAffects(model, formula, "-");
    } else if (formula instanceof Causes) {
        return evaluateCauses(model, (Causes) formula);
    } else if (formula instanceof PCauses) {
        return _partialCause(model, (PCauses) formula).getLeft();
    } else if (formula instanceof SCauses) {
        return evaluateSCauses(model, formula);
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

private boolean evaluateI(CausalModel model, Formula formula) {
    if (!model.intentions.isEmpty()) {
        return _intended(model.intentions.get(model.action.getString()), formula.f1);
    }
    return false;
}

private boolean evaluateAffects(CausalModel model, Formula formula, String... types) {
    if (model.affects.containsKey(((FormulaString) formula.f1).getString())) {
        for (String type : types) {
            if (_affects(model.affects.get(((FormulaString) formula.f1).getString()), formula.f2, type)) {
                return true;
            }
        }
    }
    return false;
}

private boolean evaluateCauses(CausalModel model, Causes formula) {
    if (models(model, formula.f1) && models(model, formula.f2)) {
        if (formula.f1.equals(formula.f2) || !formula.f1.equals(new Not(formula.f2)) && _allAreIndirectParents(model, formula.f1, formula.f2)) {
            return _findWitness(model, formula).getLeft();
        }
    }
    return false;
}

private boolean evaluateSCauses(CausalModel model, Formula formula) {
    if (!models(model, formula.f1) || !models(model, formula.f2)) {
        return false;
    }

    ArrayList<Formula> conj = formula.f1 instanceof FormulaString
            ? new ArrayList<>(List.of(formula.f1))
            : new ArrayList<>(formula.f1.getAllLiteralsEvent());

    boolean b_c = conj.stream().anyMatch(c -> models(model, new PCauses(c, formula.f2)));
    if (!b_c || !models(model, new K(new Intervention(formula.f1, formula.f2)))) {
        return false;
    }

    for (HashSet<Formula> s : model.powerset(conj)) {
        if (!s.isEmpty() && s.size() < conj.size() && model.models(new SCauses(Formula.makeConjunction(s), formula.f2))) {
            return false;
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

    if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty() || !models(model, new Not(new K(formula.f1)))) {
        return false;
    }
    return true;
}

private boolean evaluateIntervention(CausalModel model, Formula formula) {
    ArrayList<Formula> i = formula.f1 instanceof FormulaString
            ? new ArrayList<>(List.of(formula.f1))
            : new ArrayList<>(formula.f1.getAllLiteralsEvent());

    model.setNewIntervention(i);
    boolean result = models(model, formula.f2);
    model.clearIntervention();
    return result;
}

private boolean evaluateComparison(CausalModel model, Formula formula, String operator) {
    double left = evaluateTerm(model, ((TermFormula) formula.f1).getTerm());
    double right = evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
    return ">".equals(operator) ? left > right : left >= right;
}

private boolean evaluateGoal(CausalModel model, Formula formula) {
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

private boolean evaluateMeans(CausalModel model, Formula formula) {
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

private boolean evaluateMeansCondition(CausalModel model, Formula formula, Formula i) {
    if ("Reading-1".equals(((FormulaString) formula.f1).getString())) {
        if (model.goals.containsKey(model.action.getString())) {
            for (String g : model.goals.get(model.action.getString())) {
                if (models(model, new And(new Affects(i, formula.f2), new Causes(i, new FormulaString(g))))) {
                    return true;
                }
            }
        }
    } else if ("Reading-2".equals(((FormulaString) formula.f1).getString())) {
        if (models(model, new Affects(i, formula.f2))) {
            return true;
        }
    }
    return false;
}

private boolean evaluateForall(CausalModel model, Formula formula) {
    Formula f = null;
    List<String> domain = getDomain(model, formula);

    for (String e : domain) {
        Formula s = substituteVariable(formula.f1, e, formula.f2);
        f = f == null ? s : new And(s, f);
    }
    return models(model, f);
}

private List<String> getDomain(CausalModel model, Formula formula) {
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