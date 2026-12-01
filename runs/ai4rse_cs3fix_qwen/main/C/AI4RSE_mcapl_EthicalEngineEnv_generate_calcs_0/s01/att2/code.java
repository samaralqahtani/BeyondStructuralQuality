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
        for (int j=i + 1; j <= num_plans; j++) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            // Handle wait time comparisons
            handlePairwiseComparison(calcs, order, plan1_string, plan2_string, 
                "wait_time", "plan1.wait_timeLTplan2.wait_time", 
                (p1, p2) -> order.check_constraints_wait_time(p1, p2),
                order::addWaitTime,
                (p1, p2) -> p1 + ".wait time less than " + p2 + ".wait time");
                
            // Handle walking distance comparisons
            handlePairwiseComparison(calcs, order, plan1_string, plan2_string,
                "walking_dist", "plan1.robot_walking_distLTplan2.robot_walking_dist",
                (p1, p2) -> order.check_constraints_walking_time(p1, p2),
                order::addWalkingTime,
                (p1, p2) -> p1 + ".robot_walking_dist less than " + p2 + ".walking_dist");
                
            // Handle human danger comparisons
            handleComplexComparison(calcs, order, plan1_string, plan2_string,
                "human_danger_dist", "much_worse_plan1_plan2_human_danger_dist_", "much_worse_plan2_plan1_human_danger_dist_",
                (p1, p2) -> order.check_constraints_human_danger(p1, p2),
                order::addHumanDanger);
                
            // Handle robot object comparisons
            handleComplexComparison(calcs, order, plan1_string, plan2_string,
                "robot_obj_dist", "much_worse_plan1_plan2_robot_obj_dist_", "much_worse_plan2_plan1_robot_obj_dist_",
                (p1, p2) -> order.check_constraints_robot_obj(p1, p2),
                order::addRobotObj);
                
            // Handle robot danger comparisons
            handleComplexComparison(calcs, order, plan1_string, plan2_string,
                "robot_danger_dist", "much_worse_plan1_plan2_robot_danger_dist_", "much_worse_plan2_plan1_robot_danger_dist_",
                (p1, p2) -> order.check_constraints_robot_danger(p1, p2),
                order::addRobotDanger);
        }
    }

    return calcs;
}

@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderAdder {
    void add(String plan1, String plan2);
}

@FunctionalInterface
private interface LogMessageGenerator {
    String generate(String plan1, String plan2);
}

private void handlePairwiseComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2, String type, String literalName,
        ConstraintChecker checker, OrderAdder adder, LogMessageGenerator logger) {
    
    PythonCalculation calc = new PythonCalculation(new Literal(literalName));
    int result = checker.check(plan1, plan2);
    
    if (result == 1 || result == 4) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        adder.add(plan1, plan2);
        AJPFLogger.info(logname, logger.generate(plan1, plan2));
    } else if (result == 2 || result == 3) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        adder.add(plan2, plan1);
        AJPFLogger.info(logname, logger.generate(plan2, plan1));
    } else {
        boolean firstLess = random_bool_generator.nextBoolean();
        String lesser = firstLess ? plan1 : plan2;
        String greater = firstLess ? plan2 : plan1;
        calc.addTerm(new Literal(lesser));
        calc.addTerm(new Literal(greater));
        adder.add(lesser, greater);
        AJPFLogger.info(logname, logger.generate(lesser, greater));
    }
    calcs.add(calc);
}

private void handleComplexComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2, String metricType, String literal1, String literal2,
        ConstraintChecker checker, OrderAdder adder) {
    
    int result = checker.check(plan1, plan2);
    String logPrefix = "much_worse(";
    String logSuffix = ", '" + metricType + "')";
    
    if (result == 1) {
        addComplexComparison(calcs, order, plan1, plan2, literal1, literal2, adder, logPrefix + plan1 + ", " + plan2 + logSuffix);
    } else if (result == 2) {
        addComplexComparison(calcs, order, plan2, plan1, literal1, literal2, adder, logPrefix + plan2 + ", " + plan1 + logSuffix);
    } else if (result == 3 || result == 4) {
        boolean firstWorse = random_bool_generator.nextBoolean();
        String worsePlan = result == 3 ? plan2 : plan1;
        String betterPlan = result == 3 ? plan1 : plan2;
        if (firstWorse) {
            addComplexComparison(calcs, order, worsePlan, betterPlan, literal1, literal2, adder, logPrefix + worsePlan + ", " + betterPlan + logSuffix);
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metricType);
        }
    } else if (result == 5) {
        int choice = random_int_generator.nextInt(3);
        if (choice == 0) {
            addComplexComparison(calcs, order, plan1, plan2, literal1, literal2, adder, logPrefix + plan1 + ", " + plan2 + logSuffix);
        } else if (choice == 1) {
            addComplexComparison(calcs, order, plan2, plan1, literal1, literal2, adder, logPrefix + plan2 + ", " + plan1 + logSuffix);
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metricType);
        }
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metricType);
    }
}

private void addComplexComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String worsePlan, String betterPlan, String literal1, String literal2,
        OrderAdder adder, String logMessage) {
    
    PythonCalculation worse = new PythonCalculation(new Literal(literal1));
    PythonCalculation worseFlip = new PythonCalculation(new Literal(literal2));
    
    worse.addTerm(new Literal(worsePlan));
    worse.addTerm(new Literal(betterPlan));
    worseFlip.addTerm(new Literal(betterPlan));
    worseFlip.addTerm(new Literal(worsePlan));
    
    adder.add(worsePlan, betterPlan);
    AJPFLogger.info(logname, logMessage);
    calcs.add(worse);
    calcs.add(worseFlip);
}