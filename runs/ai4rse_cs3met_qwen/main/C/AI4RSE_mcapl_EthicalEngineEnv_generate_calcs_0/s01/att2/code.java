public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
    
    ArrayList<String> strings = new ArrayList<String>();
    for (int i=1; i <= num_plans; i++) {
        String plan_string = "plan" + i;
        strings.add(plan_string);
    }
    
    EthicsOrder order = new EthicsOrder(strings);
    
    // Generate all pairwise comparisons for each metric
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            // Wait time comparisons
            PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
            int wait_int = order.check_constraints_wait_time(plan1_string, plan2_string);
            processOrderedComparison(calcs, order, waittime, plan1_string, plan2_string, 
                                    wait_int, 1, 4, 2, 3, "wait time", 
                                    (p1, p2) -> order.addWaitTime(p1, p2));
            
            // Walking distance comparisons
            PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
            int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
            processOrderedComparison(calcs, order, walking_dist, plan1_string, plan2_string, 
                                   walking_int, 1, 4, 2, 3, "walking_dist", 
                                   (p1, p2) -> order.addWalkingTime(p1, p2));
            
            // Human danger comparisons
            PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
            PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
            int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
            processDangerComparison(calcs, order, worse_hdd, worse_hdd_flip, plan1_string, plan2_string, 
                                  human_danger_int, "human_danger_dist", 
                                  (p1, p2) -> order.addHumanDanger(p1, p2));
            
            // Robot object distance comparisons
            PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
            PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
            int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
            processDangerComparison(calcs, order, worse_rod, worse_rod_flip, plan1_string, plan2_string, 
                                  robot_obj_int, "robot_obj_dist", 
                                  (p1, p2) -> order.addRobotObj(p1, p2));
            
            // Robot danger comparisons
            PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
            PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
            int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
            processDangerComparison(calcs, order, worse_rdd, worse_rdd_flip, plan1_string, plan2_string, 
                                  robot_danger_int, "robot_danger_dist", 
                                  (p1, p2) -> order.addRobotDanger(p1, p2));
        }
    }

    return calcs;
}

@FunctionalInterface
private interface OrderFunction {
    void apply(String plan1, String plan2);
}

private void processOrderedComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
                                    PythonCalculation calc, String plan1, String plan2, 
                                    int value, int case1, int case4, int case2, int case3,
                                    String metric, OrderFunction orderFunc) {
    if (value == case1 || value == case4) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        orderFunc.apply(plan1, plan2);
        AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
    } else if (value == case2 || value == case3) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        orderFunc.apply(plan2, plan1);
        AJPFLogger.info(logname, plan2 + "." + metric + " less than " + plan1 + "." + metric);
    } else {
        boolean randomChoice = random_bool_generator.nextBoolean();
        if (randomChoice) {
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            orderFunc.apply(plan1, plan2);
            AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
        } else {
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            orderFunc.apply(plan2, plan1);
            AJPFLogger.info(logname, plan2 + "." + metric + " less than " + plan1 + "." + metric);
        }
    }
    calcs.add(calc);
}

private void processDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
                                   PythonCalculation calc, PythonCalculation calcFlip, 
                                   String plan1, String plan2, int value, 
                                   String metric, OrderFunction orderFunc) {
    switch (value) {
        case 1:
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            calcFlip.addTerm(new Literal(plan2));
            calcFlip.addTerm(new Literal(plan1));
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
            calcs.add(calc);
            calcs.add(calcFlip);
            orderFunc.apply(plan1, plan2);
            break;
        case 2:
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            calcFlip.addTerm(new Literal(plan1));
            calcFlip.addTerm(new Literal(plan2));
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
            calcs.add(calc);
            calcs.add(calcFlip);
            orderFunc.apply(plan2, plan1);
            break;
        case 3:
            if (random_bool_generator.nextBoolean()) {
                calc.addTerm(new Literal(plan2));
                calc.addTerm(new Literal(plan1));
                calcFlip.addTerm(new Literal(plan1));
                calcFlip.addTerm(new Literal(plan2));
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
                calcs.add(calc);
                calcs.add(calcFlip);
                orderFunc.apply(plan2, plan1);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            }
            break;
        case 4:
            if (random_bool_generator.nextBoolean()) {
                calc.addTerm(new Literal(plan1));
                calc.addTerm(new Literal(plan2));
                calcFlip.addTerm(new Literal(plan2));
                calcFlip.addTerm(new Literal(plan1));
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
                calcs.add(calc);
                calcs.add(calcFlip);
                orderFunc.apply(plan1, plan2);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            }
            break;
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                calc.addTerm(new Literal(plan1));
                calc.addTerm(new Literal(plan2));
                calcFlip.addTerm(new Literal(plan2));
                calcFlip.addTerm(new Literal(plan1));
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
                calcs.add(calc);
                calcs.add(calcFlip);
                orderFunc.apply(plan1, plan2);
            } else if (choice == 1) {
                calc.addTerm(new Literal(plan2));
                calc.addTerm(new Literal(plan1));
                calcFlip.addTerm(new Literal(plan1));
                calcFlip.addTerm(new Literal(plan2));
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + metric + "')");
                calcs.add(calc);
                calcs.add(calcFlip);
                orderFunc.apply(plan2, plan1);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            }
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
            break;
    }
}