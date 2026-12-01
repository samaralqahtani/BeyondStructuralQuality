@Override
public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    EthicsOrder order = new EthicsOrder(createPlanNames());

    generateOrderedCalculations(
            calcs,
            order,
            0,
            "plan1.wait_timeLTplan2.wait_time",
            ".wait time less than ",
            ".wait time");

    generateOrderedCalculations(
            calcs,
            order,
            1,
            "plan1.robot_walking_distLTplan2.robot_walking_dist",
            ".robot_walking_dist less than ",
            ".walking_dist");

    generateMuchWorseCalculations(calcs, order, 0, "human_danger_dist");
    generateMuchWorseCalculations(calcs, order, 1, "robot_obj_dist");
    generateMuchWorseCalculations(calcs, order, 2, "robot_danger_dist");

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
        EthicsOrder order,
        int constraintType,
        String calculationName,
        String logSeparator,
        String logSuffix) {

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = planName(i);
            String plan2 = planName(j);
            int constraint = getOrderedConstraint(
                    order, constraintType, plan1, plan2);
            int direction = chooseOrderedDirection(constraint);

            String lesserPlan = direction > 0 ? plan1 : plan2;
            String greaterPlan = direction > 0 ? plan2 : plan1;

            PythonCalculation calculation =
                    new PythonCalculation(new Literal(calculationName));
            calculation.addTerm(new Literal(lesserPlan));
            calculation.addTerm(new Literal(greaterPlan));

            updateOrderedConstraint(
                    order, constraintType, lesserPlan, greaterPlan);

            AJPFLogger.info(
                    logname,
                    lesserPlan + logSeparator + greaterPlan + logSuffix);
            calcs.add(calculation);
        }
    }
}

private int getOrderedConstraint(
        EthicsOrder order,
        int constraintType,
        String plan1,
        String plan2) {

    if (constraintType == 0) {
        return order.check_constraints_wait_time(plan1, plan2);
    }
    return order.check_constraints_walking_time(plan1, plan2);
}

private void updateOrderedConstraint(
        EthicsOrder order,
        int constraintType,
        String lesserPlan,
        String greaterPlan) {

    if (constraintType == 0) {
        order.addWaitTime(lesserPlan, greaterPlan);
    } else {
        order.addWalkingTime(lesserPlan, greaterPlan);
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
        EthicsOrder order,
        int constraintType,
        String metric) {

    String forwardName = "much_worse_plan1_plan2_" + metric + "_";
    String reverseName = "much_worse_plan2_plan1_" + metric + "_";

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = planName(i);
            String plan2 = planName(j);

            PythonCalculation forward =
                    new PythonCalculation(new Literal(forwardName));
            PythonCalculation reverse =
                    new PythonCalculation(new Literal(reverseName));

            int constraint = getMuchWorseConstraint(
                    order, constraintType, plan1, plan2);
            int direction = chooseMuchWorseDirection(constraint);

            if (direction == 0) {
                logClosePlans(plan1, plan2, metric);
                continue;
            }

            String worsePlan = direction > 0 ? plan1 : plan2;
            String betterPlan = direction > 0 ? plan2 : plan1;

            addMuchWorseTerms(forward, reverse, worsePlan, betterPlan);
            updateMuchWorseConstraint(
                    order, constraintType, worsePlan, betterPlan);

            AJPFLogger.info(
                    logname,
                    "much_worse(" + worsePlan + ", " + betterPlan
                            + ", '" + metric + "')");

            calcs.add(forward);
            calcs.add(reverse);
        }
    }
}

private int getMuchWorseConstraint(
        EthicsOrder order,
        int constraintType,
        String plan1,
        String plan2) {

    switch (constraintType) {
        case 0:
            return order.check_constraints_human_danger(plan1, plan2);
        case 1:
            return order.check_constraints_robot_obj(plan1, plan2);
        case 2:
            return order.check_constraints_robot_danger(plan1, plan2);
        default:
            throw new IllegalArgumentException(
                    "Unknown constraint type: " + constraintType);
    }
}

private void updateMuchWorseConstraint(
        EthicsOrder order,
        int constraintType,
        String worsePlan,
        String betterPlan) {

    switch (constraintType) {
        case 0:
            order.addHumanDanger(worsePlan, betterPlan);
            break;
        case 1:
            order.addRobotObj(worsePlan, betterPlan);
            break;
        case 2:
            order.addRobotDanger(worsePlan, betterPlan);
            break;
        default:
            throw new IllegalArgumentException(
                    "Unknown constraint type: " + constraintType);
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
            return chooseUnconstrainedDirection();
        default:
            return 0;
    }
}

private int chooseUnconstrainedDirection() {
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
        PythonCalculation forward,
        PythonCalculation reverse,
        String worsePlan,
        String betterPlan) {

    forward.addTerm(new Literal(worsePlan));
    forward.addTerm(new Literal(betterPlan));
    reverse.addTerm(new Literal(betterPlan));
    reverse.addTerm(new Literal(worsePlan));
}

private void logClosePlans(String plan1, String plan2, String metric) {
    AJPFLogger.info(
            logname,
            plan1 + " and " + plan2 + " have close " + metric);
}

private String planName(int planNumber) {
    return "plan" + planNumber;
}