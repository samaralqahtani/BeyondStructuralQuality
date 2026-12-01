public Set<PythonCalculation> generate_calcs() {
	TreeSet<PythonCalculation> calcs = new TreeSet<>();
	ArrayList<String> plans = createPlanNames();
	EthicsOrder order = new EthicsOrder(plans);

	addOrderedCalculations(
			calcs,
			plans,
			"plan1.wait_timeLTplan2.wait_time",
			".wait time less than ",
			".wait time",
			order::check_constraints_wait_time,
			order::addWaitTime);

	addOrderedCalculations(
			calcs,
			plans,
			"plan1.robot_walking_distLTplan2.robot_walking_dist",
			".robot_walking_dist less than ",
			".walking_dist",
			order::check_constraints_walking_time,
			order::addWalkingTime);

	addMuchWorseCalculations(
			calcs,
			plans,
			"much_worse_plan1_plan2_human_danger_dist_",
			"much_worse_plan2_plan1_human_danger_dist_",
			"human_danger_dist",
			order::check_constraints_human_danger,
			order::addHumanDanger);

	addMuchWorseCalculations(
			calcs,
			plans,
			"much_worse_plan1_plan2_robot_obj_dist_",
			"much_worse_plan2_plan1_robot_obj_dist_",
			"robot_obj_dist",
			order::check_constraints_robot_obj,
			order::addRobotObj);

	addMuchWorseCalculations(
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
	ArrayList<String> plans = new ArrayList<>();
	for (int i = 1; i <= num_plans; i++) {
		plans.add("plan" + i);
	}
	return plans;
}

private void addOrderedCalculations(
		Set<PythonCalculation> calcs,
		ArrayList<String> plans,
		String calculationName,
		String logRelation,
		String logSuffix,
		ConstraintChecker checker,
		OrderRecorder recorder) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			String plan1 = plans.get(i);
			String plan2 = plans.get(j);
			PythonCalculation calculation =
					new PythonCalculation(new Literal(calculationName));

			int direction = selectOrder(checker.check(plan1, plan2));
			String lesser = direction == 1 ? plan1 : plan2;
			String greater = direction == 1 ? plan2 : plan1;

			calculation.addTerm(new Literal(lesser));
			calculation.addTerm(new Literal(greater));
			recorder.record(lesser, greater);

			AJPFLogger.info(
					logname,
					lesser + logRelation + greater + logSuffix);
			calcs.add(calculation);
		}
	}
}

private int selectOrder(int constraint) {
	if (constraint == 1 || constraint == 4) {
		return 1;
	}
	if (constraint == 2 || constraint == 3) {
		return 2;
	}
	return random_bool_generator.nextBoolean() ? 1 : 2;
}

private void addMuchWorseCalculations(
		Set<PythonCalculation> calcs,
		ArrayList<String> plans,
		String calculationName,
		String flippedCalculationName,
		String distanceName,
		ConstraintChecker checker,
		OrderRecorder recorder) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			String plan1 = plans.get(i);
			String plan2 = plans.get(j);

			PythonCalculation calculation =
					new PythonCalculation(new Literal(calculationName));
			PythonCalculation flippedCalculation =
					new PythonCalculation(new Literal(flippedCalculationName));

			int direction = selectMuchWorseDirection(
					checker.check(plan1, plan2));

			if (direction == 0) {
				logClosePlans(plan1, plan2, distanceName);
				continue;
			}

			String worse = direction == 1 ? plan1 : plan2;
			String better = direction == 1 ? plan2 : plan1;

			addCalculationTerms(
					calculation,
					flippedCalculation,
					worse,
					better);

			recorder.record(worse, better);
			AJPFLogger.info(
					logname,
					"much_worse(" + worse + ", " + better
							+ ", '" + distanceName + "')");

			calcs.add(calculation);
			calcs.add(flippedCalculation);
		}
	}
}

private int selectMuchWorseDirection(int constraint) {
	switch (constraint) {
	case 1:
		return 1;
	case 2:
		return 2;
	case 3:
		return random_bool_generator.nextBoolean() ? 2 : 0;
	case 4:
		return random_bool_generator.nextBoolean() ? 1 : 0;
	case 5:
		int choice = random_int_generator.nextInt(3);
		return choice < 2 ? choice + 1 : 0;
	default:
		return 0;
	}
}

private void addCalculationTerms(
		PythonCalculation calculation,
		PythonCalculation flippedCalculation,
		String worse,
		String better) {

	calculation.addTerm(new Literal(worse));
	calculation.addTerm(new Literal(better));
	flippedCalculation.addTerm(new Literal(better));
	flippedCalculation.addTerm(new Literal(worse));
}

private void logClosePlans(
		String plan1,
		String plan2,
		String distanceName) {

	AJPFLogger.info(
			logname,
			plan1 + " and " + plan2 + " have close " + distanceName);
}

@FunctionalInterface
private interface ConstraintChecker {
	int check(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderRecorder {
	void record(String lesserOrWorse, String greaterOrBetter);
}