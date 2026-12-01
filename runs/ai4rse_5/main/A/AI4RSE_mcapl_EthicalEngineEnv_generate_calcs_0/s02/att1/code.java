private enum OrderedMetric {
	WAIT_TIME(
			"plan1.wait_timeLTplan2.wait_time",
			".wait time",
			".wait time"
	),
	WALKING_DISTANCE(
			"plan1.robot_walking_distLTplan2.robot_walking_dist",
			".robot_walking_dist",
			".walking_dist"
	);

	private final String calculationName;
	private final String leftLogSuffix;
	private final String rightLogSuffix;

	OrderedMetric(
			String calculationName,
			String leftLogSuffix,
			String rightLogSuffix) {
		this.calculationName = calculationName;
		this.leftLogSuffix = leftLogSuffix;
		this.rightLogSuffix = rightLogSuffix;
	}
}

private enum WorseMetric {
	HUMAN_DANGER(
			"much_worse_plan1_plan2_human_danger_dist_",
			"much_worse_plan2_plan1_human_danger_dist_",
			"human_danger_dist"
	),
	ROBOT_OBJECT(
			"much_worse_plan1_plan2_robot_obj_dist_",
			"much_worse_plan2_plan1_robot_obj_dist_",
			"robot_obj_dist"
	),
	ROBOT_DANGER(
			"much_worse_plan1_plan2_robot_danger_dist_",
			"much_worse_plan2_plan1_robot_danger_dist_",
			"robot_danger_dist"
	);

	private final String forwardCalculationName;
	private final String reverseCalculationName;
	private final String attributeName;

	WorseMetric(
			String forwardCalculationName,
			String reverseCalculationName,
			String attributeName) {
		this.forwardCalculationName = forwardCalculationName;
		this.reverseCalculationName = reverseCalculationName;
		this.attributeName = attributeName;
	}
}

public Set<PythonCalculation> generate_calcs() {
	Set<PythonCalculation> calculations = new TreeSet<PythonCalculation>();
	ArrayList<String> plans = createPlanNames();
	EthicsOrder order = new EthicsOrder(plans);

	generateOrderedCalculations(calculations, order, plans, OrderedMetric.WAIT_TIME);
	generateOrderedCalculations(calculations, order, plans, OrderedMetric.WALKING_DISTANCE);

	generateWorseCalculations(calculations, order, plans, WorseMetric.HUMAN_DANGER);
	generateWorseCalculations(calculations, order, plans, WorseMetric.ROBOT_OBJECT);
	generateWorseCalculations(calculations, order, plans, WorseMetric.ROBOT_DANGER);

	return calculations;
}

private ArrayList<String> createPlanNames() {
	ArrayList<String> plans = new ArrayList<String>(num_plans);
	for (int i = 1; i <= num_plans; i++) {
		plans.add("plan" + i);
	}
	return plans;
}

private void generateOrderedCalculations(
		Set<PythonCalculation> calculations,
		EthicsOrder order,
		ArrayList<String> plans,
		OrderedMetric metric) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			String plan1 = plans.get(i);
			String plan2 = plans.get(j);
			int constraint = checkOrderedConstraint(order, metric, plan1, plan2);

			if (!isForwardOrder(constraint)) {
				String temporary = plan1;
				plan1 = plan2;
				plan2 = temporary;
			}

			PythonCalculation calculation =
					new PythonCalculation(new Literal(metric.calculationName));
			calculation.addTerm(new Literal(plan1));
			calculation.addTerm(new Literal(plan2));

			addOrderedConstraint(order, metric, plan1, plan2);
			logOrderedComparison(metric, plan1, plan2);
			calculations.add(calculation);
		}
	}
}

private boolean isForwardOrder(int constraint) {
	if (constraint == 1 || constraint == 4) {
		return true;
	}
	if (constraint == 2 || constraint == 3) {
		return false;
	}
	return random_bool_generator.nextBoolean();
}

private int checkOrderedConstraint(
		EthicsOrder order,
		OrderedMetric metric,
		String plan1,
		String plan2) {

	switch (metric) {
	case WAIT_TIME:
		return order.check_constraints_wait_time(plan1, plan2);
	case WALKING_DISTANCE:
		return order.check_constraints_walking_time(plan1, plan2);
	default:
		throw new IllegalArgumentException("Unsupported ordered metric: " + metric);
	}
}

