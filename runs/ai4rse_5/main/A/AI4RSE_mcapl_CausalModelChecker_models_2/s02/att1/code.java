public boolean models(Model m, Formula formula) {
	CausalModel model = (CausalModel) m;

	Boolean cached = getCachedResult(model, formula);
	if (cached != null) {
		return cached;
	}

	if (formula instanceof BooleanFormula) {
		return cache(model, formula, ((BooleanFormula) formula).getBoolean());
	}
	if (formula instanceof FormulaString) {
		return modelsFormulaString(model, (FormulaString) formula);
	}
	if (formula instanceof Not) {
		return cache(model, formula, !models(model, formula.f1));
	}
	if (formula instanceof Or) {
		return cache(model, formula,
				models(model, formula.f1) || models(model, formula.f2));
	}
	if (formula instanceof And) {
		return cache(model, formula,
				models(model, formula.f1) && models(model, formula.f2));
	}
	if (formula instanceof Impl) {
		return cache(model, formula,
				!models(model, formula.f1) || models(model, formula.f2));
	}
	if (formula instanceof I) {
		return modelsIntention(model, formula);
	}
	if (formula instanceof Affects) {
		return modelsAffects(model, formula);
	}
	if (formula instanceof AffectsPos) {
		return cache(model, formula,
				_affects(model.affects.get(getFormulaString(formula.f1)), formula.f2, "+"));
	}
	if (formula instanceof AffectsNeg) {
		return cache(model, formula,
				_affects(model.affects.get(getFormulaString(formula.f1)), formula.f2, "-"));
	}
	if (formula instanceof Causes) {
		return modelsCauses(model, (Causes) formula);
	}
	if (formula instanceof PCauses) {
		return modelsPartialCause(model, (PCauses) formula);
	}
	if (formula instanceof SCauses) {
		return modelsSufficientCause(model, (SCauses) formula);
	}
	if (formula instanceof Prevents) {
		return modelsPrevents(model, formula);
	}
	if (formula instanceof Explains) {
		return modelsExplains(model, formula);
	}
	if (formula instanceof Intervention) {
		return modelsIntervention(model, formula);
	}
	if (formula instanceof Gt) {
		return cache(model, formula, compareTerms(model, formula) > 0);
	}
	if (formula instanceof Geq) {
		return cache(model, formula, compareTerms(model, formula) >= 0);
	}
	if (formula instanceof K) {
		return cache(model, formula, _trueInEveryAlternative(model, formula.f1));
	}
	if (formula instanceof Goal) {
		return modelsGoal(model, formula);
	}
	if (formula instanceof Means) {
		return modelsMeans(model, formula);
	}
	if (formula instanceof Forall) {
		return modelsForall(model, formula);
	}
	if (formula instanceof Exists) {
		Formula equivalent = new Not(new Forall(formula.f1, new Not(formula.f2)));
		return cache(model, formula, models(model, equivalent));
	}
	if (formula instanceof Consequence) {
		return cache(model, formula, model.consequences.contains(formula.toString()));
	}

	return false;
}

private Boolean getCachedResult(CausalModel model, Formula formula) {
	if (!model.intervention.isEmpty()) {
		return null;
	}
	if (model.cache.contains(formula)) {
		return Boolean.TRUE;
	}
	if (model.falsecache.contains(formula)) {
		return Boolean.FALSE;
	}
	return null;
}

private boolean cache(CausalModel model, Formula formula, boolean result) {
	model.cacheFormula(result, formula);
	return result;
}

private boolean modelsFormulaString(CausalModel model, FormulaString formula) {
	if (model.intervention.containsKey(formula)) {
		return model.intervention.get(formula);
	}
	if (model.world.containsKey(formula)) {
		return model.world.get(formula);
	}

	Formula mechanism = model.mechanisms.get(formula.getString());
	if (mechanism == null) {
		return false;
	}

	return cache(model, formula, models(model, mechanism));
}

private boolean modelsIntention(CausalModel model, Formula formula) {
	boolean result = !model.intentions.isEmpty()
			&& _intended(model.intentions.get(model.action.getString()), formula.f1);
	return cache(model, formula, result);
}

private boolean modelsAffects(CausalModel model, Formula formula) {
	String key = getFormulaString(formula.f1);
	if (!model.affects.containsKey(key)) {
		return cache(model, formula, false);
	}

	boolean result = _affects(model.affects.get(key), formula.f2, "+")
			|| _affects(model.affects.get(key), formula.f2, "-");
	return cache(model, formula, result);
}

private boolean modelsCauses(CausalModel model, Causes formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return false;
	}
	if (formula.f1.equals(formula.f2)) {
		return cache(model, formula, true);
	}
	if (formula.f1.equals(new Not(formula.f2))) {
		return cache(model, formula, false);
	}
	if (!_allAreIndirectParents(model, formula.f1, formula.f2)) {
		return cache(model, formula, false);
	}

	Tuple<Boolean, ArrayList<Formula>> witness = _findWitness(model, formula);
	return cache(model, formula, witness.getLeft());
}

private boolean modelsPartialCause(CausalModel model, PCauses formula) {
	Tuple<Boolean, Formula> partialCause = _partialCause(model, formula);
	return cache(model, formula, partialCause.getLeft());
}

