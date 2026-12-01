private static final int REVERSE = -1;
private static final int CLOSE = 0;
private static final int FORWARD = 1;

private static final boolean[] ORDERED_DIRECTIONS = {
	true, false, false, true
};

private interface PlanPairAction {
	void apply(String plan1, String plan2);
}

private interface DirectionSelector {
	int select();
}

private enum OrderedMetric {
	WAIT_TIME(
			"plan1.wait_timeLTplan2.wait_time",
			".wait time",
			".wait time") {
		@Override
		int check(EthicsOrder order, String plan1, String plan2) {
			return order.check_constraints_wait_time(plan1, plan2);
		}

		@Override
		void add(EthicsOrder order, String lesserPlan, String greaterPlan) {
			order.addWaitTime(lesserPlan, greaterPlan);
		}
	},
	WALKING_DISTANCE(
			"plan1.robot_walking_distLTplan2.robot_walking_dist",
			".robot_walking_dist",
			".walking_dist") {
		@Override
		int check(EthicsOrder order, String plan1, String plan2) {
			return order.check_constraints_walking_time(plan1, plan2);
		}

		@Override
		void add(EthicsOrder order, String lesserPlan, String greaterPlan) {
			order.addWalkingTime(lesserPlan, greaterPlan);
		}
	};

	private final String calculationName;
	private final String lesserLogSuffix;
	private final String greaterLogSuffix;

	OrderedMetric(
			String calculationName,
			String lesserLogSuffix,
			String greaterLogSuffix) {
		this.calculationName = calculationName;
		this.lesserLogSuffix = lesserLogSuffix;
		this.greaterLogSuffix = greaterLogSuffix;
	}

	abstract int check(EthicsOrder order, String plan1, String plan2);

	abstract void add(
			EthicsOrder order,
			String lesserPlan,
			String greaterPlan);
}

private enum WorseMetric {
	HUMAN_DANGER(
			"much_worse_plan1_plan2_human_danger_dist_",
			"much_worse_plan2_plan1_human_danger_dist_",
			"human_danger_dist") {
		@Override
		int check(EthicsOrder order, String plan1, String plan2) {
			return order.check_constraints_human_danger(plan1, plan2);
		}

		@Override
		void add(EthicsOrder order, String worsePlan, String betterPlan) {
			order.addHumanDanger(worsePlan, betterPlan);
		}
	},
	ROBOT_OBJECT(
			"much_worse_plan1_plan2_robot_obj_dist_",
			"much_worse_plan2_plan1_robot_obj_dist_",
			"robot_obj_dist") {
		@Override
		int check(EthicsOrder order, String plan1, String plan2) {
			return order.check_constraints_robot_obj(plan1, plan2);
		}

		@Override
		void add(EthicsOrder order, String worsePlan, String betterPlan) {
			order.addRobotObj(worsePlan, betterPlan);
		}
	},
	ROBOT_DANGER(
			"much_worse_plan1_plan2_robot_danger_dist_",
			"much_worse_plan2_plan1_robot_danger_dist_",
			"robot_danger_dist") {
		@Override
		int check(EthicsOrder order, String plan1, String plan2) {
			return order.check_constraints_robot_danger(plan1, plan2);
		}

		@Override
		void add(EthicsOrder order, String worsePlan, String betterPlan) {
			order.addRobotDanger(worsePlan, betterPlan);
		}
	};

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

	abstract int check(EthicsOrder order, String plan1, String plan2);

	abstract void add(
			EthicsOrder order,
			String worsePlan,
			String betterPlan);
}

private final DirectionSelector[] worseDirectionSelectors = {
	new DirectionSelector() {
		@Override
		public int select() {
			return FORWARD;
		}
	},
	new DirectionSelector() {
		@Override
		public int select() {
			return REVERSE;
		}
	},
	new DirectionSelector() {
		@Override
		public int select() {
			return random_bool_generator.nextBoolean() ? REVERSE : CLOSE;
		}
	},
	new DirectionSelector() {
		@Override
		public int select() {
			return random_bool_generator.nextBoolean() ? FORWARD : CLOSE;
		}
	},
	new DirectionSelector() {
		@Override
		public int select() {
			return new int[] { FORWARD, REVERSE, CLOSE }[
					random_int_generator.nextInt(3)];
		}
	}
};

