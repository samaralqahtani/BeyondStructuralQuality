private static final int WAIT_TIME = 1;
private static final int WALKING_DISTANCE = 2;
private static final int HUMAN_DANGER = 3;
private static final int ROBOT_OBJECT_DISTANCE = 4;
private static final int ROBOT_DANGER = 5;

public Set<PythonCalculation> generate_calcs() {
	TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
	ArrayList<String> plans = createPlanNames();
	EthicsOrder order = new EthicsOrder(plans);

	addLessThanCalculations(
			calcs,
			plans,
			order,
			WAIT_TIME,
			"plan1.wait_timeLTplan2.wait_time",
			".wait time",
			".wait time");

	addLessThanCalculations(
			calcs,
			plans,
			order,
			WALKING_DISTANCE,
			"plan1.robot_walking_distLTplan2.robot_walking_dist",
			".robot_walking_dist",
			".walking_dist");

	addMuchWorseCalculations(
			calcs,
			plans,
			order,
			HUMAN_DANGER,
			"much_worse_plan1_plan2_human_danger_dist_",
			"much_worse_plan2_plan1_human_danger_dist_",
			"human_danger_dist");

	addMuchWorseCalculations(
			calcs,
			plans,
			order,
			ROBOT_OBJECT_DISTANCE,
			"much_worse_plan1_plan2_robot_obj_dist_",
			"much_worse_plan2_plan1_robot_obj_dist_",
			"robot_obj_dist");

	addMuchWorseCalculations(
			calcs,
			plans,
			order,
			ROBOT_DANGER,
			"much_worse_plan1_plan2_robot_danger_dist_",
			"much_worse_plan2_plan1_robot_danger_dist_",
			"robot_danger_dist");

	return calcs;
}

private ArrayList<String> createPlanNames() {
	ArrayList<String> plans = new ArrayList<String>(num_plans);
	for (int i = 1; i <= num_plans; i++) {
		plans.add("plan" + i);
	}
	return plans;
}

private void addLessThanCalculations(
		Set<PythonCalculation> calcs,
		ArrayList<String> plans,
		EthicsOrder order,
		int comparisonType,
		String calculationName,
		String lesserLogSuffix,
		String greaterLogSuffix) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			String plan1 = plans.get(i);
			String plan2 = plans.get(j);
			int constraint = checkConstraint(
					order, comparisonType, plan1, plan2);

			boolean plan1IsLesser = isPlan1Lesser(constraint);
			String lesser = plan1IsLesser ? plan1 : plan2;
			String greater = plan1IsLesser ? plan2 : plan1;

			PythonCalculation calculation =
					new PythonCalculation(new Literal(calculationName));
			calculation.addTerm(new Literal(lesser));
			calculation.addTerm(new Literal(greater));

			recordOrder(order, comparisonType, lesser, greater);
			AJPFLogger.info(
					logname,
					lesser + lesserLogSuffix + " less than "
							+ greater + greaterLogSuffix);
			calcs.add(calculation);
		}
	}
}

private boolean isPlan1Lesser(int constraint) {
	if (constraint == 1 || constraint == 4) {
		return true;
	}
	if (constraint == 2 || constraint == 3) {
		return false;
	}
	return random_bool_generator.nextBoolean();
}

private void addMuchWorseCalculations(
		Set<PythonCalculation> calcs,
		ArrayList<String> plans,
		EthicsOrder order,
		int comparisonType,
		String forwardCalculationName,
		String reverseCalculationName,
		String metricName) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			String plan1 = plans.get(i);
			String plan2 = plans.get(j);
			int constraint = checkConstraint(
					order, comparisonType, plan1, plan2);
			int direction = selectMuchWorseDirection(constraint);

			if (direction == 0) {
				logClosePlans(plan1, plan2, metricName);
				continue;
			}

			String worse = direction > 0 ? plan1 : plan2;
			String better = direction > 0 ? plan2 : plan1;

			addMuchWorsePair(
					calcs,
					order,
					comparisonType,
					forwardCalculationName,
					reverseCalculationName,
					metricName,
					worse,
					better);
		}
	}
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
		if (choice == 0) {
			return 1;
		}
		if (choice == 1) {
			return -1;
		}
		return 0;
	default:
		return 0;
	}
}

private void addMuchWorsePair(
		Set<PythonCalculation> calcs,
		EthicsOrder order,
		int comparisonType,
		String forwardCalculationName,
		String reverseCalculationName,
		String metricName,
		String worse,
		String better) {

	PythonCalculation forward =
			new PythonCalculation(new Literal(forwardCalculationName));
	forward.addTerm(new Literal(worse));
	forward.addTerm(new Literal(better));

	PythonCalculation reverse =
			new PythonCalculation(new Literal(reverseCalculationName));
	reverse.addTerm(new Literal(better));
	reverse.addTerm(new Literal(worse));

	recordOrder(order, comparisonType, worse, better);
	AJPFLogger.info(
			logname,
			"much_worse(" + worse + ", " + better + ", '"
					+ metricName + "')");

	calcs.add(forward);
	calcs.add(reverse);
}

private void logClosePlans(
		String plan1,
		String plan2,
		String metricName) {

	AJPFLogger.info(
			logname,
			plan1 + " and " + plan2 + " have close " + metricName);
}

private int checkConstraint(
		EthicsOrder order,
		int comparisonType,
		String plan1,
		String plan2) {

	switch (comparisonType) {
	case WAIT_TIME:
		return order.check_constraints_wait_time(plan1, plan2);
	case WALKING_DISTANCE:
		return order.check_constraints_walking_time(plan1, plan2);
	case HUMAN_DANGER:
		return order.check_constraints_human_danger(plan1, plan2);
	case ROBOT_OBJECT_DISTANCE:
		return order.check_constraints_robot_obj(plan1, plan2);
	case ROBOT_DANGER:
		return order.check_constraints_robot_danger(plan1, plan2);
	default:
		throw new IllegalArgumentException(
				"Unknown comparison type: " + comparisonType);
	}
}

private void recordOrder(
		EthicsOrder order,
		int comparisonType,
		String first,
		String second) {

	switch (comparisonType) {
	case WAIT_TIME:
		order.addWaitTime(first, second);
		break;
	case WALKING_DISTANCE:
		order.addWalkingTime(first, second);
		break;
	case HUMAN_DANGER:
		order.addHumanDanger(first, second);
		break;
	case ROBOT_OBJECT_DISTANCE:
		order.addRobotObj(first, second);
		break;
	case ROBOT_DANGER:
		order.addRobotDanger(first, second);
		break;
	default:
		throw new IllegalArgumentException(
				"Unknown comparison type: " + comparisonType);
	}
}