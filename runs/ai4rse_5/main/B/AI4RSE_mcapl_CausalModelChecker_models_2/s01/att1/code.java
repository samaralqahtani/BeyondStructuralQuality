@Override
public boolean models(Model m, Formula formula) {
	CausalModel model = (CausalModel) m;

	Boolean cached = getCachedResult(model, formula);
	if (cached != null) {
		return cached;
	}

	Boolean result = evaluateBasicFormula(model, formula);
	if (result == null) {
		result = evaluateCausalFormula(model, formula);
	}
	if (result == null) {
		result = evaluateModalFormula(model, formula);
	}
	if (result == null) {
		result = evaluateQuantifiedFormula(model, formula);
	}

	return result != null && result;
}

private Boolean getCachedResult(CausalModel model, Formula formula) {
	if (!model.intervention.isEmpty()) {
		return null;
	}
	if (model.cache.contains(formula)) {
		return true;
	}
	if (model.falsecache.contains(formula)) {
		return false;
	}
	return null;
}

private Boolean evaluateBasicFormula(CausalModel model, Formula formula) {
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
	if (formula instanceof Gt) {
		return cache(model, formula,
				evaluateFormulaTerm(model, formula.f1)
						> evaluateFormulaTerm(model, formula.f2));
	}
	if (formula instanceof Geq) {
		return cache(model, formula,
				evaluateFormulaTerm(model, formula.f1)
						>= evaluateFormulaTerm(model, formula.f2));
	}
	if (formula instanceof Consequence) {
		return cache(model, formula,
				model.consequences.contains(formula.toString()));
	}
	return null;
}

private Boolean evaluateFormulaString(
		CausalModel model, FormulaString formula) {
	if (model.intervention.containsKey(formula)) {
		return model.intervention.get(formula);
	}
	if (model.world.containsKey(formula)) {
		return model.world.get(formula);
	}

	Formula mechanism = model.mechanisms.get(formula.getString());
	if (mechanism == null) {
		return null;
	}
	return cache(model, formula, models(model, mechanism));
}

private double evaluateFormulaTerm(CausalModel model, Formula formula) {
	return evaluateTerm(model, ((TermFormula) formula).getTerm());
}

private Boolean evaluateCausalFormula(CausalModel model, Formula formula) {
	if (formula instanceof Causes) {
		return evaluateCauses(model, (Causes) formula);
	}
	if (formula instanceof PCauses) {
		return evaluatePartialCauses(model, (PCauses) formula);
	}
	if (formula instanceof SCauses) {
		return evaluateSufficientCauses(model, (SCauses) formula);
	}
	if (formula instanceof Prevents) {
		return evaluatePrevents(model, formula);
	}
	if (formula instanceof Explains) {
		return evaluateExplains(model, formula);
	}
	return null;
}

private boolean evaluateCauses(CausalModel model, Causes formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return cache(model, formula, false);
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

private boolean evaluatePartialCauses(CausalModel model, PCauses formula) {
	Tuple<Boolean, Formula> partialCause = _partialCause(model, formula);
	return cache(model, formula, partialCause.getLeft());
}

private boolean evaluateSufficientCauses(
		CausalModel model, SCauses formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return cache(model, formula, false);
	}

	ArrayList<Formula> conjunction = getEventLiterals(formula.f1);
	if (!containsPartialCause(model, conjunction, formula.f2)) {
		return cache(model, formula, false);
	}

	Formula intervention = new Intervention(formula.f1, formula.f2);
	if (!models(model, new K(intervention))) {
		return cache(model, formula, false);
	}

	boolean hasProperSufficientSubset =
			hasProperSufficientSubset(model, conjunction, formula.f2);
	return cache(model, formula, !hasProperSufficientSubset);
}

private boolean containsPartialCause(
		CausalModel model,
		ArrayList<Formula> conjunction,
		Formula consequence) {
	for (Formula candidate : conjunction) {
		if (models(model, new PCauses(candidate, consequence))) {
			return true;
		}
	}
	return false;
}

private boolean hasProperSufficientSubset(
		CausalModel model,
		ArrayList<Formula> conjunction,
		Formula consequence) {
	for (HashSet<Formula> subset : model.powerset(conjunction)) {
		if (subset.isEmpty() || subset.size() == conjunction.size()) {
			continue;
		}

		Formula candidate = Formula.makeConjunction(subset);
		if (model.models(new SCauses(candidate, consequence))) {
			return true;
		}
	}
	return false;
}

private boolean evaluatePrevents(CausalModel model, Formula formula) {
	ArrayList<Formula> prevented = getEventLiterals(formula);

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

private boolean evaluateExplains(CausalModel model, Formula formula) {
	if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
		return cache(model, formula, false);
	}

	Formula causeAndEffect = new And(formula.f1, formula.f2);
	if (model.getEpistemicAlternatives(causeAndEffect).isEmpty()) {
		return cache(model, formula, false);
	}

	boolean causeIsNotKnown = models(model, new Not(new K(formula.f1)));
	return cache(model, formula, causeIsNotKnown);
}

