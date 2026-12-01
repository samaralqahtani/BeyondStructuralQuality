@Override
public boolean models(Model m, Formula formula) {
	CausalModel model = (CausalModel) m;

	if (model.intervention.isEmpty()) {
		if (m.cache.contains(formula)) {
			return true;
		}
		if (m.falsecache.contains(formula)) {
			return false;
		}
	}

	Boolean result = evaluateFormula(model, formula);
	return result != null && result;
}

private Boolean evaluateFormula(CausalModel model, Formula formula) {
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
		return evaluateExplanation(model, formula);
	}
	if (formula instanceof Intervention) {
		return evaluateIntervention(model, formula);
	}
	if (formula instanceof Gt) {
		return evaluateComparison(model, formula, false);
	}
	if (formula instanceof Geq) {
		return evaluateComparison(model, formula, true);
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
		return evaluateForall(model, formula);
	}
	if (formula instanceof Exists) {
		Formula expanded = new Not(new Forall(formula.f1, new Not(formula.f2)));
		return cache(model, formula, models(model, expanded));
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

private boolean evaluateIntention(CausalModel model, Formula formula) {
	boolean result = !model.intentions.isEmpty()
			&& _intended(
					model.intentions.get(model.action.getString()),
					formula.f1);
	return cache(model, formula, result);
}

private boolean evaluateAffects(CausalModel model, Formula formula) {
	String source = ((FormulaString) formula.f1).getString();
	if (!model.affects.containsKey(source)) {
		return cache(model, formula, false);
	}

	ArrayList<Tuple<String, String>> effects = model.affects.get(source);
	boolean result = _affects(effects, formula.f2, "+")
			|| _affects(effects, formula.f2, "-");
	return cache(model, formula, result);
}

private boolean evaluateDirectionalAffects(
		CausalModel model, Formula formula, String direction) {
	String source = ((FormulaString) formula.f1).getString();
	boolean result = _affects(
			model.affects.get(source), formula.f2, direction);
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

	Tuple<Boolean, ArrayList<Formula>> witness =
			_findWitness(model, formula);
	return cache(model, formula, witness.getLeft());
}

private boolean evaluatePartialCause(
		CausalModel model, PCauses formula) {
	Tuple<Boolean, Formula> partialCause = _partialCause(model, formula);
	return cache(model, formula, partialCause.getLeft());
}

private boolean evaluateSufficientCause(
		CausalModel model, Formula formula) {
	if (!models(model, formula.f1) || !models(model, formula.f2)) {
		return cache(model, formula, false);
	}

	ArrayList<Formula> conjunction = getEventLiterals(formula.f1);
	if (!hasPartialCause(model, conjunction, formula.f2)) {
		return cache(model, formula, false);
	}

	Formula intervention = new K(
			new Intervention(formula.f1, formula.f2));
	if (!models(model, intervention)) {
		return cache(model, formula, false);
	}

	if (hasProperSufficientSubset(model, conjunction, formula.f2)) {
		return false;
	}
	return cache(model, formula, true);
}

private boolean hasPartialCause(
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

private boolean evaluatePrevents(
		CausalModel model, Formula formula) {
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

private boolean evaluateExplanation(
		CausalModel model, Formula formula) {
	if (!_sufficientCauseInEveryModel(
			model, formula.f1, formula.f2)) {
		return cache(model, formula, false);
	}

	if (model.getEpistemicAlternatives(
			new And(formula.f1, formula.f2)).isEmpty()) {
		return cache(model, formula, false);
	}

	boolean result = models(model, new Not(new K(formula.f1)));
	return cache(model, formula, result);
}

private boolean evaluateIntervention(
		CausalModel model, Formula formula) {
	ArrayList<Formula> interventions = getEventLiterals(formula.f1);
	model.setNewIntervention(interventions);
	try {
		return cache(model, formula, models(model, formula.f2));
	} finally {
		model.clearIntervention();
	}
}

private boolean evaluateComparison(
		CausalModel model, Formula formula, boolean inclusive) {
	double left = evaluateTerm(
			model, ((TermFormula) formula.f1).getTerm());
	double right = evaluateTerm(
			model, ((TermFormula) formula.f2).getTerm());
	boolean result = inclusive ? left >= right : left > right;
	return cache(model, formula, result);
}

private boolean evaluateGoal(CausalModel model, Formula formula) {
	boolean foundPositive = false;
	for (String goal : model.goals.get(model.action.getString())) {
		Formula goalFormula = new FormulaString(goal);

		if (models(model,
				new AffectsNeg(goalFormula, formula.f1))) {
			return cache(model, formula, false);
		}

		if (!foundPositive && models(model,
				new AffectsPos(goalFormula, formula.f1))) {
			cache(model, formula, true);
			foundPositive = true;
		}
	}
	return foundPositive;
}

private boolean evaluateMeans(CausalModel model, Formula formula) {
	ArrayList<Formula> candidates = new ArrayList<Formula>();
	candidates.add(model.action);
	candidates.addAll(model.getDirectConsequences());

	String reading = ((FormulaString) formula.f1).getString();
	for (Formula candidate : candidates) {
		if (isMeansForReadingOne(
				model, reading, candidate, formula.f2)
				|| isMeansForReadingTwo(
						model, reading, candidate, formula.f2)) {
			return cache(model, formula, true);
		}
	}
	return cache(model, formula, false);
}

private boolean isMeansForReadingOne(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula end) {
	if (!"Reading-1".equals(reading)
			|| !model.goals.containsKey(model.action.getString())) {
		return false;
	}

	for (String goal : model.goals.get(model.action.getString())) {
		Formula affects = new Affects(candidate, end);
		Formula causes = new Causes(
				candidate, new FormulaString(goal));
		if (models(model, new And(affects, causes))) {
			return true;
		}
	}
	return false;
}

private boolean isMeansForReadingTwo(
		CausalModel model,
		String reading,
		Formula candidate,
		Formula end) {
	return "Reading-2".equals(reading)
			&& models(model, new Affects(candidate, end));
}

private boolean evaluateForall(
		CausalModel model, Formula formula) {
	ArrayList<String> domain = getQuantificationDomain(model, formula);
	Formula conjunction = null;

	for (String element : domain) {
		Formula substitution = substituteVariable(
				formula.f1, element, formula.f2);
		conjunction = conjunction == null
				? substitution
				: new And(substitution, conjunction);
	}

	return cache(model, formula, models(model, conjunction));
}

private ArrayList<String> getQuantificationDomain(
		CausalModel model, Formula formula) {
	ArrayList<String> domain = new ArrayList<String>();

	if (formula.retrictedtopatients()) {
		domain.addAll(model.patients);
		return domain;
	}
	if (formula.retrictedtoevents()) {
		domain.addAll(model.actions);
		domain.addAll(model.background);
		domain.addAll(model.consequences);
		return domain;
	}

	domain.addAll(model.domainOfQuantification);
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