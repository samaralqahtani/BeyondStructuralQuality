public boolean models(Model m, Formula formula) {
	CausalModel model = (CausalModel) m;

	Boolean cached = getCachedValue(model, formula);
	if (cached != null) {
		return cached;
	}

	if (formula instanceof BooleanFormula) {
		return cache(model, formula, ((BooleanFormula) formula).getBoolean());
	}
	if (formula instanceof FormulaString) {
		return evaluateFormulaString(model, (FormulaString) formula);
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
		return evaluateIntention(model, formula);
	}
	if (formula instanceof Affects) {
		return evaluateAffects(model, formula);
	}
	if (formula instanceof AffectsPos) {
		return evaluateSignedAffects(model, formula, "+");
	}
	if (formula instanceof AffectsNeg) {
		return evaluateSignedAffects(model, formula, "-");
	}
	if (formula instanceof Causes) {
		return evaluateCauses(model, (Causes) formula);
	}
	if (formula instanceof PCauses) {
		return evaluatePartialCause(model, (PCauses) formula);
	}
	if (formula instanceof SCauses) {
		return evaluateSufficientCause(model, formula);
	}
	if (formula instanceof Prevents) {
		return evaluatePrevention(model, formula);
	}
	if (formula instanceof Explains) {
		return evaluateExplanation(model, formula);
	}
	if (formula instanceof Intervention) {
		return evaluateIntervention(model, formula);
	}
	if (formula instanceof Gt) {
		return evaluateGreaterThan(model, formula);
	}
	if (formula instanceof Geq) {
		return evaluateGreaterThanOrEqual(model, formula);
	}
	if (formula instanceof K) {
		return cache(model, formula, _trueInEveryAlternative(model, formula.f1));
	}
	if (formula instanceof Goal) {
		return evaluateGoal(model, formula);
	}
	if (formula instanceof Means) {
		return evaluateMeans(model, formula);
	}
	if (formula instanceof Forall) {
		return evaluateForAll(model, formula);
	}
	if (formula instanceof Exists) {
		return evaluateExists(model, formula);
	}
	if (formula instanceof Consequence) {
		return cache(model, formula, model.consequences.contains(formula.toString()));
	}

	return false;
}

