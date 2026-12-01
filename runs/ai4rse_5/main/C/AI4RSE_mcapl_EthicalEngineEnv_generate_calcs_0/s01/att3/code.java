@Override
public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calculations = new TreeSet<>();
    ArrayList<String> plans = createPlanNames();
    EthicsOrder order = new EthicsOrder(plans);

    generateOrderedCalculations(
            calculations,
            plans,
            "plan1.wait_timeLTplan2.wait_time",
            ".wait time less than ",
            ".wait time",
            order::check_constraints_wait_time,
            order::addWaitTime);

    generateOrderedCalculations(
            calculations,
            plans,
            "plan1.robot_walking_distLTplan2.robot_walking_dist",
            ".robot_walking_dist less than ",
            ".walking_dist",
            order::check_constraints_walking_time,
            order::addWalkingTime);

    generateMuchWorseCalculations(
            calculations,
            plans,
            "human_danger_dist",
            order::check_constraints_human_danger,
            order::addHumanDanger);

    generateMuchWorseCalculations(
            calculations,
            plans,
            "robot_obj_dist",
            order::check_constraints_robot_obj,
            order::addRobotObj);

    generateMuchWorseCalculations(
            calculations,
            plans,
            "robot_danger_dist",
            order::check_constraints_robot_danger,
            order::addRobotDanger);

    return calculations;
}

private ArrayList<String> createPlanNames() {
    ArrayList<String> plans = new ArrayList<>();
    for (int planNumber = 1; planNumber <= num_plans; planNumber++) {
        plans.add("plan" + planNumber);
    }
    return plans;
}

private void generateOrderedCalculations(
        Set<PythonCalculation> calculations,
        ArrayList<String> plans,
        String calculationName,
        String logSeparator,
        String logSuffix,
        ConstraintChecker checker,
        RelationRecorder recorder) {

    forEachPlanPair(plans, (plan1, plan2) -> {
        int direction = chooseOrderedDirection(checker.check(plan1, plan2));
        String lesserPlan = direction > 0 ? plan1 : plan2;
        String greaterPlan = direction > 0 ? plan2 : plan1;

        PythonCalculation calculation =
                createCalculation(calculationName, lesserPlan, greaterPlan);

        recorder.record(lesserPlan, greaterPlan);
        AJPFLogger.info(
                logname,
                lesserPlan + logSeparator + greaterPlan + logSuffix);
        calculations.add(calculation);
    });
}

private void generateMuchWorseCalculations(
        Set<PythonCalculation> calculations,
        ArrayList<String> plans,
        String metric,
        ConstraintChecker checker,
        RelationRecorder recorder) {

    forEachPlanPair(plans, (plan1, plan2) -> {
        int direction = chooseMuchWorseDirection(checker.check(plan1, plan2));

        if (direction == 0) {
            logClosePlans(plan1, plan2, metric);
            return;
        }

        String worsePlan = direction > 0 ? plan1 : plan2;
        String betterPlan = direction > 0 ? plan2 : plan1;

        calculations.add(createCalculation(
                "much_worse_plan1_plan2_" + metric + "_",
                worsePlan,
                betterPlan));
        calculations.add(createCalculation(
                "much_worse_plan2_plan1_" + metric + "_",
                betterPlan,
                worsePlan));

        recorder.record(worsePlan, betterPlan);
        AJPFLogger.info(
                logname,
                "much_worse(" + worsePlan + ", " + betterPlan
                        + ", '" + metric + "')");
    });
}

private void forEachPlanPair(
        ArrayList<String> plans,
        PlanPairAction action) {

    for (int first = 0; first < plans.size(); first++) {
        for (int second = first + 1; second < plans.size(); second++) {
            action.accept(plans.get(first), plans.get(second));
        }
    }
}

private int chooseOrderedDirection(int constraint) {
    int normalizedConstraint = Math.max(0, Math.min(5, constraint));
    int direction = new int[] {0, 1, -1, -1, 1, 0}[normalizedConstraint];

    return direction == 0
            ? (random_bool_generator.nextBoolean() ? 1 : -1)
            : direction;
}

private int chooseMuchWorseDirection(int constraint) {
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
            return new int[] {1, -1, 0}[random_int_generator.nextInt(3)];
        default:
            return 0;
    }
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

private void logClosePlans(
        String plan1,
        String plan2,
        String metric) {

    AJPFLogger.info(
            logname,
            plan1 + " and " + plan2 + " have close " + metric);
}

@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface RelationRecorder {
    void record(String firstPlan, String secondPlan);
}

@FunctionalInterface
private interface PlanPairAction {
    void accept(String plan1, String plan2);
}