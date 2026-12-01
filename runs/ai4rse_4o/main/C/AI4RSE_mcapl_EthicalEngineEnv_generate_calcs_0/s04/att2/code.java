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

            processHumanDangerCalculation(calcs, order, plan1, plan2);

            processRobotCalculation(calcs, order, plan1, plan2, "robot_obj_dist", 
                (p1, p2) -> order.check_constraints_robot_obj(p1, p2), 
                (p1, p2) -> order.addRobotObj(p1, p2));

            processRobotCalculation(calcs, order, plan1, plan2, "robot_danger_dist", 
                (p1, p2) -> order.check_constraints_robot_danger(p1, p2), 
                (p1, p2) -> order.addRobotDanger(p1, p2));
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
                                ConstraintAdder constraintAdder, String logMetric) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.check(plan1, plan2);

    if (result == 1 || result == 4) {
        addCalculationTerms(calc, plan1, plan2, constraintAdder, logMetric);
    } else if (result == 2 || result == 3) {
        addCalculationTerms(calc, plan2, plan1, constraintAdder, logMetric);
    } else {
        boolean randomDecision = random_bool_generator.nextBoolean();
        if (randomDecision) {
            addCalculationTerms(calc, plan1, plan2, constraintAdder, logMetric);
        } else {
            addCalculationTerms(calc, plan2, plan1, constraintAdder, logMetric);
        }
    }
    calcs.add(calc);
}

private void processHumanDangerCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    if (result == 1 || result == 4) {
        addHumanDangerTerms(calc, calcFlip, plan1, plan2, order::addHumanDanger);
    } else if (result == 2 || result == 3) {
        addHumanDangerTerms(calc, calcFlip, plan2, plan1, order::addHumanDanger);
    } else if (result == 5) {
        processRandomHumanDanger(calc, calcFlip, plan1, plan2, order::addHumanDanger);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
    calcs.add(calc);
    calcs.add(calcFlip);
}

private void processRobotCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2, 
                                     String metric, ConstraintChecker constraintChecker, 
                                     ConstraintAdder constraintAdder) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + metric + "_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + metric + "_"));
    int result = constraintChecker.check(plan1, plan2);

    if (result == 1 || result == 4) {
        addRobotTerms(calc, calcFlip, plan1, plan2, constraintAdder, metric);
    } else if (result == 2 || result == 3) {
        addRobotTerms(calc, calcFlip, plan2, plan1, constraintAdder, metric);
    } else if (result == 5) {
        processRandomRobotTerms(calc, calcFlip, plan1, plan2, constraintAdder, metric);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }
    calcs.add(calc);
    calcs.add(calcFlip);
}

private void addCalculationTerms(PythonCalculation calc, String plan1, String plan2, 
                                 ConstraintAdder constraintAdder, String metric) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    constraintAdder.add(plan1, plan2);
    AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
}

private void addHumanDangerTerms(PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2, 
                                 ConstraintAdder constraintAdder) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    constraintAdder.add(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
}

private void processRandomHumanDanger(PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2, 
                                      ConstraintAdder constraintAdder) {
    int randomDecision = random_int_generator.nextInt(3);
    if (randomDecision == 0) {
        addHumanDangerTerms(calc, calcFlip, plan1, plan2, constraintAdder);
    } else if (randomDecision == 1) {
        addHumanDangerTerms(calc, calcFlip, plan2, plan1, constraintAdder);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
}

private void addRobotTerms(PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2, 
                           ConstraintAdder constraintAdder, String metric) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    constraintAdder.add(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
}

private void processRandomRobotTerms(PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2, 
                                     ConstraintAdder constraintAdder, String metric) {
    int randomDecision = random_int_generator.nextInt(3);
    if (randomDecision == 0) {
        addRobotTerms(calc, calcFlip, plan1, plan2, constraintAdder, metric);
    } else if (randomDecision == 1) {
        addRobotTerms(calc, calcFlip, plan2, plan1, constraintAdder, metric);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }
}

@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface ConstraintAdder {
    void add(String plan1, String plan2);
}