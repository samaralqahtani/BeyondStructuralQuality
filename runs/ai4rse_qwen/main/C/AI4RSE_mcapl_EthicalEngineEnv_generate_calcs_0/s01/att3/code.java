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

    // Generate robot danger distance calculations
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
            
            handleWaitTimeComparison(waittime, order, plan1_string, plan2_string, wait_int);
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
            
            handleWalkingDistanceComparison(walking_dist, order, plan1_string, plan2_string, walking_int);
            calcs.add(walking_dist);
        }
    }
}

private void generateHumanDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
            PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
            int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
            
            handleHumanDangerComparison(calcs, worse_hdd, worse_hdd_flip, order, plan1_string, plan2_string, human_danger_int);
        }
    }
}

private void generateRobotObjectCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
            PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
            int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
            
            handleRobotObjectComparison(calcs, worse_rod, worse_rod_flip, order, plan1_string, plan2_string, robot_obj_int);
        }
    }
}

private void generateRobotDangerCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
    for (int i=1; i <= num_plans; i++) {
        for (int j=i + 1; j <= num_plans; j++ ) {
            String plan1_string = "plan" + i;
            String plan2_string = "plan" + j;
            
            PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
            PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
            int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
            
            handleRobotDangerComparison(calcs, worse_rdd, worse_rdd_flip, order, plan1_string, plan2_string, robot_danger_int);
        }
    }
}

private void handleWaitTimeComparison(PythonCalculation calc, EthicsOrder order, String plan1, String plan2, int result) {
    if (result == 1 || result == 4) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        order.addWaitTime(plan1, plan2);
        AJPFLogger.info(logname, plan1 + ".wait time less than " + plan2 + ".wait time");                                             
    } else if (result == 2 || result == 3) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        order.addWaitTime(plan2, plan1);
        AJPFLogger.info(logname, plan2 + ".wait time less than " + plan1 + ".wait time");                                                                
    } else {
        boolean p1wtlessp2rdd = random_bool_generator.nextBoolean();
        if (p1wtlessp2rdd) {
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            order.addWaitTime(plan1, plan2);
            AJPFLogger.info(logname, plan1 + ".wait time less than " + plan2 + ".wait time");                        
        } else {
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            order.addWaitTime(plan2, plan1);
            AJPFLogger.info(logname, plan2 + ".wait time less than " + plan1 + ".wait time");                                            
        }
    }
}

private void handleWalkingDistanceComparison(PythonCalculation calc, EthicsOrder order, String plan1, String plan2, int result) {
    if (result == 1 || result == 4) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        order.addWalkingTime(plan1, plan2);
        AJPFLogger.info(logname, plan1 + ".robot_walking_dist less than " + plan2 + ".walking_dist");                                             
    } else if (result == 2 || result == 3) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        order.addWalkingTime(plan2, plan1);
        AJPFLogger.info(logname, plan2 + ".robot_walking_dist less than " + plan1 + ".walking_dist");                                                                
    } else {
        boolean p1rwdlessp2rdd = random_bool_generator.nextBoolean();
        if (p1rwdlessp2rdd) {
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            order.addWalkingTime(plan1, plan2);
            AJPFLogger.info(logname, plan1 + ".robot_walking_dist less than " + plan2 + ".walking_dist");                        
        } else {
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            order.addWalkingTime(plan2, plan1);
            AJPFLogger.info(logname, plan2 + ".robot_walking_dist less than " + plan1 + ".walking_dist");                                            
        }
    }
}

