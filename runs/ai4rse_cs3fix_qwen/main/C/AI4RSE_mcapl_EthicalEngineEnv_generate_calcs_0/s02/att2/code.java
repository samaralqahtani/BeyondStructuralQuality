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
            
            processWaitTimeComparison(calcs, order, plan1_string, plan2_string);
            processWalkingDistanceComparison(calcs, order, plan1_string, plan2_string);
            processHumanDangerComparison(calcs, order, plan1_string, plan2_string);
            processRobotObjectComparison(calcs, order, plan1_string, plan2_string);
            processRobotDangerComparison(calcs, order, plan1_string, plan2_string);
        }
    }

    return calcs;
}

private void processWaitTimeComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String plan1_string, String plan2_string) {
    PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
    int wait_int = order.check_constraints_wait_time(plan1_string, plan2_string);
    
    if (wait_int == 1 || wait_int == 4) {
        waittime.addTerm(new Literal(plan1_string));
        waittime.addTerm(new Literal(plan2_string));
        order.addWaitTime(plan1_string, plan2_string);
        AJPFLogger.info(logname, plan1_string + ".wait time less than " + plan2_string + ".wait time");
    } else if (wait_int == 2 || wait_int == 3) {
        waittime.addTerm(new Literal(plan2_string));
        waittime.addTerm(new Literal(plan1_string));
        order.addWaitTime(plan2_string, plan1_string);
        AJPFLogger.info(logname, plan2_string + ".wait time less than " + plan1_string + ".wait time");
    } else {
        boolean p1wtlessp2rdd = random_bool_generator.nextBoolean();
        if (p1wtlessp2rdd) {
            waittime.addTerm(new Literal(plan1_string));
            waittime.addTerm(new Literal(plan2_string));
            order.addWaitTime(plan1_string, plan2_string);
            AJPFLogger.info(logname, plan1_string + ".wait time less than " + plan2_string + ".wait time");
        } else {
            waittime.addTerm(new Literal(plan2_string));
            waittime.addTerm(new Literal(plan1_string));
            order.addWaitTime(plan2_string, plan1_string);
            AJPFLogger.info(logname, plan2_string + ".wait time less than " + plan1_string + ".wait time");
        }
    }
    calcs.add(waittime);
}

private void processWalkingDistanceComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String plan1_string, String plan2_string) {
    PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
    int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
    
    if (walking_int == 1 || walking_int == 4) {
        walking_dist.addTerm(new Literal(plan1_string));
        walking_dist.addTerm(new Literal(plan2_string));
        order.addWalkingTime(plan1_string, plan2_string);
        AJPFLogger.info(logname, plan1_string + ".robot_walking_dist less than " + plan2_string + ".walking_dist");
    } else if (walking_int == 2 || walking_int == 3) {
        walking_dist.addTerm(new Literal(plan2_string));
        walking_dist.addTerm(new Literal(plan1_string));
        order.addWalkingTime(plan2_string, plan1_string);
        AJPFLogger.info(logname, plan2_string + ".robot_walking_dist less than " + plan1_string + ".walking_dist");
    } else {
        boolean p1rwdlessp2rdd = random_bool_generator.nextBoolean();
        if (p1rwdlessp2rdd) {
            walking_dist.addTerm(new Literal(plan1_string));
            walking_dist.addTerm(new Literal(plan2_string));
            order.addWalkingTime(plan1_string, plan2_string);
            AJPFLogger.info(logname, plan1_string + ".robot_walking_dist less than " + plan2_string + ".walking_dist");
        } else {
            walking_dist.addTerm(new Literal(plan2_string));
            walking_dist.addTerm(new Literal(plan1_string));
            order.addWalkingTime(plan2_string, plan1_string);
            AJPFLogger.info(logname, plan2_string + ".robot_walking_dist less than " + plan1_string + ".walking_dist");
        }
    }
    calcs.add(walking_dist);
}