private boolean modelsSufficientCause(CausalModel model, SCauses formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return cache(model, formula, false);
	}

	ArrayList<Formula> conjuncts = getEventLiterals(formula.f1);
	if (!containsPartialCause(model, conjuncts, formula.f2)) {
		return cache(model, formula, false);
	}

	Formula intervention = new Intervention(formula.f1, formula.f2);
	if (!models(model, new K(intervention))) {
		return cache(model, formula, false);
	}

	boolean hasSmallerSufficientCause =
			hasSmallerSufficientCause(model, conjuncts, formula.f2);
	return cache(model, formula, !hasSmallerSufficientCause);
}

private boolean containsPartialCause(
		CausalModel model,
		ArrayList<Formula> conjuncts,
		Formula effect) {

	for (Formula conjunct : conjuncts) {
		if (models(model, new PCauses(conjunct, effect))) {
			return true;
		}
	}
	return false;
}

private boolean hasSmallerSufficientCause(
		CausalModel model,
		ArrayList<Formula> conjuncts,
		Formula effect) {

	for (HashSet<Formula> subset : model.powerset(conjuncts)) {
		if (subset.isEmpty() || subset.size() == conjuncts.size()) {
			continue;
		}

		Formula conjunction = Formula.makeConjunction(subset);
		if (model.models(new SCauses(conjunction, effect))) {
			return true;
		}
	}
	return false;
}

private boolean modelsPrevents(CausalModel model, Formula formula) {
	ArrayList<Formula> prevented = new ArrayList<Formula>();
	if (formula instanceof FormulaString) {
		prevented.add(formula);
	} else {
		prevented.addAll(formula.getAllLiteralsEvent());
	}

	for (Formula event : prevented) {
		Formula negatedEvent = event instanceof FormulaString
				? new Not(event)
				: event.f1;

		if (models(model, new Causes(formula.f1, negatedEvent))) {
			return cache(model, formula, true);
		}
	}

	return cache(model, formula, false);
}

private boolean modelsExplains(CausalModel model, Formula formula) {
	if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
		return cache(model, formula, false);
	}
	if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty()) {
		return cache(model, formula, false);
	}
	if (!models(model, new Not(new K(formula.f1)))) {
		return cache(model, formula, false);
	}

	return cache(model, formula, true);
}

private boolean modelsIntervention(CausalModel model, Formula formula) {
	ArrayList<Formula> interventions = getEventLiterals(formula.f1);
	boolean result;

	model.setNewIntervention(interventions);
	try {
		result = models(model, formula.f2);
	} finally {
		model.clearIntervention();
	}

	return cache(model, formula, result);
}

private int compareTerms(CausalModel model, Formula formula) {
	double left = evaluateTerm(model, ((TermFormula) formula.f1).getTerm());
	double right = evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
	return Double.compare(left, right);
}

private boolean modelsGoal(CausalModel model, Formula formula) {
	boolean foundPositiveEffect = false;

	for (String goal : model.goals.get(model.action.getString())) {
		FormulaString goalFormula = new FormulaString(goal);

		if (models(model, new AffectsNeg(goalFormula, formula.f1))) {
			return cache(model, formula, false);
		}
		if (!foundPositiveEffect
				&& models(model, new AffectsPos(goalFormula, formula.f1))) {
			foundPositiveEffect = true;
		}
	}

	return cache(model, formula, foundPositiveEffect);
}

private boolean modelsMeans(CausalModel model, Formula formula) {
	String reading = getFormulaString(formula.f1);
	ArrayList<Formula> candidates = new ArrayList<Formula>();
	candidates.add(model.action);
	candidates.addAll(model.getDirectConsequences());

	for (Formula candidate : candidates) {
		if (isMeansForReading(model, reading, candidate, formula.f2)) {
			return cache(model, formula, true);
		}
	}

	return cache(model, formula, false);
}

private boolean isMeansForReading(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula effect) {

	if ("Reading-1".equals(reading)) {
		return isMeansForGoals(model, candidate, effect);
	}
	if ("Reading-2".equals(reading)) {
		return models(model, new Affects(candidate, effect));
	}
	return false;
}

private boolean isMeansForGoals(
		CausalModel model,
		Formula candidate,
		Formula effect) {

	String action = model.action.getString();
	if (!model.goals.containsKey(action)) {
		return false;
	}

	for (String goal : model.goals.get(action)) {
		Formula affectsAndCauses = new And(
				new Affects(candidate, effect),
				new Causes(candidate, new FormulaString(goal)));

		if (models(model, affectsAndCauses)) {
			return true;
		}
	}
	return false;
}

private boolean modelsForall(CausalModel model, Formula formula) {
	Iterable<String> domain = getQuantificationDomain(model, formula);
	Formula conjunction = null;

	for (String element : domain) {
		Formula substituted =
				substituteVariable(formula.f1, element, formula.f2);
		conjunction = conjunction == null
				? substituted
				: new And(substituted, conjunction);
	}

	return cache(model, formula, models(model, conjunction));
}

private Iterable<String> getQuantificationDomain(
		CausalModel model,
		Formula formula) {

	if (formula.retrictedtopatients()) {
		return model.patients;
	}
	if (formula.retrictedtoevents()) {
		ArrayList<String> events = new ArrayList<String>();
		events.addAll(model.actions);
		events.addAll(model.background);
		events.addAll(model.consequences);
		return events;
	}
	return model.domainOfQuantification;
}

private ArrayList<Formula> getEventLiterals(Formula formula) {
	ArrayList<Formula> literals = new ArrayList<Formula>();
	if (formula instanceof FormulaString) {
		literals.add(formula);
	} else {
		literals.addAll(formula.getAllLiteralsEvent());
	}
	return literals;
}

private String getFormulaString(Formula formula) {
	return ((FormulaString) formula).getString();
}