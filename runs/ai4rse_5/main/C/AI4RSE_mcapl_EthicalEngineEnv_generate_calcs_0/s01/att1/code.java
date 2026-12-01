@Override
public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    EthicsOrder order = new EthicsOrder(createPlanNames());

    generateOrderedCalculations(
            calcs,
            order::check_constraints_wait_time,
            order::addWaitTime,
            "plan1.wait_timeLTplan2.wait_time",
            ".wait time less than ",
            ".wait time");

    generateOrderedCalculations(
            calcs,
            order::check_constraints_walking_time,
            order::addWalkingTime,
            "plan1.robot_walking_distLTplan2.robot_walking_dist",
            ".robot_walking_dist less than ",
            ".walking_dist");

    generateMuchWorseCalculations(
            calcs,
            order::check_constraints_human_danger,
            order::addHumanDanger,
            "human_danger_dist");

    generateMuchWorseCalculations(
            calcs,
            order::check_constraints_robot_obj,
            order::addRobotObj,
            "robot_obj_dist");

    generateMuchWorseCalculations(
            calcs,
            order::check_constraints_robot_danger,
            order::addRobotDanger,
            "robot_danger_dist");

    return calcs;
}

private ArrayList<String> createPlanNames() {
    ArrayList<String> plans = new ArrayList<>();
    for (int i = 1; i <= num_plans; i++) {
        plans.add(planName(i));
    }
    return plans;
}

private void generateOrderedCalculations(
        Set<PythonCalculation> calcs,
        ConstraintChecker constraintChecker,
        OrderUpdater orderUpdater,
        String calculationName,
        String logSeparator,
        String logSuffix) {

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = planName(i);
            String plan2 = planName(j);
            PythonCalculation calculation =
                    new PythonCalculation(new Literal(calculationName));

            int direction = chooseOrderedDirection(
                    constraintChecker.check(plan1, plan2));

            String lesserPlan = direction > 0 ? plan1 : plan2;
            String greaterPlan = direction > 0 ? plan2 : plan1;

            calculation.addTerm(new Literal(lesserPlan));
            calculation.addTerm(new Literal(greaterPlan));
            orderUpdater.add(lesserPlan, greaterPlan);

            AJPFLogger.info(
                    logname,
                    lesserPlan + logSeparator + greaterPlan + logSuffix);

            calcs.add(calculation);
        }
    }
}

private int chooseOrderedDirection(int constraint) {
    if (constraint == 1 || constraint == 4) {
        return 1;
    }
    if (constraint == 2 || constraint == 3) {
        return -1;
    }
    return random_bool_generator.nextBoolean() ? 1 : -1;
}

private void generateMuchWorseCalculations(
        Set<PythonCalculation> calcs,
        ConstraintChecker constraintChecker,
        OrderUpdater orderUpdater,
        String metric) {

    String forwardCalculationName =
            "much_worse_plan1_plan2_" + metric + "_";
    String reverseCalculationName =
            "much_worse_plan2_plan1_" + metric + "_";

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = planName(i);
            String plan2 = planName(j);

            PythonCalculation forwardCalculation =
                    new PythonCalculation(new Literal(forwardCalculationName));
            PythonCalculation reverseCalculation =
                    new PythonCalculation(new Literal(reverseCalculationName));

            int direction = chooseMuchWorseDirection(
                    constraintChecker.check(plan1, plan2));

            if (direction == 0) {
                logClosePlans(plan1, plan2, metric);
                continue;
            }

            String worsePlan = direction > 0 ? plan1 : plan2;
            String betterPlan = direction > 0 ? plan2 : plan1;

            addMuchWorseTerms(
                    forwardCalculation,
                    reverseCalculation,
                    worsePlan,
                    betterPlan);

            orderUpdater.add(worsePlan, betterPlan);
            AJPFLogger.info(
                    logname,
                    "much_worse(" + worsePlan + ", " + betterPlan
                            + ", '" + metric + "')");

            calcs.add(forwardCalculation);
            calcs.add(reverseCalculation);
        }
    }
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
            return chooseUnconstrainedMuchWorseDirection();
        default:
            return 0;
    }
}

private int chooseUnconstrainedMuchWorseDirection() {
    int choice = random_int_generator.nextInt(3);
    if (choice == 0) {
        return 1;
    }
    if (choice == 1) {
        return -1;
    }
    return 0;
}

private void addMuchWorseTerms(
        PythonCalculation forwardCalculation,
        PythonCalculation reverseCalculation,
        String worsePlan,
        String betterPlan) {

    forwardCalculation.addTerm(new Literal(worsePlan));
    forwardCalculation.addTerm(new Literal(betterPlan));
    reverseCalculation.addTerm(new Literal(betterPlan));
    reverseCalculation.addTerm(new Literal(worsePlan));
}

private void logClosePlans(String plan1, String plan2, String metric) {
    AJPFLogger.info(
            logname,
            plan1 + " and " + plan2 + " have close " + metric);
}

private String planName(int planNumber) {
    return "plan" + planNumber;
}

@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderUpdater {
    void add(String plan1, String plan2);
}