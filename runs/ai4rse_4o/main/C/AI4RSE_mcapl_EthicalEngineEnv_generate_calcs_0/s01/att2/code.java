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
                (p1, p2) -> order.addWaitTime(p1, p2));

            processCalculation(calcs, order, plan1, plan2, "robot_walking_dist",
                (p1, p2) -> order.check_constraints_walking_time(p1, p2),
                (p1, p2) -> order.addWalkingTime(p1, p2));

            processHumanDanger(calcs, order, plan1, plan2);

            processCalculation(calcs, order, plan1, plan2, "robot_obj_dist",
                (p1, p2) -> order.check_constraints_robot_obj(p1, p2),
                (p1, p2) -> order.addRobotObj(p1, p2));

            processCalculation(calcs, order, plan1, plan2, "robot_danger_dist",
                (p1, p2) -> order.check_constraints_robot_danger(p1, p2),
                (p1, p2) -> order.addRobotDanger(p1, p2));
        }
    }

    return calcs;
}

private ArrayList<String> generatePlanStrings() {
    ArrayList<String> planStrings = new ArrayList<>();
    for (int i = 1; i <= num_plans; i++) {
        planStrings.add("plan" + i);
    }
    return planStrings;
}

private void processCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2,
                                String metric, ConstraintChecker constraintChecker, ConstraintAdder constraintAdder) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.check(plan1, plan2);

    if (result == 1 || result == 4) {
        addCalculationTerms(calc, plan1, plan2, constraintAdder);
        logCalculation(plan1, plan2, metric);
    } else if (result == 2 || result == 3) {
        addCalculationTerms(calc, plan2, plan1, constraintAdder);
        logCalculation(plan2, plan1, metric);
    } else {
        processRandomCalculation(calc, plan1, plan2, constraintAdder, metric);
    }

    calcs.add(calc);
}

private void processHumanDanger(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    if (result == 1 || result == 4) {
        addHumanDangerTerms(calc, calcFlip, plan1, plan2, order::addHumanDanger);
        logHumanDanger(plan1, plan2);
    } else if (result == 2 || result == 3) {
        addHumanDangerTerms(calc, calcFlip, plan2, plan1, order::addHumanDanger);
        logHumanDanger(plan2, plan1);
    } else if (result == 5) {
        processRandomHumanDanger(calc, calcFlip, plan1, plan2, order::addHumanDanger);
    } else {
        logCloseDistance(plan1, plan2, "human_danger_dist");
    }

    calcs.add(calc);
    calcs.add(calcFlip);
}

private void addCalculationTerms(PythonCalculation calc, String plan1, String plan2, ConstraintAdder constraintAdder) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    constraintAdder.add(plan1, plan2);
}

private void processRandomCalculation(PythonCalculation calc, String plan1, String plan2,
                                      ConstraintAdder constraintAdder, String metric) {
    boolean randomChoice = random_bool_generator.nextBoolean();
    if (randomChoice) {
        addCalculationTerms(calc, plan1, plan2, constraintAdder);
        logCalculation(plan1, plan2, metric);
    } else {
        addCalculationTerms(calc, plan2, plan1, constraintAdder);
        logCalculation(plan2, plan1, metric);
    }
}

private void addHumanDangerTerms(PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2,
                                 ConstraintAdder constraintAdder) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    constraintAdder.add(plan1, plan2);
}

private void processRandomHumanDanger(PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2,
                                      ConstraintAdder constraintAdder) {
    int randomChoice = random_int_generator.nextInt(3);
    if (randomChoice == 0) {
        addHumanDangerTerms(calc, calcFlip, plan1, plan2, constraintAdder);
        logHumanDanger(plan1, plan2);
    } else if (randomChoice == 1) {
        addHumanDangerTerms(calc, calcFlip, plan2, plan1, constraintAdder);
        logHumanDanger(plan2, plan1);
    } else {
        logCloseDistance(plan1, plan2, "human_danger_dist");
    }
}

private void logCalculation(String plan1, String plan2, String metric) {
    AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
}

private void logHumanDanger(String plan1, String plan2) {
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
}

private void logCloseDistance(String plan1, String plan2, String metric) {
    AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
}

@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface ConstraintAdder {
    void add(String plan1, String plan2);
}