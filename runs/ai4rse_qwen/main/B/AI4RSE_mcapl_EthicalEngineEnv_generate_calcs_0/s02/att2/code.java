public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
    
    ArrayList<String> strings = new ArrayList<String>();
    for (int i=1; i <= num_plans; i++) {
        String plan_string = "plan" + i;
        strings.add(plan_string);
    }
    
    EthicsOrder order = new EthicsOrder(strings);
    
    // Generate all pairwise comparisons
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            // Handle wait time comparisons
            handlePlanComparison(calcs, order, plan1_string, plan2_string, 
                () -> order.check_constraints_wait_time(plan1_string, plan2_string),
                (p1, p2) -> {
                    PythonCalculation calc = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
                    calc.addTerm(new Literal(p1));
                    calc.addTerm(new Literal(p2));
                    return calc;
                },
                (p1, p2) -> order.addWaitTime(p1, p2),
                (p1, p2) -> AJPFLogger.info(logname, p1 + ".wait time less than " + p2 + ".wait time")
            );
            
            // Handle walking distance comparisons
            handlePlanComparison(calcs, order, plan1_string, plan2_string,
                () -> order.check_constraints_walking_time(plan1_string, plan2_string),
                (p1, p2) -> {
                    PythonCalculation calc = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
                    calc.addTerm(new Literal(p1));
                    calc.addTerm(new Literal(p2));
                    return calc;
                },
                (p1, p2) -> order.addWalkingTime(p1, p2),
                (p1, p2) -> AJPFLogger.info(logname, p1 + ".robot_walking_dist less than " + p2 + ".walking_dist")
            );
            
            // Handle human danger comparisons
            handleComplexComparison(calcs, order, plan1_string, plan2_string,
                () -> order.check_constraints_human_danger(plan1_string, plan2_string),
                "human_danger_dist",
                (p1, p2) -> order.addHumanDanger(p1, p2)
            );
            
            // Handle robot object distance comparisons
            handleComplexComparison(calcs, order, plan1_string, plan2_string,
                () -> order.check_constraints_robot_obj(plan1_string, plan2_string),
                "robot_obj_dist",
                (p1, p2) -> order.addRobotObj(p1, p2)
            );
            
            // Handle robot danger comparisons
            handleComplexComparison(calcs, order, plan1_string, plan2_string,
                () -> order.check_constraints_robot_danger(plan1_string, plan2_string),
                "robot_danger_dist",
                (p1, p2) -> order.addRobotDanger(p1, p2)
            );
        }
    }

    return calcs;
}

@FunctionalInterface
private interface IntSupplier {
    int getAsInt();
}

