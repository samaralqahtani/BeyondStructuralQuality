public boolean models(Model m, Formula formula) {
	CausalModel model = (CausalModel) m;

	Boolean cached = getCachedResult(model, formula);
	if (cached != null) {
		return cached;
	}

	Boolean result = evaluateBasicFormula(model, formula);
	if (result == null) {
		result = evaluateLogicalFormula(model, formula);
	}
	if (result == null) {
		result = evaluateCausalFormula(model, formula);
	}
	if (result == null) {
		result = evaluateModalFormula(model, formula);
	}
	if (result == null) {
		result = evaluateQuantifiedFormula(model, formula);
	}
	if (result == null) {
		result = evaluateOtherFormula(model, formula);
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

private boolean cacheResult(CausalModel model, Formula formula, boolean result) {
	model.cacheFormula(result, formula);
	return result;
}

private Boolean evaluateBasicFormula(CausalModel model, Formula formula) {
	if (formula instanceof BooleanFormula) {
		return cacheResult(
				model,
				formula,
				((BooleanFormula) formula).getBoolean());
	}

	if (!(formula instanceof FormulaString)) {
		return null;
	}

	if (model.intervention.containsKey(formula)) {
		return model.intervention.get(formula);
	}
	if (model.world.containsKey(formula)) {
		return model.world.get(formula);
	}

	String name = ((FormulaString) formula).getString();
	if (model.mechanisms.containsKey(name)) {
		return cacheResult(model, formula, models(model, model.mechanisms.get(name)));
	}

	return false;
}

private Boolean evaluateLogicalFormula(CausalModel model, Formula formula) {
	if (formula instanceof Not) {
		return cacheResult(model, formula, !models(model, formula.f1));
	}
	if (formula instanceof Or) {
		return cacheResult(
				model,
				formula,
				models(model, formula.f1) || models(model, formula.f2));
	}
	if (formula instanceof And) {
		return cacheResult(
				model,
				formula,
				models(model, formula.f1) && models(model, formula.f2));
	}
	if (formula instanceof Impl) {
		return cacheResult(
				model,
				formula,
				!models(model, formula.f1) || models(model, formula.f2));
	}
	return null;
}

private Boolean evaluateCausalFormula(CausalModel model, Formula formula) {
	if (formula instanceof I) {
		return evaluateIntention(model, formula);
	}
	if (formula instanceof Affects) {
		return evaluateAffects(model, formula);
	}
	if (formula instanceof AffectsPos) {
		return evaluateDirectionalAffects(model, formula, "+");
	}
	if (formula instanceof AffectsNeg) {
		return evaluateDirectionalAffects(model, formula, "-");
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
		return evaluatePrevents(model, formula);
	}
	if (formula instanceof Explains) {
		return evaluateExplains(model, formula);
	}
	return null;
}

private boolean evaluateIntention(CausalModel model, Formula formula) {
	boolean intended = !model.intentions.isEmpty()
			&& _intended(model.intentions.get(model.action.getString()), formula.f1);
	return cacheResult(model, formula, intended);
}

private boolean evaluateAffects(CausalModel model, Formula formula) {
	String event = ((FormulaString) formula.f1).getString();
	if (!model.affects.containsKey(event)) {
		return cacheResult(model, formula, false);
	}

	ArrayList<Tuple<String, String>> effects = model.affects.get(event);
	boolean result = _affects(effects, formula.f2, "+")
			|| _affects(effects, formula.f2, "-");
	return cacheResult(model, formula, result);
}

private boolean evaluateDirectionalAffects(
		CausalModel model,
		Formula formula,
		String direction) {
	String event = ((FormulaString) formula.f1).getString();
	boolean result = _affects(model.affects.get(event), formula.f2, direction);
	return cacheResult(model, formula, result);
}

private boolean evaluateCauses(CausalModel model, Causes formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return false;
	}
	if (formula.f1.equals(formula.f2)) {
		return cacheResult(model, formula, true);
	}
	if (formula.f1.equals(new Not(formula.f2))) {
		return cacheResult(model, formula, false);
	}
	if (!_allAreIndirectParents(model, formula.f1, formula.f2)) {
		return cacheResult(model, formula, false);
	}

	Tuple<Boolean, ArrayList<Formula>> witness = _findWitness(model, formula);
	return cacheResult(model, formula, witness.getLeft());
}

private boolean evaluatePartialCause(CausalModel model, PCauses formula) {
	Tuple<Boolean, Formula> partialCause = _partialCause(model, formula);
	return cacheResult(model, formula, partialCause.getLeft());
}

private boolean evaluateSufficientCause(CausalModel model, Formula formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return cacheResult(model, formula, false);
	}

	ArrayList<Formula> conjuncts = getEventLiterals(formula.f1);
	if (!containsPartialCause(model, conjuncts, formula.f2)) {
		return cacheResult(model, formula, false);
	}

	Formula intervention = new Intervention(formula.f1, formula.f2);
	if (!models(model, new K(intervention))) {
		return cacheResult(model, formula, false);
	}

	if (hasProperSufficientSubset(model, conjuncts, formula.f2)) {
		return false;
	}

	return cacheResult(model, formula, true);
}

private boolean containsPartialCause(
		CausalModel model,
		ArrayList<Formula> conjuncts,
		Formula consequence) {
	for (Formula conjunct : conjuncts) {
		if (models(model, new PCauses(conjunct, consequence))) {
			return true;
		}
	}
	return false;
}

private boolean hasProperSufficientSubset(
		CausalModel model,
		ArrayList<Formula> conjuncts,
		Formula consequence) {
	for (HashSet<Formula> subset : model.powerset(conjuncts)) {
		if (subset.isEmpty() || subset.size() == conjuncts.size()) {
			continue;
		}

		Formula conjunction = Formula.makeConjunction(subset);
		if (model.models(new SCauses(conjunction, consequence))) {
			return true;
		}
	}
	return false;
}