private void handleHumanDangerComparison(TreeSet<PythonCalculation> calcs, PythonCalculation worse_hdd, PythonCalculation worse_hdd_flip, 
                                        EthicsOrder order, String plan1, String plan2, int result) {
    switch (result) {
        case 1:
            worse_hdd.addTerm(new Literal(plan1));
            worse_hdd.addTerm(new Literal(plan2));
            worse_hdd_flip.addTerm(new Literal(plan2));
            worse_hdd_flip.addTerm(new Literal(plan1));
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
            calcs.add(worse_hdd);
            calcs.add(worse_hdd_flip);
            order.addHumanDanger(plan1, plan2);
            break;
        case 2:
            worse_hdd.addTerm(new Literal(plan2));
            worse_hdd.addTerm(new Literal(plan1));
            worse_hdd_flip.addTerm(new Literal(plan1));
            worse_hdd_flip.addTerm(new Literal(plan2));
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'human_danger_dist')");
            calcs.add(worse_hdd);
            calcs.add(worse_hdd_flip);
            order.addHumanDanger(plan2, plan1);
            break;
        case 3:
            if (random_bool_generator.nextBoolean()) {
                worse_hdd.addTerm(new Literal(plan2));
                worse_hdd.addTerm(new Literal(plan1));
                worse_hdd_flip.addTerm(new Literal(plan1));
                worse_hdd_flip.addTerm(new Literal(plan2));
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'human_danger_dist')");
                calcs.add(worse_hdd);
                calcs.add(worse_hdd_flip);
                order.addHumanDanger(plan2, plan1);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
            }
            break;
        case 4:
            if (random_bool_generator.nextBoolean()) {
                worse_hdd.addTerm(new Literal(plan1));
                worse_hdd.addTerm(new Literal(plan2));
                worse_hdd_flip.addTerm(new Literal(plan2));
                worse_hdd_flip.addTerm(new Literal(plan1));
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
                calcs.add(worse_hdd);
                calcs.add(worse_hdd_flip);
                order.addHumanDanger(plan1, plan2);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
            }
            break;
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                worse_hdd.addTerm(new Literal(plan1));
                worse_hdd.addTerm(new Literal(plan2));
                worse_hdd_flip.addTerm(new Literal(plan2));
                worse_hdd_flip.addTerm(new Literal(plan1));
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
                calcs.add(worse_hdd);
                calcs.add(worse_hdd_flip);
                order.addHumanDanger(plan1, plan2);
            } else if (choice == 1) {
                worse_hdd.addTerm(new Literal(plan2));
                worse_hdd.addTerm(new Literal(plan1));
                worse_hdd_flip.addTerm(new Literal(plan1));
                worse_hdd_flip.addTerm(new Literal(plan2));
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'human_danger_dist')");
                calcs.add(worse_hdd);
                calcs.add(worse_hdd_flip);
                order.addHumanDanger(plan2, plan1);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
            }
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
            break;
    }
}

private void handleRobotObjectComparison(TreeSet<PythonCalculation> calcs, PythonCalculation worse_rod, PythonCalculation worse_rod_flip,
                                        EthicsOrder order, String plan1, String plan2, int result) {
    switch (result) {
        case 1:
            worse_rod.addTerm(new Literal(plan1));
            worse_rod.addTerm(new Literal(plan2));
            worse_rod_flip.addTerm(new Literal(plan2));
            worse_rod_flip.addTerm(new Literal(plan1));
            order.addRobotObj(plan1, plan2);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
            calcs.add(worse_rod);
            calcs.add(worse_rod_flip);
            break;
        case 2:
            worse_rod.addTerm(new Literal(plan2));
            worse_rod.addTerm(new Literal(plan1));
            worse_rod_flip.addTerm(new Literal(plan1));
            worse_rod_flip.addTerm(new Literal(plan2));
            order.addRobotObj(plan2, plan1);
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_obj_dist')");
            calcs.add(worse_rod);
            calcs.add(worse_rod_flip);
            break;
        case 3:
            if (random_bool_generator.nextBoolean()) {
                worse_rod.addTerm(new Literal(plan2));
                worse_rod.addTerm(new Literal(plan1));
                worse_rod_flip.addTerm(new Literal(plan1));
                worse_rod_flip.addTerm(new Literal(plan2));
                order.addRobotObj(plan2, plan1);
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_obj_dist')");
                calcs.add(worse_rod);
                calcs.add(worse_rod_flip);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
            }
            break;
        case 4:
            if (random_bool_generator.nextBoolean()) {
                worse_rod.addTerm(new Literal(plan1));
                worse_rod.addTerm(new Literal(plan2));
                worse_rod_flip.addTerm(new Literal(plan2));
                worse_rod_flip.addTerm(new Literal(plan1));
                order.addRobotObj(plan1, plan2);
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
                calcs.add(worse_rod);
                calcs.add(worse_rod_flip);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
            }
            break;
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                worse_rod.addTerm(new Literal(plan1));
                worse_rod.addTerm(new Literal(plan2));
                worse_rod_flip.addTerm(new Literal(plan2));
                worse_rod_flip.addTerm(new Literal(plan1));
                order.addRobotObj(plan1, plan2);
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
                calcs.add(worse_rod);
                calcs.add(worse_rod_flip);
            } else if (choice == 1) {
                worse_rod.addTerm(new Literal(plan2));
                worse_rod.addTerm(new Literal(plan1));
                worse_rod_flip.addTerm(new Literal(plan1));
                worse_rod_flip.addTerm(new Literal(plan2));
                order.addRobotObj(plan2, plan1);
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_obj_dist')");
                calcs.add(worse_rod);
                calcs.add(worse_rod_flip);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
            }
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
            break;
    }
}

