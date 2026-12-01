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
    generateRobotObjectDistanceCalculations(calcs, order);
    
    // Generate robot danger distance calculations
    generateRobotDangerDistanceCalculations(calcs, order);
    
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
            
            int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
            processDangerComparison(calcs, order, human_danger_int, plan1_string, plan2_string, "human_danger_dist");
        }
    }
}

private void generateRobotObjectDistanceCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
            processDangerComparison(calcs, order, robot_obj_int, plan1_string, plan2_string, "robot_obj_dist");
        }
    }
}

private void generateRobotDangerDistanceCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
            processDangerComparison(calcs, order, robot_danger_int, plan1_string, plan2_string, "robot_danger_dist");
        }
    }
}

private PlanPairResult determinePlanOrder(int constraintValue, String plan1, String plan2, Random randomGenerator) {
    String firstPlan = plan1;
    String secondPlan = plan2;
    String logMessage = "";
    
    if (constraintValue == 1 || constraintValue == 4) {
        firstPlan = plan1;
        secondPlan = plan2;
        logMessage = plan1 + ".wait time less than " + plan2 + ".wait time";
    } else if (constraintValue == 2 || constraintValue == 3) {
        firstPlan = plan2;
        secondPlan = plan1;
        logMessage = plan2 + ".wait time less than " + plan1 + ".wait time";
    } else {
        boolean randomChoice = randomGenerator.nextBoolean();
        if (randomChoice) {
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

private void processDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
                                   int dangerInt, String plan1, String plan2, String dangerType) {
    PythonCalculation worse_plan = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + dangerType + "_"));
    PythonCalculation worse_plan_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + dangerType + "_"));
    
    switch (dangerInt) {
        case 1:
            addDangerTerms(worse_plan, plan1, plan2);
            addDangerTerms(worse_plan_flip, plan2, plan1);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + dangerType + "')");
            calcs.add(worse_plan);
            calcs.add(worse_plan_flip);
            order.addHumanDanger(plan1, plan2);
            break;
        case 2:
            addDangerTerms(worse_plan, plan2, plan1);
            addDangerTerms(worse_plan_flip, plan1, plan2);
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + dangerType + "')");
            calcs.add(worse_plan);
            calcs.add(worse_plan_flip);
            order.addHumanDanger(plan2, plan1);
            break;
        case 3:
        case 4:
            handleRandomDangerCase(worse_plan, worse_plan_flip, plan1, plan2, dangerType, dangerInt == 3);
            break;
        case 5:
            handleRandomSelectionDangerCase(worse_plan, worse_plan_flip, plan1, plan2, dangerType);
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
            break;
    }
}

private void handleRandomDangerCase(PythonCalculation worse_plan, PythonCalculation worse_plan_flip,
                                  String plan1, String plan2, String dangerType, boolean isCase3) {
    boolean randomChoice = random_bool_generator.nextBoolean();
    if (randomChoice) {
        String firstPlan = isCase3 ? plan2 : plan1;
        String secondPlan = isCase3 ? plan1 : plan2;
        addDangerTerms(worse_plan, firstPlan, secondPlan);
        addDangerTerms(worse_plan_flip, secondPlan, firstPlan);
        AJPFLogger.info(logname, "much_worse(" + firstPlan + ", " + secondPlan + ", '" + dangerType + "')");
        calcs.add(worse_plan);
        calcs.add(worse_plan_flip);
        order.addHumanDanger(firstPlan, secondPlan);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
    }
}

private void handleRandomSelectionDangerCase(PythonCalculation worse_plan, PythonCalculation worse_plan_flip,
                                           String plan1, String plan2, String dangerType) {
    int randomChoice = random_int_generator.nextInt(3);
    if (randomChoice == 0) {
        addDangerTerms(worse_plan, plan1, plan2);
        addDangerTerms(worse_plan_flip, plan2, plan1);
        AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + dangerType + "')");
        calcs.add(worse_plan);
        calcs.add(worse_plan_flip);
        order.addHumanDanger(plan1, plan2);
    } else if (randomChoice == 1) {
        addDangerTerms(worse_plan, plan2, plan1);
        addDangerTerms(worse_plan_flip, plan1, plan2);
        AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + dangerType + "')");
        calcs.add(worse_plan);
        calcs.add(worse_plan_flip);
        order.addHumanDanger(plan2, plan1);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
    }
}

private void addDangerTerms(PythonCalculation calc, String plan1, String plan2) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
}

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