private boolean evaluatePrevents(CausalModel model, Formula formula) {
	ArrayList<Formula> prevented = new ArrayList<>();
	if (formula instanceof FormulaString) {
		prevented.add(formula);
	} else {
		prevented.addAll(formula.getAllLiteralsEvent());
	}

	for (Formula event : prevented) {
		Formula preventedFormula = event instanceof FormulaString
				? new Not(event)
				: event.f1;

		if (models(model, new Causes(formula.f1, preventedFormula))) {
			return cacheResult(model, formula, true);
		}
	}

	return cacheResult(model, formula, false);
}

private boolean evaluateExplains(CausalModel model, Formula formula) {
	if (!_sufficientCauseInEveryModel(model, formula.f1, formula.f2)) {
		return cacheResult(model, formula, false);
	}
	if (model.getEpistemicAlternatives(new And(formula.f1, formula.f2)).isEmpty()) {
		return cacheResult(model, formula, false);
	}
	if (!models(model, new Not(new K(formula.f1)))) {
		return cacheResult(model, formula, false);
	}
	return cacheResult(model, formula, true);
}

private Boolean evaluateModalFormula(CausalModel model, Formula formula) {
	if (formula instanceof Intervention) {
		return evaluateIntervention(model, formula);
	}
	if (formula instanceof K) {
		return cacheResult(
				model,
				formula,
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

private boolean evaluateIntervention(CausalModel model, Formula formula) {
	ArrayList<Formula> interventions = getEventLiterals(formula.f1);
	boolean result;

	model.setNewIntervention(interventions);
	try {
		result = models(model, formula.f2);
	} finally {
		model.clearIntervention();
	}

	return cacheResult(model, formula, result);
}

private boolean evaluateGoal(CausalModel model, Formula formula) {
	boolean foundPositive = false;

	for (String goal : model.goals.get(model.action.getString())) {
		Formula goalFormula = new FormulaString(goal);

		if (models(model, new AffectsNeg(goalFormula, formula.f1))) {
			return cacheResult(model, formula, false);
		}
		if (!foundPositive
				&& models(model, new AffectsPos(goalFormula, formula.f1))) {
			cacheResult(model, formula, true);
			foundPositive = true;
		}
	}

	return foundPositive;
}

private boolean evaluateMeans(CausalModel model, Formula formula) {
	ArrayList<Formula> events = new ArrayList<>();
	events.add(model.action);
	events.addAll(model.getDirectConsequences());

	String reading = ((FormulaString) formula.f1).getString();
	for (Formula event : events) {
		if (isMeansForReadingOne(model, reading, event, formula.f2)
				|| isMeansForReadingTwo(model, reading, event, formula.f2)) {
			return cacheResult(model, formula, true);
		}
	}

	return cacheResult(model, formula, false);
}

private boolean isMeansForReadingOne(
		CausalModel model,
		String reading,
		Formula event,
		Formula outcome) {
	if (!"Reading-1".equals(reading)
			|| !model.goals.containsKey(model.action.getString())) {
		return false;
	}

	for (String goal : model.goals.get(model.action.getString())) {
		Formula affects = new Affects(event, outcome);
		Formula causesGoal = new Causes(event, new FormulaString(goal));
		if (models(model, new And(affects, causesGoal))) {
			return true;
		}
	}
	return false;
}

private boolean isMeansForReadingTwo(
		CausalModel model,
		String reading,
		Formula event,
		Formula outcome) {
	return "Reading-2".equals(reading)
			&& models(model, new Affects(event, outcome));
}

private Boolean evaluateQuantifiedFormula(CausalModel model, Formula formula) {
	if (formula instanceof Forall) {
		return evaluateForall(model, formula);
	}
	if (formula instanceof Exists) {
		Formula equivalent = new Not(
				new Forall(formula.f1, new Not(formula.f2)));
		return cacheResult(model, formula, models(model, equivalent));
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

	return cacheResult(model, formula, models(model, conjunction));
}

private ArrayList<String> getQuantificationDomain(
		CausalModel model,
		Formula formula) {
	ArrayList<String> domain = new ArrayList<>();

	if (!formula.retrictedtopatients() && !formula.retrictedtoevents()) {
		domain.addAll(model.domainOfQuantification);
	} else if (formula.retrictedtopatients()) {
		domain.addAll(model.patients);
	} else {
		domain.addAll(model.actions);
		domain.addAll(model.background);
		domain.addAll(model.consequences);
	}

	return domain;
}

private Boolean evaluateOtherFormula(CausalModel model, Formula formula) {
	if (formula instanceof Gt) {
		return evaluateComparison(model, formula, true);
	}
	if (formula instanceof Geq) {
		return evaluateComparison(model, formula, false);
	}
	if (formula instanceof Consequence) {
		return cacheResult(
				model,
				formula,
				model.consequences.contains(formula.toString()));
	}
	return null;
}

private boolean evaluateComparison(
		CausalModel model,
		Formula formula,
		boolean strict) {
	double left = evaluateTerm(
			model,
			((TermFormula) formula.f1).getTerm());
	double right = evaluateTerm(
			model,
			((TermFormula) formula.f2).getTerm());

	boolean result = strict ? left > right : left >= right;
	return cacheResult(model, formula, result);
}

private ArrayList<Formula> getEventLiterals(Formula formula) {
	ArrayList<Formula> literals = new ArrayList<>();
	if (formula instanceof FormulaString) {
		literals.add(formula);
	} else {
		literals.addAll(formula.getAllLiteralsEvent());
	}
	return literals;
}