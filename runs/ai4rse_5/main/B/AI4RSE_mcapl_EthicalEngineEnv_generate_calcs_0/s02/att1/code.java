public Set<PythonCalculation> generate_calcs() {
	TreeSet<PythonCalculation> calcs = new TreeSet<>();
	ArrayList<String> plans = createPlanNames();
	EthicsOrder order = new EthicsOrder(plans);

	forEachPlanPair(plans, (plan1, plan2) ->
			addLessThanCalculation(
				calcs,
				"plan1.wait_timeLTplan2.wait_time",
				plan1,
				plan2,
				order.check_constraints_wait_time(plan1, plan2),
				(first, second) -> order.addWaitTime(first, second),
				".wait time less than ",
				".wait time"));

	forEachPlanPair(plans, (plan1, plan2) ->
			addLessThanCalculation(
				calcs,
				"plan1.robot_walking_distLTplan2.robot_walking_dist",
				plan1,
				plan2,
				order.check_constraints_walking_time(plan1, plan2),
				(first, second) -> order.addWalkingTime(first, second),
				".robot_walking_dist less than ",
				".walking_dist"));

	forEachPlanPair(plans, (plan1, plan2) ->
			addMuchWorseCalculation(
				calcs,
				plan1,
				plan2,
				order.check_constraints_human_danger(plan1, plan2),
				"much_worse_plan1_plan2_human_danger_dist_",
				"much_worse_plan2_plan1_human_danger_dist_",
				"human_danger_dist",
				(first, second) -> order.addHumanDanger(first, second)));

	forEachPlanPair(plans, (plan1, plan2) ->
			addMuchWorseCalculation(
				calcs,
				plan1,
				plan2,
				order.check_constraints_robot_obj(plan1, plan2),
				"much_worse_plan1_plan2_robot_obj_dist_",
				"much_worse_plan2_plan1_robot_obj_dist_",
				"robot_obj_dist",
				(first, second) -> order.addRobotObj(first, second)));

	forEachPlanPair(plans, (plan1, plan2) ->
			addMuchWorseCalculation(
				calcs,
				plan1,
				plan2,
				order.check_constraints_robot_danger(plan1, plan2),
				"much_worse_plan1_plan2_robot_danger_dist_",
				"much_worse_plan2_plan1_robot_danger_dist_",
				"robot_danger_dist",
				(first, second) -> order.addRobotDanger(first, second)));

	return calcs;
}

private ArrayList<String> createPlanNames() {
	ArrayList<String> plans = new ArrayList<>();
	for (int i = 1; i <= num_plans; i++) {
		plans.add("plan" + i);
	}
	return plans;
}

private void forEachPlanPair(ArrayList<String> plans, PlanPairAction action) {
	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			action.accept(plans.get(i), plans.get(j));
		}
	}
}

private void addLessThanCalculation(
		Set<PythonCalculation> calcs,
		String calculationName,
		String plan1,
		String plan2,
		int constraint,
		OrderUpdater orderUpdater,
		String comparisonText,
		String rightSuffix) {

	boolean firstIsLess = selectLessPlan(constraint);
	String lesser = firstIsLess ? plan1 : plan2;
	String greater = firstIsLess ? plan2 : plan1;

	PythonCalculation calculation =
		new PythonCalculation(new Literal(calculationName));
	calculation.addTerm(new Literal(lesser));
	calculation.addTerm(new Literal(greater));

	orderUpdater.add(lesser, greater);
	AJPFLogger.info(
		logname,
		lesser + comparisonText + greater + rightSuffix);
	calcs.add(calculation);
}

private boolean selectLessPlan(int constraint) {
	if (constraint == 1 || constraint == 4) {
		return true;
	}
	if (constraint == 2 || constraint == 3) {
		return false;
	}
	return random_bool_generator.nextBoolean();
}

private void addMuchWorseCalculation(
		Set<PythonCalculation> calcs,
		String plan1,
		String plan2,
		int constraint,
		String calculationName,
		String flippedCalculationName,
		String distanceName,
		OrderUpdater orderUpdater) {

	int direction = selectMuchWorseDirection(constraint);
	if (direction == 0) {
		AJPFLogger.info(
			logname,
			plan1 + " and " + plan2 + " have close " + distanceName);
		return;
	}

	String worsePlan = direction > 0 ? plan1 : plan2;
	String betterPlan = direction > 0 ? plan2 : plan1;

	PythonCalculation calculation =
		new PythonCalculation(new Literal(calculationName));
	calculation.addTerm(new Literal(worsePlan));
	calculation.addTerm(new Literal(betterPlan));

	PythonCalculation flippedCalculation =
		new PythonCalculation(new Literal(flippedCalculationName));
	flippedCalculation.addTerm(new Literal(betterPlan));
	flippedCalculation.addTerm(new Literal(worsePlan));

	orderUpdater.add(worsePlan, betterPlan);
	AJPFLogger.info(
		logname,
		"much_worse(" + worsePlan + ", " + betterPlan
			+ ", '" + distanceName + "')");
	calcs.add(calculation);
	calcs.add(flippedCalculation);
}

private int selectMuchWorseDirection(int constraint) {
	switch (constraint) {
	case 1:
		return 1;
	case 2:
		return -1;
	case 3:
		return random_bool_generator.nextBoolean() ? -1 : 0;
	case 4:
		return random_bool_generator.nextBoolean() ? 1 : 0;
	case 5:
		int choice = random_int_generator.nextInt(3);
		return choice == 0 ? 1 : choice == 1 ? -1 : 0;
	default:
		return 0;
	}
}

@FunctionalInterface
private interface PlanPairAction {
	void accept(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderUpdater {
	void add(String first, String second);
}