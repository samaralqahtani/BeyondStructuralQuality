public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
    ArrayList<String> plans = createPlanNames();
    EthicsOrder order = new EthicsOrder(plans);

    addLessThanCalculations(
            calcs,
            plans,
            "plan1.wait_timeLTplan2.wait_time",
            ".wait time",
            ".wait time",
            order::check_constraints_wait_time,
            order::addWaitTime);

    addLessThanCalculations(
            calcs,
            plans,
            "plan1.robot_walking_distLTplan2.robot_walking_dist",
            ".robot_walking_dist",
            ".walking_dist",
            order::check_constraints_walking_time,
            order::addWalkingTime);

    addMuchWorseCalculations(
            calcs,
            plans,
            "human_danger_dist",
            order::check_constraints_human_danger,
            order::addHumanDanger);

    addMuchWorseCalculations(
            calcs,
            plans,
            "robot_obj_dist",
            order::check_constraints_robot_obj,
            order::addRobotObj);

    addMuchWorseCalculations(
            calcs,
            plans,
            "robot_danger_dist",
            order::check_constraints_robot_danger,
            order::addRobotDanger);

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
        String calculationName,
        String leftLogProperty,
        String rightLogProperty,
        ConstraintChecker constraintChecker,
        OrderRecorder orderRecorder) {

    for (int i = 0; i < plans.size(); i++) {
        for (int j = i + 1; j < plans.size(); j++) {
            String firstPlan = plans.get(i);
            String secondPlan = plans.get(j);
            int constraint = constraintChecker.check(firstPlan, secondPlan);

            if (isFirstPlanLess(constraint)) {
                addLessThanCalculation(
                        calcs,
                        calculationName,
                        firstPlan,
                        secondPlan,
                        leftLogProperty,
                        rightLogProperty,
                        orderRecorder);
            } else {
                addLessThanCalculation(
                        calcs,
                        calculationName,
                        secondPlan,
                        firstPlan,
                        leftLogProperty,
                        rightLogProperty,
                        orderRecorder);
            }
        }
    }
}

private boolean isFirstPlanLess(int constraint) {
    if (constraint == 1 || constraint == 4) {
        return true;
    }
    if (constraint == 2 || constraint == 3) {
        return false;
    }
    return random_bool_generator.nextBoolean();
}

private void addLessThanCalculation(
        Set<PythonCalculation> calcs,
        String calculationName,
        String lesserPlan,
        String greaterPlan,
        String leftLogProperty,
        String rightLogProperty,
        OrderRecorder orderRecorder) {

    PythonCalculation calculation =
            new PythonCalculation(new Literal(calculationName));

    calculation.addTerm(new Literal(lesserPlan));
    calculation.addTerm(new Literal(greaterPlan));
    orderRecorder.add(lesserPlan, greaterPlan);

    AJPFLogger.info(
            logname,
            lesserPlan + leftLogProperty
                    + " less than "
                    + greaterPlan + rightLogProperty);

    calcs.add(calculation);
}

private void addMuchWorseCalculations(
        Set<PythonCalculation> calcs,
        ArrayList<String> plans,
        String metric,
        ConstraintChecker constraintChecker,
        OrderRecorder orderRecorder) {

    for (int i = 0; i < plans.size(); i++) {
        for (int j = i + 1; j < plans.size(); j++) {
            String firstPlan = plans.get(i);
            String secondPlan = plans.get(j);
            int constraint = constraintChecker.check(firstPlan, secondPlan);
            int direction = selectMuchWorseDirection(constraint);

            if (direction == FIRST_PLAN) {
                addMuchWorseCalculation(
                        calcs, firstPlan, secondPlan, metric, orderRecorder);
            } else if (direction == SECOND_PLAN) {
                addMuchWorseCalculation(
                        calcs, secondPlan, firstPlan, metric, orderRecorder);
            } else {
                logClosePlans(firstPlan, secondPlan, metric);
            }
        }
    }
}

private int selectMuchWorseDirection(int constraint) {
    switch (constraint) {
        case 1:
            return FIRST_PLAN;
        case 2:
            return SECOND_PLAN;
        case 3:
            return random_bool_generator.nextBoolean()
                    ? SECOND_PLAN
                    : NEITHER_PLAN;
        case 4:
            return random_bool_generator.nextBoolean()
                    ? FIRST_PLAN
                    : NEITHER_PLAN;
        case 5:
            return selectUnconstrainedMuchWorseDirection();
        default:
            return NEITHER_PLAN;
    }
}

private int selectUnconstrainedMuchWorseDirection() {
    int choice = random_int_generator.nextInt(3);
    if (choice == 0) {
        return FIRST_PLAN;
    }
    if (choice == 1) {
        return SECOND_PLAN;
    }
    return NEITHER_PLAN;
}

private void addMuchWorseCalculation(
        Set<PythonCalculation> calcs,
        String worsePlan,
        String betterPlan,
        String metric,
        OrderRecorder orderRecorder) {

    PythonCalculation calculation = new PythonCalculation(
            new Literal("much_worse_plan1_plan2_" + metric + "_"));
    PythonCalculation flippedCalculation = new PythonCalculation(
            new Literal("much_worse_plan2_plan1_" + metric + "_"));

    calculation.addTerm(new Literal(worsePlan));
    calculation.addTerm(new Literal(betterPlan));
    flippedCalculation.addTerm(new Literal(betterPlan));
    flippedCalculation.addTerm(new Literal(worsePlan));

    AJPFLogger.info(
            logname,
            "much_worse(" + worsePlan + ", " + betterPlan + ", '" + metric + "')");

    calcs.add(calculation);
    calcs.add(flippedCalculation);
    orderRecorder.add(worsePlan, betterPlan);
}

private void logClosePlans(String firstPlan, String secondPlan, String metric) {
    AJPFLogger.info(
            logname,
            firstPlan + " and " + secondPlan + " have close " + metric);
}

private static final int NEITHER_PLAN = 0;
private static final int FIRST_PLAN = 1;
private static final int SECOND_PLAN = 2;

@FunctionalInterface
private interface ConstraintChecker {
    int check(String firstPlan, String secondPlan);
}

@FunctionalInterface
private interface OrderRecorder {
    void add(String firstPlan, String secondPlan);
}