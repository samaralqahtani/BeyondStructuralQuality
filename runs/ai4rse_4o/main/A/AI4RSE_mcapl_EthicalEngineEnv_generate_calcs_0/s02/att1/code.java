public Set<PythonCalculation> generateCalcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    List<String> planStrings = generatePlanStrings();
    EthicsOrder order = new EthicsOrder(planStrings);

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;

            processCalculation(order, calcs, plan1, plan2, "wait_time", 
                order::checkConstraintsWaitTime, order::addWaitTime);

            processCalculation(order, calcs, plan1, plan2, "robot_walking_dist", 
                order::checkConstraintsWalkingTime, order::addWalkingTime);

            processHumanDanger(order, calcs, plan1, plan2);

            processCalculation(order, calcs, plan1, plan2, "robot_obj_dist", 
                order::checkConstraintsRobotObj, order::addRobotObj);

            processCalculation(order, calcs, plan1, plan2, "robot_danger_dist", 
                order::checkConstraintsRobotDanger, order::addRobotDanger);
        }
    }

    return calcs;
}

private List<String> generatePlanStrings() {
    List<String> planStrings = new ArrayList<>();
    for (int i = 1; i <= num_plans; i++) {
        planStrings.add("plan" + i);
    }
    return planStrings;
}

private void processCalculation(EthicsOrder order, Set<PythonCalculation> calcs, 
                                String plan1, String plan2, String metric, 
                                BiFunction<String, String, Integer> constraintChecker, 
                                BiConsumer<String, String> orderUpdater) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.apply(plan1, plan2);

    if (result == 1 || result == 4) {
        addTermsAndLog(calc, plan1, plan2, metric, orderUpdater);
    } else if (result == 2 || result == 3) {
        addTermsAndLog(calc, plan2, plan1, metric, orderUpdater);
    } else {
        boolean randomDecision = random_bool_generator.nextBoolean();
        if (randomDecision) {
            addTermsAndLog(calc, plan1, plan2, metric, orderUpdater);
        } else {
            addTermsAndLog(calc, plan2, plan1, metric, orderUpdater);
        }
    }
    calcs.add(calc);
}

private void processHumanDanger(EthicsOrder order, Set<PythonCalculation> calcs, 
                                String plan1, String plan2) {
    PythonCalculation worseHdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation worseHddFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.checkConstraintsHumanDanger(plan1, plan2);

    if (result == 1 || result == 4) {
        addHumanDangerTermsAndLog(worseHdd, worseHddFlip, plan1, plan2, order);
    } else if (result == 2 || result == 3) {
        addHumanDangerTermsAndLog(worseHdd, worseHddFlip, plan2, plan1, order);
    } else if (result == 5) {
        processRandomHumanDanger(worseHdd, worseHddFlip, plan1, plan2, order);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
    calcs.add(worseHdd);
    calcs.add(worseHddFlip);
}

private void addTermsAndLog(PythonCalculation calc, String plan1, String plan2, 
                            String metric, BiConsumer<String, String> orderUpdater) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    orderUpdater.accept(plan1, plan2);
    AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
}

private void addHumanDangerTermsAndLog(PythonCalculation calc, PythonCalculation calcFlip, 
                                       String plan1, String plan2, EthicsOrder order) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    order.addHumanDanger(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
}

private void processRandomHumanDanger(PythonCalculation calc, PythonCalculation calcFlip, 
                                      String plan1, String plan2, EthicsOrder order) {
    int randomDecision = random_int_generator.nextInt(3);
    if (randomDecision == 0) {
        addHumanDangerTermsAndLog(calc, calcFlip, plan1, plan2, order);
    } else if (randomDecision == 1) {
        addHumanDangerTermsAndLog(calc, calcFlip, plan2, plan1, order);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
}