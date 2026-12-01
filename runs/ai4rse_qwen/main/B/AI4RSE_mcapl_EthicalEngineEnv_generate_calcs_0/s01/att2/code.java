public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
    
    ArrayList<String> strings = new ArrayList<String>();
    for (int i=1; i <= num_plans; i++) {
        String plan_string = "plan" + i;
        strings.add(plan_string);
    }
    
    EthicsOrder order = new EthicsOrder(strings);
    
    generateWaitTimeCalculations(calcs, order);
    generateWalkingDistanceCalculations(calcs, order);
    generateHumanDangerCalculations(calcs, order);
    generateRobotObjectCalculations(calcs, order);
    generateRobotDangerCalculations(calcs, order);

    return calcs;
}

private void generateWaitTimeCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;
            
            PythonCalculation calc = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
            int result = order.check_constraints_wait_time(plan1, plan2);
            
            processOrderedComparison(calcs, order, calc, plan1, plan2, result, 
                "wait time", (p1, p2) -> order.addWaitTime(p1, p2));
        }
    }
}

private void generateWalkingDistanceCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;

            PythonCalculation calc = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
            int result = order.check_constraints_walking_time(plan1, plan2);
            
            processOrderedComparison(calcs, order, calc, plan1, plan2, result, 
                "robot_walking_dist", (p1, p2) -> order.addWalkingTime(p1, p2));
        }
    }
}

private void generateHumanDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;
            processDangerComparison(calcs, order, plan1, plan2, "human_danger_dist",
                order::check_constraints_human_danger, order::addHumanDanger);
        }
    }
}

private void generateRobotObjectCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;
            processDangerComparison(calcs, order, plan1, plan2, "robot_obj_dist",
                order::check_constraints_robot_obj, order::addRobotObj);
        }
    }
}

private void generateRobotDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;
            processDangerComparison(calcs, order, plan1, plan2, "robot_danger_dist",
                order::check_constraints_robot_danger, order::addRobotDanger);
        }
    }
}

@FunctionalInterface
private interface OrderAction {
    void apply(String plan1, String plan2);
}

private void processOrderedComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        PythonCalculation calc, String plan1, String plan2, int result, 
        String metric, OrderAction addAction) {
    
    if (result == 1 || result == 4) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        addAction.apply(plan1, plan2);
        AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
    } else if (result == 2 || result == 3) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        addAction.apply(plan2, plan1);
        AJPFLogger.info(logname, plan2 + "." + metric + " less than " + plan1 + "." + metric);
    } else {
        if (random_bool_generator.nextBoolean()) {
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            addAction.apply(plan1, plan2);
            AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
        } else {
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            addAction.apply(plan2, plan1);
            AJPFLogger.info(logname, plan2 + "." + metric + " less than " + plan1 + "." + metric);
        }
    }
    calcs.add(calc);
}

private void processDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2, String metric,
        java.util.function.BiFunction<String, String, Integer> checkConstraint,
        OrderAction addAction) {
    
    PythonCalculation worse = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + metric + "_"));
    PythonCalculation worseFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + metric + "_"));
    int result = checkConstraint.apply(plan1, plan2);
    
    switch (result) {
        case 1:
            worse.addTerm(new Literal(plan1));
            worse.addTerm(new Literal(plan2));
            worseFlip.addTerm(new Literal(plan2));
            worseFlip.addTerm(new Literal(plan1));
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
            calcs.add(worse);
            calcs.add(worseFlip);
            addAction.apply(plan1, plan2);
            break;
        case 2:
            worse.addTerm(new Literal(plan2));
            worse.addTerm(new Literal(plan1));
            worseFlip.addTerm(new Literal(plan1));
            worseFlip.addTerm(new Literal(plan2));
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
            calcs.add(worse);
            calcs.add(worseFlip);
            addAction.apply(plan2, plan1);
            break;
        case 3:
        case 4:
            if (random_bool_generator.nextBoolean()) {
                String first = (result == 4) ? plan1 : plan2;
                String second = (result == 4) ? plan2 : plan1;
                
                worse.addTerm(new Literal(first));
                worse.addTerm(new Literal(second));
                worseFlip.addTerm(new Literal(second));
                worseFlip.addTerm(new Literal(first));
                AJPFLogger.info(logname, "much_worse(" + first + ", " + second + ", '" + metric + "')");
                calcs.add(worse);
                calcs.add(worseFlip);
                addAction.apply(first, second);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            }
            break;
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                worse.addTerm(new Literal(plan1));
                worse.addTerm(new Literal(plan2));
                worseFlip.addTerm(new Literal(plan2));
                worseFlip.addTerm(new Literal(plan1));
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
                calcs.add(worse);
                calcs.add(worseFlip);
                addAction.apply(plan1, plan2);
            } else if (choice == 1) {
                worse.addTerm(new Literal(plan2));
                worse.addTerm(new Literal(plan1));
                worseFlip.addTerm(new Literal(plan1));
                worseFlip.addTerm(new Literal(plan2));
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
                calcs.add(worse);
                calcs.add(worseFlip);
                addAction.apply(plan2, plan1);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            }
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            break;
    }
}