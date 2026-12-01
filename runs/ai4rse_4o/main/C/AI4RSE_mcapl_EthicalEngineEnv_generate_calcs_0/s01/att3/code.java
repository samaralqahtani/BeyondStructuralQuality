public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    ArrayList<String> planStrings = generatePlanStrings();
    EthicsOrder order = new EthicsOrder(planStrings);

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;

            processMetric(calcs, order, plan1, plan2, "wait_time",
                order::check_constraints_wait_time, order::addWaitTime);

            processMetric(calcs, order, plan1, plan2, "robot_walking_dist",
                order::check_constraints_walking_time, order::addWalkingTime);

            processHumanDanger(calcs, order, plan1, plan2);

            processMetric(calcs, order, plan1, plan2, "robot_obj_dist",
                order::check_constraints_robot_obj, order::addRobotObj);

            processMetric(calcs, order, plan1, plan2, "robot_danger_dist",
                order::check_constraints_robot_danger, order::addRobotDanger);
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

private void processMetric(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2,
                           String metric, ConstraintChecker constraintChecker, ConstraintAdder constraintAdder) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.check(plan1, plan2);

    switch (result) {
        case 1, 4 -> {
            addCalculationTerms(calc, plan1, plan2, constraintAdder);
            logCalculation(plan1, plan2, metric);
        }
        case 2, 3 -> {
            addCalculationTerms(calc, plan2, plan1, constraintAdder);
            logCalculation(plan2, plan1, metric);
        }
        default -> processRandomCalculation(calc, plan1, plan2, constraintAdder, metric);
    }

    calcs.add(calc);
}

private void processHumanDanger(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    switch (result) {
        case 1, 4 -> {
            addHumanDangerTerms(calc, calcFlip, plan1, plan2, order::addHumanDanger);
            logHumanDanger(plan1, plan2);
        }
        case 2, 3 -> {
            addHumanDangerTerms(calc, calcFlip, plan2, plan1, order::addHumanDanger);
            logHumanDanger(plan2, plan1);
        }
        case 5 -> processRandomHumanDanger(calc, calcFlip, plan1, plan2, order::addHumanDanger);
        default -> logCloseDistance(plan1, plan2, "human_danger_dist");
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
    if (random_bool_generator.nextBoolean()) {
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
    switch (random_int_generator.nextInt(3)) {
        case 0 -> {
            addHumanDangerTerms(calc, calcFlip, plan1, plan2, constraintAdder);
            logHumanDanger(plan1, plan2);
        }
        case 1 -> {
            addHumanDangerTerms(calc, calcFlip, plan2, plan1, constraintAdder);
            logHumanDanger(plan2, plan1);
        }
        default -> logCloseDistance(plan1, plan2, "human_danger_dist");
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