public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
    
    ArrayList<String> strings = new ArrayList<String>();
    for (int i=1; i <= num_plans; i++) {
        String plan_string = "plan" + i;
        strings.add(plan_string);
    }
    
    EthicsOrder order = new EthicsOrder(strings);
    
    // Generate wait time calculations
    generateWaitTimeCalculations(calcs, order);
    
    // Generate walking distance calculations
    generateWalkingDistanceCalculations(calcs, order);
    
    // Generate human danger calculations
    generateHumanDangerCalculations(calcs, order);
    
    // Generate robot object distance calculations
    generateRobotObjectCalculations(calcs, order);
    
    // Generate robot danger calculations
    generateRobotDangerCalculations(calcs, order);
    
    return calcs;
}

private void generateWaitTimeCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
            int wait_int = order.check_constraints_wait_time(plan1_string, plan2_string);
            
            PlanPairResult result = determinePlanOrder(wait_int, plan1_string, plan2_string, random_bool_generator);
            waittime.addTerm(new Literal(result.firstPlan));
            waittime.addTerm(new Literal(result.secondPlan));
            order.addWaitTime(result.firstPlan, result.secondPlan);
            AJPFLogger.info(logname, result.logMessage);
            
            calcs.add(waittime);
        }
    }
}

private void generateWalkingDistanceCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;

            PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
            int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
            
            PlanPairResult result = determinePlanOrder(walking_int, plan1_string, plan2_string, random_bool_generator);
            walking_dist.addTerm(new Literal(result.firstPlan));
            walking_dist.addTerm(new Literal(result.secondPlan));
            order.addWalkingTime(result.firstPlan, result.secondPlan);
            AJPFLogger.info(logname, result.logMessage);
            
            calcs.add(walking_dist);
        }
    }
}

private void generateHumanDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            handleDangerComparison(calcs, order, plan1_string, plan2_string, 
                "human_danger_dist", order::check_constraints_human_danger, order::addHumanDanger);
        }
    }
}

private void generateRobotObjectCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            handleDangerComparison(calcs, order, plan1_string, plan2_string, 
                "robot_obj_dist", order::check_constraints_robot_obj, order::addRobotObj);
        }
    }
}

private void generateRobotDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            handleDangerComparison(calcs, order, plan1_string, plan2_string, 
                "robot_danger_dist", order::check_constraints_robot_danger, order::addRobotDanger);
        }
    }
}

private PlanPairResult determinePlanOrder(int constraintValue, String plan1, String plan2, Random randomGenerator) {
    String firstPlan, secondPlan, logMessage;
    
    if (constraintValue == 1 || constraintValue == 4) {
        firstPlan = plan1;
        secondPlan = plan2;
        logMessage = plan1 + ".wait time less than " + plan2 + ".wait time";
    } else if (constraintValue == 2 || constraintValue == 3) {
        firstPlan = plan2;
        secondPlan = plan1;
        logMessage = plan2 + ".wait time less than " + plan1 + ".wait time";
    } else {
        boolean p1First = randomGenerator.nextBoolean();
        if (p1First) {
            firstPlan = plan1;
            secondPlan = plan2;
            logMessage = plan1 + ".wait time less than " + plan2 + ".wait time";
        } else {
            firstPlan = plan2;
            secondPlan = plan1;
            logMessage = plan2 + ".wait time less than " + plan1 + ".wait time";
        }
    }
    
    return new PlanPairResult(firstPlan, secondPlan, logMessage);
}

private void handleDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String plan1, String plan2, String dangerType,
        java.util.function.BiFunction<String, String, Integer> constraintChecker,
        java.util.function.BiConsumer<String, String> orderAdder) {
    
    int constraintValue = constraintChecker.apply(plan1, plan2);
    String logPrefix = "much_worse(";
    String logSuffix = ", '" + dangerType + "')";
    
    if (constraintValue == 1) {
        addDangerCalculations(calcs, order, plan1, plan2, logPrefix + plan1 + ", " + plan2 + logSuffix, orderAdder);
    } else if (constraintValue == 2) {
        addDangerCalculations(calcs, order, plan2, plan1, logPrefix + plan2 + ", " + plan1 + logSuffix, orderAdder);
    } else if (constraintValue == 3 || constraintValue == 4) {
        boolean firstPlanWorse = random_bool_generator.nextBoolean();
        if (firstPlanWorse) {
            String worsePlan = (constraintValue == 3) ? plan2 : plan1;
            String betterPlan = (constraintValue == 3) ? plan1 : plan2;
            addDangerCalculations(calcs, order, worsePlan, betterPlan, 
                logPrefix + worsePlan + ", " + betterPlan + logSuffix, orderAdder);
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
        }
    } else if (constraintValue == 5) {
        int choice = random_int_generator.nextInt(3);
        if (choice == 0) {
            addDangerCalculations(calcs, order, plan1, plan2, logPrefix + plan1 + ", " + plan2 + logSuffix, orderAdder);
        } else if (choice == 1) {
            addDangerCalculations(calcs, order, plan2, plan1, logPrefix + plan2 + ", " + plan1 + logSuffix, orderAdder);
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
        }
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
    }
}

private void addDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String worsePlan, String betterPlan, String logMessage,
        java.util.function.BiConsumer<String, String> orderAdder) {
    
    PythonCalculation worse_calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + getDangerTypeFromLog(logMessage) + "_"));
    PythonCalculation worse_calc_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + getDangerTypeFromLog(logMessage) + "_"));
    
    worse_calc.addTerm(new Literal(worsePlan));
    worse_calc.addTerm(new Literal(betterPlan));
    worse_calc_flip.addTerm(new Literal(betterPlan));
    worse_calc_flip.addTerm(new Literal(worsePlan));
    
    calcs.add(worse_calc);
    calcs.add(worse_calc_flip);
    
    orderAdder.accept(worsePlan, betterPlan);
    AJPFLogger.info(logname, logMessage);
}

private String getDangerTypeFromLog(String logMessage) {
    int lastComma = logMessage.lastIndexOf(",");
    if (lastComma > 0) {
        String typePart = logMessage.substring(lastComma + 3, logMessage.length() - 1);
        return typePart.replace("_dist", "");
    }
    return "";
}

// Helper class to encapsulate plan pair results
private static class PlanPairResult {
    final String firstPlan;
    final String secondPlan;
    final String logMessage;
    
    PlanPairResult(String firstPlan, String secondPlan, String logMessage) {
        this.firstPlan = firstPlan;
        this.secondPlan = secondPlan;
        this.logMessage = logMessage;
    }
}