public Set<PythonCalculation> generate_calcs() {
	final Set<PythonCalculation> calculations =
			new TreeSet<PythonCalculation>();
	final ArrayList<String> plans = createPlanNames();
	final EthicsOrder order = new EthicsOrder(plans);

	generateOrderedCalculations(
			calculations, order, plans, OrderedMetric.WAIT_TIME);
	generateOrderedCalculations(
			calculations, order, plans, OrderedMetric.WALKING_DISTANCE);

	generateWorseCalculations(
			calculations, order, plans, WorseMetric.HUMAN_DANGER);
	generateWorseCalculations(
			calculations, order, plans, WorseMetric.ROBOT_OBJECT);
	generateWorseCalculations(
			calculations, order, plans, WorseMetric.ROBOT_DANGER);

	return calculations;
}

private ArrayList<String> createPlanNames() {
	ArrayList<String> plans = new ArrayList<String>(num_plans);
	for (int planNumber = 1; planNumber <= num_plans; planNumber++) {
		plans.add("plan" + planNumber);
	}
	return plans;
}

private void forEachPlanPair(
		ArrayList<String> plans,
		PlanPairAction action) {
	for (int first = 0; first < plans.size(); first++) {
		for (int second = first + 1; second < plans.size(); second++) {
			action.apply(plans.get(first), plans.get(second));
		}
	}
}

private void generateOrderedCalculations(
		final Set<PythonCalculation> calculations,
		final EthicsOrder order,
		ArrayList<String> plans,
		final OrderedMetric metric) {
	forEachPlanPair(plans, new PlanPairAction() {
		@Override
		public void apply(String plan1, String plan2) {
			int constraint = metric.check(order, plan1, plan2);
			boolean forward = selectOrderedDirection(constraint);

			String lesserPlan = forward ? plan1 : plan2;
			String greaterPlan = forward ? plan2 : plan1;

			calculations.add(createCalculation(
					metric.calculationName, lesserPlan, greaterPlan));
			metric.add(order, lesserPlan, greaterPlan);
			logOrderedComparison(metric, lesserPlan, greaterPlan);
		}
	});
}

private boolean selectOrderedDirection(int constraint) {
	if (constraint < 1 || constraint > ORDERED_DIRECTIONS.length) {
		return random_bool_generator.nextBoolean();
	}
	return ORDERED_DIRECTIONS[constraint - 1];
}

private void logOrderedComparison(
		OrderedMetric metric,
		String lesserPlan,
		String greaterPlan) {
	AJPFLogger.info(
			logname,
			lesserPlan + metric.lesserLogSuffix
					+ " less than "
					+ greaterPlan + metric.greaterLogSuffix);
}

private void generateWorseCalculations(
		final Set<PythonCalculation> calculations,
		final EthicsOrder order,
		ArrayList<String> plans,
		final WorseMetric metric) {
	forEachPlanPair(plans, new PlanPairAction() {
		@Override
		public void apply(String plan1, String plan2) {
			int constraint = metric.check(order, plan1, plan2);
			int direction = selectWorseDirection(constraint);

			if (direction == CLOSE) {
				logCloseComparison(metric, plan1, plan2);
				return;
			}

			String worsePlan = direction == FORWARD ? plan1 : plan2;
			String betterPlan = direction == FORWARD ? plan2 : plan1;
			addWorseComparison(
					calculations, order, metric, worsePlan, betterPlan);
		}
	});
}

private int selectWorseDirection(int constraint) {
	if (constraint < 1 || constraint > worseDirectionSelectors.length) {
		return CLOSE;
	}
	return worseDirectionSelectors[constraint - 1].select();
}

private void addWorseComparison(
		Set<PythonCalculation> calculations,
		EthicsOrder order,
		WorseMetric metric,
		String worsePlan,
		String betterPlan) {
	calculations.add(createCalculation(
			metric.forwardCalculationName, worsePlan, betterPlan));
	calculations.add(createCalculation(
			metric.reverseCalculationName, betterPlan, worsePlan));

	metric.add(order, worsePlan, betterPlan);
	AJPFLogger.info(
			logname,
			"much_worse(" + worsePlan + ", " + betterPlan
					+ ", '" + metric.attributeName + "')");
}

private PythonCalculation createCalculation(
		String calculationName,
		String firstPlan,
		String secondPlan) {
	PythonCalculation calculation =
			new PythonCalculation(new Literal(calculationName));
	calculation.addTerm(new Literal(firstPlan));
	calculation.addTerm(new Literal(secondPlan));
	return calculation;
}

private void logCloseComparison(
		WorseMetric metric,
		String plan1,
		String plan2) {
	AJPFLogger.info(
			logname,
			plan1 + " and " + plan2
					+ " have close " + metric.attributeName);
}