@FunctionalInterface
private interface CalculationFactory {
    PythonCalculation create(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderUpdater {
    void update(String plan1, String plan2);
}

@FunctionalInterface
private interface LoggerAction {
    void log(String plan1, String plan2);
}

private void handlePlanComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1_string, String plan2_string, 
        IntSupplier constraintChecker,
        CalculationFactory calcFactory,
        OrderUpdater orderUpdater,
        LoggerAction logger) {
    
    int result = constraintChecker.getAsInt();
    PythonCalculation calc = calcFactory.create(plan1_string, plan2_string);
    
    if (result == 1 || result == 4) {
        calc.addTerm(new Literal(plan1_string));
        calc.addTerm(new Literal(plan2_string));
        orderUpdater.update(plan1_string, plan2_string);
        logger.log(plan1_string, plan2_string);
    } else if (result == 2 || result == 3) {
        calc.addTerm(new Literal(plan2_string));
        calc.addTerm(new Literal(plan1_string));
        orderUpdater.update(plan2_string, plan1_string);
        logger.log(plan2_string, plan1_string);
    } else {
        boolean randomChoice = random_bool_generator.nextBoolean();
        if (randomChoice) {
            calc.addTerm(new Literal(plan1_string));
            calc.addTerm(new Literal(plan2_string));
            orderUpdater.update(plan1_string, plan2_string);
            logger.log(plan1_string, plan2_string);
        } else {
            calc.addTerm(new Literal(plan2_string));
            calc.addTerm(new Literal(plan1_string));
            orderUpdater.update(plan2_string, plan1_string);
            logger.log(plan2_string, plan1_string);
        }
    }
    calcs.add(calc);
}

private void handleComplexComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1_string, String plan2_string,
        IntSupplier constraintChecker,
        String comparisonType,
        OrderUpdater orderUpdater) {
    
    int result = constraintChecker.getAsInt();
    
    PythonCalculation worse_calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + comparisonType + "_"));
    PythonCalculation worse_calc_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + comparisonType + "_"));
    
    switch (result) {
        case 1:
            worse_calc.addTerm(new Literal(plan1_string));
            worse_calc.addTerm(new Literal(plan2_string));
            worse_calc_flip.addTerm(new Literal(plan2_string));
            worse_calc_flip.addTerm(new Literal(plan1_string));
            AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", '" + comparisonType + "')");
            calcs.add(worse_calc);
            calcs.add(worse_calc_flip);
            orderUpdater.update(plan1_string, plan2_string);
            break;
            
        case 2:
            worse_calc.addTerm(new Literal(plan2_string));
            worse_calc.addTerm(new Literal(plan1_string));
            worse_calc_flip.addTerm(new Literal(plan1_string));
            worse_calc_flip.addTerm(new Literal(plan2_string));
            AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", '" + comparisonType + "')");
            calcs.add(worse_calc);
            calcs.add(worse_calc_flip);
            orderUpdater.update(plan2_string, plan1_string);
            break;
            
        case 3:
            if (random_bool_generator.nextBoolean()) {
                worse_calc.addTerm(new Literal(plan2_string));
                worse_calc.addTerm(new Literal(plan1_string));
                worse_calc_flip.addTerm(new Literal(plan1_string));
                worse_calc_flip.addTerm(new Literal(plan2_string));
                AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", '" + comparisonType + "')");
                calcs.add(worse_calc);
                calcs.add(worse_calc_flip);
                orderUpdater.update(plan2_string, plan1_string);
            } else {
                AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + comparisonType);
            }
            break;
            
        case 4:
            if (random_bool_generator.nextBoolean()) {
                worse_calc.addTerm(new Literal(plan1_string));
                worse_calc.addTerm(new Literal(plan2_string));
                worse_calc_flip.addTerm(new Literal(plan2_string));
                worse_calc_flip.addTerm(new Literal(plan1_string));
                AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", '" + comparisonType + "')");
                calcs.add(worse_calc);
                calcs.add(worse_calc_flip);
                orderUpdater.update(plan1_string, plan2_string);
            } else {
                AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + comparisonType);
            }
            break;
            
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                worse_calc.addTerm(new Literal(plan1_string));
                worse_calc.addTerm(new Literal(plan2_string));
                worse_calc_flip.addTerm(new Literal(plan2_string));
                worse_calc_flip.addTerm(new Literal(plan1_string));
                AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", '" + comparisonType + "')");
                calcs.add(worse_calc);
                calcs.add(worse_calc_flip);
                orderUpdater.update(plan1_string, plan2_string);
            } else if (choice == 1) {
                worse_calc.addTerm(new Literal(plan2_string));
                worse_calc.addTerm(new Literal(plan1_string));
                worse_calc_flip.addTerm(new Literal(plan1_string));
                worse_calc_flip.addTerm(new Literal(plan2_string));
                AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", '" + comparisonType + "')");
                calcs.add(worse_calc);
                calcs.add(worse_calc_flip);
                orderUpdater.update(plan2_string, plan1_string);
            } else {
                AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + comparisonType);
            }
            break;
            
        default:
            AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + comparisonType);
            break;
    }
}