private Boolean getCachedValue(CausalModel model, Formula formula) {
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

private boolean evaluateFormulaString(CausalModel model, FormulaString formula) {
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

private boolean evaluateIntention(CausalModel model, Formula formula) {
	if (model.intentions.isEmpty()) {
		return cache(model, formula, false);
	}

	boolean intended = _intended(
			model.intentions.get(model.action.getString()),
			formula.f1);
	return cache(model, formula, intended);
}

private boolean evaluateAffects(CausalModel model, Formula formula) {
	String event = ((FormulaString) formula.f1).getString();
	if (!model.affects.containsKey(event)) {
		return cache(model, formula, false);
	}

	boolean result = _affects(model.affects.get(event), formula.f2, "+")
			|| _affects(model.affects.get(event), formula.f2, "-");
	return cache(model, formula, result);
}

private boolean evaluateSignedAffects(
		CausalModel model,
		Formula formula,
		String sign) {

	String event = ((FormulaString) formula.f1).getString();
	boolean result = _affects(model.affects.get(event), formula.f2, sign);
	return cache(model, formula, result);
}

private boolean evaluateCauses(CausalModel model, Causes formula) {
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

private boolean evaluatePartialCause(CausalModel model, PCauses formula) {
	Tuple<Boolean, Formula> result = _partialCause(model, formula);
	return cache(model, formula, result.getLeft());
}

private boolean evaluateSufficientCause(CausalModel model, Formula formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return cache(model, formula, false);
	}

	ArrayList<Formula> conjuncts = getEventConjuncts(formula.f1);
	if (!containsPartialCause(model, conjuncts, formula.f2)) {
		return cache(model, formula, false);
	}

	Formula intervention = new K(new Intervention(formula.f1, formula.f2));
	if (!models(model, intervention)) {
		return cache(model, formula, false);
	}

	if (hasProperSufficientSubset(model, conjuncts, formula.f2)) {
		return false;
	}

	return cache(model, formula, true);
}

private boolean containsPartialCause(
		CausalModel model,
		Iterable<Formula> conjuncts,
		Formula effect) {

	for (Formula conjunct : conjuncts) {
		if (models(model, new PCauses(conjunct, effect))) {
			return true;
		}
	}
	return false;
}

private boolean hasProperSufficientSubset(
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

private boolean evaluatePrevention(CausalModel model, Formula formula) {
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

private boolean evaluateExplanation(CausalModel model, Formula formula) {
	if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
		return cache(model, formula, false);
	}

	Formula explainedSituation = new And(formula.f1, formula.f2);
	if (model.getEpistemicAlternatives(explainedSituation).isEmpty()) {
		return cache(model, formula, false);
	}

	if (!models(model, new Not(new K(formula.f1)))) {
		return cache(model, formula, false);
	}

	return cache(model, formula, true);
}

private boolean evaluateIntervention(CausalModel model, Formula formula) {
	ArrayList<Formula> intervention = getEventConjuncts(formula.f1);
	boolean result;

	model.setNewIntervention(intervention);
	try {
		result = models(model, formula.f2);
	} finally {
		model.clearIntervention();
	}

	return cache(model, formula, result);
}

private boolean evaluateGreaterThan(CausalModel model, Formula formula) {
	double left = evaluateTerm(model, ((TermFormula) formula.f1).getTerm());
	double right = evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
	return cache(model, formula, left > right);
}

private boolean evaluateGreaterThanOrEqual(CausalModel model, Formula formula) {
	double left = evaluateTerm(model, ((TermFormula) formula.f1).getTerm());
	double right = evaluateTerm(model, ((TermFormula) formula.f2).getTerm());
	return cache(model, formula, left >= right);
}

private boolean evaluateGoal(CausalModel model, Formula formula) {
	boolean foundPositiveEffect = false;

	for (String goal : model.goals.get(model.action.getString())) {
		Formula goalFormula = new FormulaString(goal);

		if (models(model, new AffectsNeg(goalFormula, formula.f1))) {
			return cache(model, formula, false);
		}

		if (!foundPositiveEffect
				&& models(model, new AffectsPos(goalFormula, formula.f1))) {
			cache(model, formula, true);
			foundPositiveEffect = true;
		}
	}

	return foundPositiveEffect;
}

private boolean evaluateMeans(CausalModel model, Formula formula) {
	String reading = ((FormulaString) formula.f1).getString();
	ArrayList<Formula> candidates = new ArrayList<Formula>();
	candidates.add(model.action);
	candidates.addAll(model.getDirectConsequences());

	for (Formula candidate : candidates) {
		if (isMeansForReadingOne(model, reading, candidate, formula.f2)
				|| isMeansForReadingTwo(model, reading, candidate, formula.f2)) {
			return cache(model, formula, true);
		}
	}

	return cache(model, formula, false);
}

private boolean isMeansForReadingOne(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula effect) {

	if (!"Reading-1".equals(reading)
			|| !model.goals.containsKey(model.action.getString())) {
		return false;
	}

	for (String goal : model.goals.get(model.action.getString())) {
		Formula affects = new Affects(candidate, effect);
		Formula causesGoal = new Causes(candidate, new FormulaString(goal));
		if (models(model, new And(affects, causesGoal))) {
			return true;
		}
	}

	return false;
}

private boolean isMeansForReadingTwo(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula effect) {

	return "Reading-2".equals(reading)
			&& models(model, new Affects(candidate, effect));
}

private boolean evaluateForAll(CausalModel model, Formula formula) {
	Iterable<String> domain = getQuantificationDomain(model, formula);
	Formula quantifiedFormula = buildConjunction(formula, domain);
	boolean result = models(model, quantifiedFormula);
	return cache(model, formula, result);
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

private Formula buildConjunction(
		Formula quantifiedFormula,
		Iterable<String> domain) {

	Formula result = null;
	for (String element : domain) {
		Formula substituted = substituteVariable(
				quantifiedFormula.f1,
				element,
				quantifiedFormula.f2);
		result = result == null ? substituted : new And(substituted, result);
	}
	return result;
}

private boolean evaluateExists(CausalModel model, Formula formula) {
	Formula equivalent = new Not(
			new Forall(formula.f1, new Not(formula.f2)));
	return cache(model, formula, models(model, equivalent));
}

private ArrayList<Formula> getEventConjuncts(Formula formula) {
	ArrayList<Formula> conjuncts = new ArrayList<Formula>();
	if (formula instanceof FormulaString) {
		conjuncts.add(formula);
	} else {
		conjuncts.addAll(formula.getAllLiteralsEvent());
	}
	return conjuncts;
}