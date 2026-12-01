public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    ArrayList<String> planStrings = generatePlanStrings();
    EthicsOrder order = new EthicsOrder(planStrings);

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;

            processCalculation(calcs, order, plan1, plan2, "wait_time", 
                order::check_constraints_wait_time, order::addWaitTime);

            processCalculation(calcs, order, plan1, plan2, "robot_walking_dist", 
                order::check_constraints_walking_time, order::addWalkingTime);

            processHumanDangerCalculation(calcs, order, plan1, plan2);

            processCalculationWithRandomness(calcs, order, plan1, plan2, "robot_obj_dist", 
                order::check_constraints_robot_obj, order::addRobotObj);

            processCalculationWithRandomness(calcs, order, plan1, plan2, "robot_danger_dist", 
                order::check_constraints_robot_danger, order::addRobotDanger);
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
                                String metric, BiFunction<String, String, Integer> constraintChecker, 
                                BiConsumer<String, String> orderUpdater) {
    PythonCalculation calculation = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.apply(plan1, plan2);

    if (result == 1 || result == 4) {
        addTermsAndLog(calculation, plan1, plan2, metric, orderUpdater);
    } else if (result == 2 || result == 3) {
        addTermsAndLog(calculation, plan2, plan1, metric, orderUpdater);
    } else {
        handleRandomOrder(calculation, plan1, plan2, metric, orderUpdater);
    }

    calcs.add(calculation);
}

private void processCalculationWithRandomness(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2, 
                                              String metric, BiFunction<String, String, Integer> constraintChecker, 
                                              BiConsumer<String, String> orderUpdater) {
    PythonCalculation calculation = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + metric + "_"));
    PythonCalculation calculationFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + metric + "_"));
    int result = constraintChecker.apply(plan1, plan2);

    switch (result) {
        case 1:
            addTermsAndLog(calculation, calculationFlip, plan1, plan2, metric, orderUpdater);
            break;
        case 2:
            addTermsAndLog(calculation, calculationFlip, plan2, plan1, metric, orderUpdater);
            break;
        case 3:
        case 4:
            handleRandomOrderWithFlip(calculation, calculationFlip, plan1, plan2, metric, orderUpdater);
            break;
        case 5:
            handleRandomIntOrderWithFlip(calculation, calculationFlip, plan1, plan2, metric, orderUpdater);
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }

    calcs.add(calculation);
    calcs.add(calculationFlip);
}

private void processHumanDangerCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calculation = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calculationFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    switch (result) {
        case 1:
            addTermsAndLog(calculation, calculationFlip, plan1, plan2, "human_danger_dist", order::addHumanDanger);
            break;
        case 2:
            addTermsAndLog(calculation, calculationFlip, plan2, plan1, "human_danger_dist", order::addHumanDanger);
            break;
        case 3:
        case 4:
            handleRandomOrderWithFlip(calculation, calculationFlip, plan1, plan2, "human_danger_dist", order::addHumanDanger);
            break;
        case 5:
            handleRandomIntOrderWithFlip(calculation, calculationFlip, plan1, plan2, "human_danger_dist", order::addHumanDanger);
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }

    calcs.add(calculation);
    calcs.add(calculationFlip);
}

private void addTermsAndLog(PythonCalculation calculation, String plan1, String plan2, String metric, 
                            BiConsumer<String, String> orderUpdater) {
    calculation.addTerm(new Literal(plan1));
    calculation.addTerm(new Literal(plan2));
    orderUpdater.accept(plan1, plan2);
    AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
}

private void addTermsAndLog(PythonCalculation calculation, PythonCalculation calculationFlip, String plan1, String plan2, 
                            String metric, BiConsumer<String, String> orderUpdater) {
    calculation.addTerm(new Literal(plan1));
    calculation.addTerm(new Literal(plan2));
    calculationFlip.addTerm(new Literal(plan2));
    calculationFlip.addTerm(new Literal(plan1));
    orderUpdater.accept(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
}

private void handleRandomOrder(PythonCalculation calculation, String plan1, String plan2, String metric, 
                               BiConsumer<String, String> orderUpdater) {
    if (random_bool_generator.nextBoolean()) {
        addTermsAndLog(calculation, plan1, plan2, metric, orderUpdater);
    } else {
        addTermsAndLog(calculation, plan2, plan1, metric, orderUpdater);
    }
}

private void handleRandomOrderWithFlip(PythonCalculation calculation, PythonCalculation calculationFlip, String plan1, 
                                       String plan2, String metric, BiConsumer<String, String> orderUpdater) {
    if (random_bool_generator.nextBoolean()) {
        addTermsAndLog(calculation, calculationFlip, plan1, plan2, metric, orderUpdater);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }
}

private void handleRandomIntOrderWithFlip(PythonCalculation calculation, PythonCalculation calculationFlip, String plan1, 
                                          String plan2, String metric, BiConsumer<String, String> orderUpdater) {
    int randomChoice = random_int_generator.nextInt(3);
    if (randomChoice == 0) {
        addTermsAndLog(calculation, calculationFlip, plan1, plan2, metric, orderUpdater);
    } else if (randomChoice == 1) {
        addTermsAndLog(calculation, calculationFlip, plan2, plan1, metric, orderUpdater);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }
}