private void addOrderedConstraint(
		EthicsOrder order,
		OrderedMetric metric,
		String lesserPlan,
		String greaterPlan) {

	switch (metric) {
	case WAIT_TIME:
		order.addWaitTime(lesserPlan, greaterPlan);
		break;
	case WALKING_DISTANCE:
		order.addWalkingTime(lesserPlan, greaterPlan);
		break;
	default:
		throw new IllegalArgumentException("Unsupported ordered metric: " + metric);
	}
}

private void logOrderedComparison(
		OrderedMetric metric,
		String lesserPlan,
		String greaterPlan) {

	AJPFLogger.info(
			logname,
			lesserPlan + metric.leftLogSuffix
					+ " less than "
					+ greaterPlan + metric.rightLogSuffix);
}

private void generateWorseCalculations(
		Set<PythonCalculation> calculations,
		EthicsOrder order,
		ArrayList<String> plans,
		WorseMetric metric) {

	for (int i = 0; i < plans.size(); i++) {
		for (int j = i + 1; j < plans.size(); j++) {
			String plan1 = plans.get(i);
			String plan2 = plans.get(j);
			int constraint = checkWorseConstraint(order, metric, plan1, plan2);
			int direction = selectWorseDirection(constraint);

			if (direction == 0) {
				logCloseComparison(metric, plan1, plan2);
			} else if (direction > 0) {
				addWorseComparison(calculations, order, metric, plan1, plan2);
			} else {
				addWorseComparison(calculations, order, metric, plan2, plan1);
			}
		}
	}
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
		return randomThreeWayDirection();
	default:
		return 0;
	}
}

private int randomThreeWayDirection() {
	int selection = random_int_generator.nextInt(3);
	if (selection == 0) {
		return 1;
	}
	if (selection == 1) {
		return -1;
	}
	return 0;
}

private int checkWorseConstraint(
		EthicsOrder order,
		WorseMetric metric,
		String plan1,
		String plan2) {

	switch (metric) {
	case HUMAN_DANGER:
		return order.check_constraints_human_danger(plan1, plan2);
	case ROBOT_OBJECT:
		return order.check_constraints_robot_obj(plan1, plan2);
	case ROBOT_DANGER:
		return order.check_constraints_robot_danger(plan1, plan2);
	default:
		throw new IllegalArgumentException("Unsupported worse metric: " + metric);
	}
}

private void addWorseComparison(
		Set<PythonCalculation> calculations,
		EthicsOrder order,
		WorseMetric metric,
		String worsePlan,
		String betterPlan) {

	PythonCalculation forward =
			new PythonCalculation(new Literal(metric.forwardCalculationName));
	forward.addTerm(new Literal(worsePlan));
	forward.addTerm(new Literal(betterPlan));

	PythonCalculation reverse =
			new PythonCalculation(new Literal(metric.reverseCalculationName));
	reverse.addTerm(new Literal(betterPlan));
	reverse.addTerm(new Literal(worsePlan));

	addWorseConstraint(order, metric, worsePlan, betterPlan);
	AJPFLogger.info(
			logname,
			"much_worse(" + worsePlan + ", " + betterPlan
					+ ", '" + metric.attributeName + "')");

	calculations.add(forward);
	calculations.add(reverse);
}

private void addWorseConstraint(
		EthicsOrder order,
		WorseMetric metric,
		String worsePlan,
		String betterPlan) {

	switch (metric) {
	case HUMAN_DANGER:
		order.addHumanDanger(worsePlan, betterPlan);
		break;
	case ROBOT_OBJECT:
		order.addRobotObj(worsePlan, betterPlan);
		break;
	case ROBOT_DANGER:
		order.addRobotDanger(worsePlan, betterPlan);
		break;
	default:
		throw new IllegalArgumentException("Unsupported worse metric: " + metric);
	}
}

private void logCloseComparison(
		WorseMetric metric,
		String plan1,
		String plan2) {

	AJPFLogger.info(
			logname,
			plan1 + " and " + plan2 + " have close " + metric.attributeName);
}