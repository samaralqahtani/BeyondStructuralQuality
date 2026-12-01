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
            processRobotObjCalculation(calcs, order, plan1, plan2);
            processRobotDangerCalculation(calcs, order, plan1, plan2);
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
                                BiConsumer<String, String> constraintAdder) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.apply(plan1, plan2);

    if (result == 1 || result == 4) {
        addCalculationTerms(calc, plan1, plan2, constraintAdder);
    } else if (result == 2 || result == 3) {
        addCalculationTerms(calc, plan2, plan1, constraintAdder);
    } else {
        boolean randomChoice = random_bool_generator.nextBoolean();
        if (randomChoice) {
            addCalculationTerms(calc, plan1, plan2, constraintAdder);
        } else {
            addCalculationTerms(calc, plan2, plan1, constraintAdder);
        }
    }
    calcs.add(calc);
}

private void processHumanDangerCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    processComplexCalculation(calcs, order, plan1, plan2, result, calc, calcFlip, order::addHumanDanger, "human_danger_dist");
}

private void processRobotObjCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
    int result = order.check_constraints_robot_obj(plan1, plan2);

    processComplexCalculation(calcs, order, plan1, plan2, result, calc, calcFlip, order::addRobotObj, "robot_obj_dist");
}

private void processRobotDangerCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
    int result = order.check_constraints_robot_danger(plan1, plan2);

    processComplexCalculation(calcs, order, plan1, plan2, result, calc, calcFlip, order::addRobotDanger, "robot_danger_dist");
}

private void processComplexCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2, 
                                       int result, PythonCalculation calc, PythonCalculation calcFlip, 
                                       BiConsumer<String, String> constraintAdder, String metric) {
    if (result == 1) {
        addCalculationTerms(calc, plan1, plan2, constraintAdder);
        addCalculationTerms(calcFlip, plan2, plan1, constraintAdder);
        calcs.add(calc);
        calcs.add(calcFlip);
        AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
    } else if (result == 2) {
        addCalculationTerms(calc, plan2, plan1, constraintAdder);
        addCalculationTerms(calcFlip, plan1, plan2, constraintAdder);
        calcs.add(calc);
        calcs.add(calcFlip);
        AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
    } else if (result == 3 || result == 4) {
        boolean randomChoice = random_bool_generator.nextBoolean();
        if (randomChoice) {
            addCalculationTerms(calc, plan1, plan2, constraintAdder);
            addCalculationTerms(calcFlip, plan2, plan1, constraintAdder);
            calcs.add(calc);
            calcs.add(calcFlip);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
        }
    } else if (result == 5) {
        int randomChoice = random_int_generator.nextInt(3);
        if (randomChoice == 0) {
            addCalculationTerms(calc, plan1, plan2, constraintAdder);
            addCalculationTerms(calcFlip, plan2, plan1, constraintAdder);
            calcs.add(calc);
            calcs.add(calcFlip);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
        } else if (randomChoice == 1) {
            addCalculationTerms(calc, plan2, plan1, constraintAdder);
            addCalculationTerms(calcFlip, plan1, plan2, constraintAdder);
            calcs.add(calc);
            calcs.add(calcFlip);
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
        }
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }
}

private void addCalculationTerms(PythonCalculation calc, String plan1, String plan2, BiConsumer<String, String> constraintAdder) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    constraintAdder.accept(plan1, plan2);
}