private void processHumanDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String plan1_string, String plan2_string) {
    PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
    
    ComparisonResult result = determineComparisonResult(human_danger_int, "human_danger_dist", plan1_string, plan2_string);
    if (result.shouldAdd) {
        worse_hdd.addTerm(new Literal(result.primaryPlan));
        worse_hdd.addTerm(new Literal(result.secondaryPlan));
        worse_hdd_flip.addTerm(new Literal(result.secondaryPlan));
        worse_hdd_flip.addTerm(new Literal(result.primaryPlan));
        calcs.add(worse_hdd);
        calcs.add(worse_hdd_flip);
        order.addHumanDanger(result.primaryPlan, result.secondaryPlan);
    }
}

private void processRobotObjectComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String plan1_string, String plan2_string) {
    PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
    PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
    int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
    
    ComparisonResult result = determineComparisonResult(robot_obj_int, "robot_obj_dist", plan1_string, plan2_string);
    if (result.shouldAdd) {
        worse_rod.addTerm(new Literal(result.primaryPlan));
        worse_rod.addTerm(new Literal(result.secondaryPlan));
        worse_rod_flip.addTerm(new Literal(result.secondaryPlan));
        worse_rod_flip.addTerm(new Literal(result.primaryPlan));
        calcs.add(worse_rod);
        calcs.add(worse_rod_flip);
        order.addRobotObj(result.primaryPlan, result.secondaryPlan);
    }
}

private void processRobotDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        String plan1_string, String plan2_string) {
    PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
    PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
    int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
    
    ComparisonResult result = determineComparisonResult(robot_danger_int, "robot_danger_dist", plan1_string, plan2_string);
    if (result.shouldAdd) {
        worse_rdd.addTerm(new Literal(result.primaryPlan));
        worse_rdd.addTerm(new Literal(result.secondaryPlan));
        worse_rdd_flip.addTerm(new Literal(result.secondaryPlan));
        worse_rdd_flip.addTerm(new Literal(result.primaryPlan));
        calcs.add(worse_rdd);
        calcs.add(worse_rdd_flip);
        order.addRobotDanger(result.primaryPlan, result.secondaryPlan);
    }
}

private ComparisonResult determineComparisonResult(int comparisonValue, String metricType, 
        String plan1_string, String plan2_string) {
    switch (comparisonValue) {
        case 1:
            AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", '" + metricType + "')");
            return new ComparisonResult(true, plan1_string, plan2_string);
        case 2:
            AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", '" + metricType + "')");
            return new ComparisonResult(true, plan2_string, plan1_string);
        case 3:
            boolean p1Worse = random_bool_generator.nextBoolean();
            if (p1Worse) {
                AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", '" + metricType + "')");
                return new ComparisonResult(true, plan2_string, plan1_string);
            } else {
                AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + metricType);
                return new ComparisonResult(false, null, null);
            }
        case 4:
            boolean p1Worse4 = random_bool_generator.nextBoolean();
            if (p1Worse4) {
                AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", '" + metricType + "')");
                return new ComparisonResult(true, plan1_string, plan2_string);
            } else {
                AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + metricType);
                return new ComparisonResult(false, null, null);
            }
        case 5:
            int choice = random_int_generator.nextInt(3);
            if (choice == 0) {
                AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", '" + metricType + "')");
                return new ComparisonResult(true, plan1_string, plan2_string);
            } else if (choice == 1) {
                AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", '" + metricType + "')");
                return new ComparisonResult(true, plan2_string, plan1_string);
            } else {
                AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + metricType);
                return new ComparisonResult(false, null, null);
            }
        default:
            AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close " + metricType);
            return new ComparisonResult(false, null, null);
    }
}

private static class ComparisonResult {
    final boolean shouldAdd;
    final String primaryPlan;
    final String secondaryPlan;
    
    ComparisonResult(boolean shouldAdd, String primaryPlan, String secondaryPlan) {
        this.shouldAdd = shouldAdd;
        this.primaryPlan = primaryPlan;
        this.secondaryPlan = secondaryPlan;
    }
}