private Boolean evaluateModalFormula(CausalModel model, Formula formula) {
	if (formula instanceof I) {
		return evaluateIntention(model, formula);
	}
	if (formula instanceof Affects) {
		return evaluateAffects(model, formula);
	}
	if (formula instanceof AffectsPos) {
		return evaluateDirectedAffects(model, formula, "+");
	}
	if (formula instanceof AffectsNeg) {
		return evaluateDirectedAffects(model, formula, "-");
	}
	if (formula instanceof Intervention) {
		return evaluateIntervention(model, formula);
	}
	if (formula instanceof K) {
		return cache(model, formula,
				_trueInEveryAlternative(model, formula.f1));
	}
	if (formula instanceof Goal) {
		return evaluateGoal(model, formula);
	}
	if (formula instanceof Means) {
		return evaluateMeans(model, formula);
	}
	return null;
}

private boolean evaluateIntention(CausalModel model, Formula formula) {
	if (model.intentions.isEmpty()) {
		return cache(model, formula, false);
	}

	ArrayList<String> intentions =
			model.intentions.get(model.action.getString());
	return cache(model, formula, _intended(intentions, formula.f1));
}

private boolean evaluateAffects(CausalModel model, Formula formula) {
	String event = ((FormulaString) formula.f1).getString();
	if (!model.affects.containsKey(event)) {
		return cache(model, formula, false);
	}

	ArrayList<Tuple<String, String>> effects = model.affects.get(event);
	boolean result = _affects(effects, formula.f2, "+")
			|| _affects(effects, formula.f2, "-");
	return cache(model, formula, result);
}

private boolean evaluateDirectedAffects(
		CausalModel model, Formula formula, String direction) {
	String event = ((FormulaString) formula.f1).getString();
	boolean result =
			_affects(model.affects.get(event), formula.f2, direction);
	return cache(model, formula, result);
}

private boolean evaluateIntervention(
		CausalModel model, Formula formula) {
	ArrayList<Formula> intervention = getEventLiterals(formula.f1);
	model.setNewIntervention(intervention);
	try {
		return cache(model, formula, models(model, formula.f2));
	} finally {
		model.clearIntervention();
	}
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
			foundPositiveEffect = true;
		}
	}

	return cache(model, formula, foundPositiveEffect);
}

private boolean evaluateMeans(CausalModel model, Formula formula) {
	String reading = ((FormulaString) formula.f1).getString();
	ArrayList<Formula> candidates = new ArrayList<Formula>();
	candidates.add(model.action);
	candidates.addAll(model.getDirectConsequences());

	for (Formula candidate : candidates) {
		if (isMeansUnderReadingOne(model, reading, candidate, formula.f2)
				|| isMeansUnderReadingTwo(
						model, reading, candidate, formula.f2)) {
			return cache(model, formula, true);
		}
	}
	return cache(model, formula, false);
}

private boolean isMeansUnderReadingOne(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula result) {
	if (!"Reading-1".equals(reading)
			|| !model.goals.containsKey(model.action.getString())) {
		return false;
	}

	for (String goal : model.goals.get(model.action.getString())) {
		Formula affects = new Affects(candidate, result);
		Formula causes = new Causes(candidate, new FormulaString(goal));
		if (models(model, new And(affects, causes))) {
			return true;
		}
	}
	return false;
}

private boolean isMeansUnderReadingTwo(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula result) {
	return "Reading-2".equals(reading)
			&& models(model, new Affects(candidate, result));
}

private Boolean evaluateQuantifiedFormula(
		CausalModel model, Formula formula) {
	if (formula instanceof Forall) {
		return evaluateForall(model, formula);
	}
	if (formula instanceof Exists) {
		Formula equivalent =
				new Not(new Forall(formula.f1, new Not(formula.f2)));
		return cache(model, formula, models(model, equivalent));
	}
	return null;
}

private boolean evaluateForall(CausalModel model, Formula formula) {
	ArrayList<String> domain = getQuantificationDomain(model, formula);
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

private ArrayList<String> getQuantificationDomain(
		CausalModel model, Formula formula) {
	ArrayList<String> domain = new ArrayList<String>();

	if (formula.retrictedtopatients()) {
		domain.addAll(model.patients);
	} else if (formula.retrictedtoevents()) {
		domain.addAll(model.actions);
		domain.addAll(model.background);
		domain.addAll(model.consequences);
	} else {
		domain.addAll(model.domainOfQuantification);
	}

	return domain;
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

private boolean cache(
		CausalModel model, Formula formula, boolean result) {
	model.cacheFormula(result, formula);
	return result;
}