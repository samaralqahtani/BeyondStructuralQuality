public Set<PythonCalculation> generate_calcs() {
	TreeSet<PythonCalculation> calcs = new TreeSet<>();
	ArrayList<String> plans = createPlanNames();
	EthicsOrder order = new EthicsOrder(plans);

	addOrderedComparisons(
			calcs,
			plans,
			"plan1.wait_timeLTplan2.wait_time",
			order::check_constraints_wait_time,
			order::addWaitTime,
			".wait time",
			".wait time");

	addOrderedComparisons(
			calcs,
			plans,
			"plan1.robot_walking_distLTplan2.robot_walking_dist",
			order::check_constraints_walking_time,
			order::addWalkingTime,
			".robot_walking_dist",
			".walking_dist");

	addMuchWorseComparisons(
			calcs,
			plans,
			"much_worse_plan1_plan2_human_danger_dist_",
			"much_worse_plan2_plan1_human_danger_dist_",
			"human_danger_dist",
			order::check_constraints_human_danger,
			order::addHumanDanger);

	addMuchWorseComparisons(
			calcs,
			plans,
			"much_worse_plan1_plan2_robot_obj_dist_",
			"much_worse_plan2_plan1_robot_obj_dist_",
			"robot_obj_dist",
			order::check_constraints_robot_obj,
			order::addRobotObj);

	addMuchWorseComparisons(
			calcs,
			plans,
			"much_worse_plan1_plan2_robot_danger_dist_",
			"much_worse_plan2_plan1_robot_danger_dist_",
			"robot_danger_dist",
			order::check_constraints_robot_danger,
			order::addRobotDanger);

	return calcs;
}

private ArrayList<String> createPlanNames() {
	ArrayList<String> plans = new ArrayList<>(num_plans);
	for (int i = 1; i <= num_plans; i++) {
		plans.add("plan" + i);
	}
	return plans;
}

private void addOrderedComparisons(
		Set<PythonCalculation> calcs,
		ArrayList<String> plans,
		String calculationName,
		ConstraintChecker constraintChecker,
		OrderRecorder orderRecorder,
		String leftLogSuffix,
		String rightLogSuffix) {

	forEachPlanPair(plans, (plan1, plan2) -> {
		PythonCalculation calculation =
				new PythonCalculation(new Literal(calculationName));
		int constraint = constraintChecker.check(plan1, plan2);

		boolean plan1IsLess = constraint == 1
				|| constraint == 4
				|| ((constraint != 2 && constraint != 3)
						&& random_bool_generator.nextBoolean());

		String lesser = plan1IsLess ? plan1 : plan2;
		String greater = plan1IsLess ? plan2 : plan1;

		calculation.addTerm(new Literal(lesser));
		calculation.addTerm(new Literal(greater));
		orderRecorder.record(lesser, greater);
		AJPFLogger.info(
				logname,
				lesser + leftLogSuffix + " less than "
						+ greater + rightLogSuffix);
		calcs.add(calculation);
	});
}

private void addMuchWorseComparisons(
		Set<PythonCalculation> calcs,
		ArrayList<String> plans,
		String forwardCalculationName,
		String reverseCalculationName,
		String metric,
		ConstraintChecker constraintChecker,
		OrderRecorder orderRecorder) {

	forEachPlanPair(plans, (plan1, plan2) -> {
		PythonCalculation forward =
				new PythonCalculation(new Literal(forwardCalculationName));
		PythonCalculation reverse =
				new PythonCalculation(new Literal(reverseCalculationName));

		int direction = selectWorseDirection(
				constraintChecker.check(plan1, plan2));

		if (direction == 0) {
			AJPFLogger.info(
					logname,
					plan1 + " and " + plan2 + " have close " + metric);
			return;
		}

		String worse = direction > 0 ? plan1 : plan2;
		String better = direction > 0 ? plan2 : plan1;

		forward.addTerm(new Literal(worse));
		forward.addTerm(new Literal(better));
		reverse.addTerm(new Literal(better));
		reverse.addTerm(new Literal(worse));

		orderRecorder.record(worse, better);
		AJPFLogger.info(
				logname,
				"much_worse(" + worse + ", " + better + ", '" + metric + "')");

		calcs.add(forward);
		calcs.add(reverse);
	});
}

private int selectWorseDirection(int constraint) {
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

private void forEachPlanPair(
		ArrayList<String> plans,
		PlanPairConsumer consumer) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			consumer.accept(plans.get(i), plans.get(j));
		}
	}
}

@FunctionalInterface
private interface ConstraintChecker {
	int check(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderRecorder {
	void record(String first, String second);
}

@FunctionalInterface
private interface PlanPairConsumer {
	void accept(String plan1, String plan2);
}