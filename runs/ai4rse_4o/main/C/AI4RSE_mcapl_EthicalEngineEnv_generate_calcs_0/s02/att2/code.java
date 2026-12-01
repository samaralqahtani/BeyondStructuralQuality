public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    ArrayList<String> planStrings = generatePlanStrings();
    EthicsOrder order = new EthicsOrder(planStrings);

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;

            processCalculation(calcs, order, plan1, plan2, "wait_time", 
                (p1, p2) -> order.check_constraints_wait_time(p1, p2), 
                (p1, p2) -> order.addWaitTime(p1, p2), "wait time");

            processCalculation(calcs, order, plan1, plan2, "robot_walking_dist", 
                (p1, p2) -> order.check_constraints_walking_time(p1, p2), 
                (p1, p2) -> order.addWalkingTime(p1, p2), "robot_walking_dist");

            processHumanDanger(calcs, order, plan1, plan2);

            processCalculation(calcs, order, plan1, plan2, "robot_obj_dist", 
                (p1, p2) -> order.check_constraints_robot_obj(p1, p2), 
                (p1, p2) -> order.addRobotObj(p1, p2), "robot_obj_dist");

            processCalculation(calcs, order, plan1, plan2, "robot_danger_dist", 
                (p1, p2) -> order.check_constraints_robot_danger(p1, p2), 
                (p1, p2) -> order.addRobotDanger(p1, p2), "robot_danger_dist");
        }
    }

    return calcs;
}

private ArrayList<String> generatePlanStrings() {
    ArrayList<String> strings = new ArrayList<>();
    for (int i = 1; i <= num_plans; i++) {
        strings.add("plan" + i);
    }
    return strings;
}

private void processCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2, 
                                String metric, ConstraintChecker constraintChecker, 
                                OrderUpdater orderUpdater, String logMetric) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.check(plan1, plan2);

    if (result == 1 || result == 4) {
        addCalculationTerms(calc, plan1, plan2, orderUpdater, logMetric);
    } else if (result == 2 || result == 3) {
        addCalculationTerms(calc, plan2, plan1, orderUpdater, logMetric);
    } else {
        boolean randomDecision = random_bool_generator.nextBoolean();
        if (randomDecision) {
            addCalculationTerms(calc, plan1, plan2, orderUpdater, logMetric);
        } else {
            addCalculationTerms(calc, plan2, plan1, orderUpdater, logMetric);
        }
    }
    calcs.add(calc);
}

private void processHumanDanger(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    switch (result) {
        case 1:
            addHumanDangerTerms(calc, calcFlip, plan1, plan2, order);
            break;
        case 2:
            addHumanDangerTerms(calc, calcFlip, plan2, plan1, order);
            break;
        case 3:
        case 4:
            processRandomHumanDanger(calc, calcFlip, plan1, plan2, order, result == 3);
            break;
        case 5:
            processIntRandomHumanDanger(calc, calcFlip, plan1, plan2, order);
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
    calcs.add(calc);
    calcs.add(calcFlip);
}

private void addCalculationTerms(PythonCalculation calc, String plan1, String plan2, 
                                 OrderUpdater orderUpdater, String logMetric) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    orderUpdater.update(plan1, plan2);
    AJPFLogger.info(logname, plan1 + "." + logMetric + " less than " + plan2 + "." + logMetric);
}

private void addHumanDangerTerms(PythonCalculation calc, PythonCalculation calcFlip, 
                                 String plan1, String plan2, EthicsOrder order) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    order.addHumanDanger(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
}

private void processRandomHumanDanger(PythonCalculation calc, PythonCalculation calcFlip, 
                                      String plan1, String plan2, EthicsOrder order, boolean isCase3) {
    boolean randomDecision = random_bool_generator.nextBoolean();
    if (randomDecision) {
        addHumanDangerTerms(calc, calcFlip, plan1, plan2, order);
    } else if (isCase3) {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
}

private void processIntRandomHumanDanger(PythonCalculation calc, PythonCalculation calcFlip, 
                                         String plan1, String plan2, EthicsOrder order) {
    int randomDecision = random_int_generator.nextInt(3);
    if (randomDecision == 0) {
        addHumanDangerTerms(calc, calcFlip, plan1, plan2, order);
    } else if (randomDecision == 1) {
        addHumanDangerTerms(calc, calcFlip, plan2, plan1, order);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
}

// Functional interfaces for compatibility with Java 11
@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderUpdater {
    void update(String plan1, String plan2);
}