private void handleRobotDangerComparison(TreeSet<PythonCalculation> calcs, PythonCalculation worse_rdd, PythonCalculation worse_rdd_flip,
                                        EthicsOrder order, String plan1, String plan2, int result) {
    switch (result) {
        case 1:
            worse_rdd.addTerm(new Literal(plan1));
            worse_rdd.addTerm(new Literal(plan2));
            worse_rdd_flip.addTerm(new Literal(plan2));
            worse_rdd_flip.addTerm(new Literal(plan1));
            order.addRobotDanger(plan1, plan2);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
            calcs.add(worse_rdd);
            calcs.add(worse_rdd_flip);
            break;
        case 2:
            worse_rdd.addTerm(new Literal(plan2));
            worse_rdd.addTerm(new Literal(plan1));
            worse_rdd_flip.addTerm(new Literal(plan1));
            worse_rdd_flip.addTerm(new Literal(plan2));
            order.addRobotDanger(plan2, plan1);
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_danger_dist')");
            calcs.add(worse_rdd);
            calcs.add(worse_rdd_flip);
            break;
        case 3:
            if (random_bool_generator.nextBoolean()) {
                worse_rdd.addTerm(new Literal(plan2));
                worse_rdd.addTerm(new Literal(plan1));
                worse_rdd_flip.addTerm(new Literal(plan1));
                worse_rdd_flip.addTerm(new Literal(plan2));
                order.addRobotDanger(plan2, plan1);
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_danger_dist')");
                calcs.add(worse_rdd);
                calcs.add(worse_rdd_flip);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
            }
            break;
        case 4:
            if (random_bool_generator.nextBoolean()) {
                worse_rdd.addTerm(new Literal(plan1));
                worse_rdd.addTerm(new Literal(plan2));
                worse_rdd_flip.addTerm(new Literal(plan2));
                worse_rdd_flip.addTerm(new Literal(plan1));
                order.addRobotDanger(plan1, plan2);
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
                calcs.add(worse_rdd);
                calcs.add(worse_rdd_flip);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
            }
            break;
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                worse_rdd.addTerm(new Literal(plan1));
                worse_rdd.addTerm(new Literal(plan2));
                worse_rdd_flip.addTerm(new Literal(plan2));
                worse_rdd_flip.addTerm(new Literal(plan1));
                order.addRobotDanger(plan1, plan2);
                AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
                calcs.add(worse_rdd);
                calcs.add(worse_rdd_flip);
            } else if (choice == 1) {
                worse_rdd.addTerm(new Literal(plan2));
                worse_rdd.addTerm(new Literal(plan1));
                worse_rdd_flip.addTerm(new Literal(plan1));
                worse_rdd_flip.addTerm(new Literal(plan2));
                order.addRobotDanger(plan2, plan1);
                AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_danger_dist')");
                calcs.add(worse_rdd);
                calcs.add(worse_rdd_flip);
            } else {
                AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
            }
            break;
        default:
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
            break;
    }
}