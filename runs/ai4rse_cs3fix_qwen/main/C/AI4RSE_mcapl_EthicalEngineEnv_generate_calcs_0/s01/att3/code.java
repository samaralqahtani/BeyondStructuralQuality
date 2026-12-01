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
            handleWaitTimeComparison(calcs, order, plan1_string, plan2_string);
            
            // Handle walking distance comparisons
            handleWalkingDistComparison(calcs, order, plan1_string, plan2_string);
            
            // Handle human danger comparisons
            handleHumanDangerComparison(calcs, order, plan1_string, plan2_string);
            
            // Handle robot object comparisons
            handleRobotObjComparison(calcs, order, plan1_string, plan2_string);
            
            // Handle robot danger comparisons
            handleRobotDangerComparison(calcs, order, plan1_string, plan2_string);
        }
    }

    return calcs;
}

private void handleWaitTimeComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2) {
    
    PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
    int wait_int = order.check_constraints_wait_time(plan1, plan2);
    
    if (wait_int == 1 || wait_int == 4) {
        waittime.addTerm(new Literal(plan1));
        waittime.addTerm(new Literal(plan2));
        order.addWaitTime(plan1, plan2);
        AJPFLogger.info(logname, plan1 + ".wait time less than " + plan2 + ".wait time");
    } else if (wait_int == 2 || wait_int == 3) {
        waittime.addTerm(new Literal(plan2));
        waittime.addTerm(new Literal(plan1));
        order.addWaitTime(plan2, plan1);
        AJPFLogger.info(logname, plan2 + ".wait time less than " + plan1 + ".wait time");
    } else {
        boolean p1wtlessp2rdd = random_bool_generator.nextBoolean();
        if (p1wtlessp2rdd) {
            waittime.addTerm(new Literal(plan1));
            waittime.addTerm(new Literal(plan2));
            order.addWaitTime(plan1, plan2);
            AJPFLogger.info(logname, plan1 + ".wait time less than " + plan2 + ".wait time");
        } else {
            waittime.addTerm(new Literal(plan2));
            waittime.addTerm(new Literal(plan1));
            order.addWaitTime(plan2, plan1);
            AJPFLogger.info(logname, plan2 + ".wait time less than " + plan1 + ".wait time");
        }
    }
    calcs.add(waittime);
}

private void handleWalkingDistComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2) {
    
    PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
    int walking_int = order.check_constraints_walking_time(plan1, plan2);
    
    if (walking_int == 1 || walking_int == 4) {
        walking_dist.addTerm(new Literal(plan1));
        walking_dist.addTerm(new Literal(plan2));
        order.addWalkingTime(plan1, plan2);
        AJPFLogger.info(logname, plan1 + ".robot_walking_dist less than " + plan2 + ".walking_dist");
    } else if (walking_int == 2 || walking_int == 3) {
        walking_dist.addTerm(new Literal(plan2));
        walking_dist.addTerm(new Literal(plan1));
        order.addWalkingTime(plan2, plan1);
        AJPFLogger.info(logname, plan2 + ".robot_walking_dist less than " + plan1 + ".walking_dist");
    } else {
        boolean p1rwdlessp2rdd = random_bool_generator.nextBoolean();
        if (p1rwdlessp2rdd) {
            walking_dist.addTerm(new Literal(plan1));
            walking_dist.addTerm(new Literal(plan2));
            order.addWalkingTime(plan1, plan2);
            AJPFLogger.info(logname, plan1 + ".robot_walking_dist less than " + plan2 + ".walking_dist");
        } else {
            walking_dist.addTerm(new Literal(plan2));
            walking_dist.addTerm(new Literal(plan1));
            order.addWalkingTime(plan2, plan1);
            AJPFLogger.info(logname, plan2 + ".robot_walking_dist less than " + plan1 + ".walking_dist");
        }
    }
    calcs.add(walking_dist);
}

private void handleHumanDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2) {
    
    PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int human_danger_int = order.check_constraints_human_danger(plan1, plan2);
    
    if (human_danger_int == 1) {
        worse_hdd.addTerm(new Literal(plan1));
        worse_hdd.addTerm(new Literal(plan2));
        worse_hdd_flip.addTerm(new Literal(plan2));
        worse_hdd_flip.addTerm(new Literal(plan1));
        AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
        calcs.add(worse_hdd);
        calcs.add(worse_hdd_flip);
        order.addHumanDanger(plan1, plan2);
    } else if (human_danger_int == 2) {
        worse_hdd.addTerm(new Literal(plan2));
        worse_hdd.addTerm(new Literal(plan1));
        worse_hdd_flip.addTerm(new Literal(plan1));
        worse_hdd_flip.addTerm(new Literal(plan2));
        AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'human_danger_dist')");
        calcs.add(worse_hdd);
        calcs.add(worse_hdd_flip);
        order.addHumanDanger(plan2, plan1);
    } else if (human_danger_int == 3) {
        boolean p1much_worsep2hdd = random_bool_generator.nextBoolean();
        if (p1much_worsep2hdd) {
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
    } else if (human_danger_int == 4) {
        boolean p1much_worsep2hdd = random_bool_generator.nextBoolean();
        if (p1much_worsep2hdd) {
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
    } else if (human_danger_int == 5) {
        int p1much_worsep2hdd = random_int_generator.nextInt(3);
        if (p1much_worsep2hdd == 0) {
            worse_hdd.addTerm(new Literal(plan1));
            worse_hdd.addTerm(new Literal(plan2));
            worse_hdd_flip.addTerm(new Literal(plan2));
            worse_hdd_flip.addTerm(new Literal(plan1));
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
            calcs.add(worse_hdd);
            calcs.add(worse_hdd_flip);
            order.addHumanDanger(plan1, plan2);
        } else if (p1much_worsep2hdd == 1) {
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
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
}

private void handleRobotObjComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2) {
    
    PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
    PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
    int robot_obj_int = order.check_constraints_robot_obj(plan1, plan2);
    
    if (robot_obj_int == 1) {
        worse_rod.addTerm(new Literal(plan1));
        worse_rod.addTerm(new Literal(plan2));
        worse_rod_flip.addTerm(new Literal(plan2));
        worse_rod_flip.addTerm(new Literal(plan1));
        order.addRobotObj(plan1, plan2);
        AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
        calcs.add(worse_rod);
        calcs.add(worse_rod_flip);
    } else if (robot_obj_int == 2) {
        worse_rod.addTerm(new Literal(plan2));
        worse_rod.addTerm(new Literal(plan1));
        worse_rod_flip.addTerm(new Literal(plan1));
        worse_rod_flip.addTerm(new Literal(plan2));
        order.addRobotObj(plan2, plan1);
        AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_obj_dist')");
        calcs.add(worse_rod);
        calcs.add(worse_rod_flip);
    } else if (robot_obj_int == 3) {
        boolean p1much_worsep2rod = random_bool_generator.nextBoolean();
        if (p1much_worsep2rod) {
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
    } else if (robot_obj_int == 4) {
        boolean p1much_worsep2rod = random_bool_generator.nextBoolean();
        if (p1much_worsep2rod) {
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
    } else if (robot_obj_int == 5) {
        int p1much_worsep2rod = random_int_generator.nextInt(3);
        if (p1much_worsep2rod == 0) {
            worse_rod.addTerm(new Literal(plan1));
            worse_rod.addTerm(new Literal(plan2));
            worse_rod_flip.addTerm(new Literal(plan2));
            worse_rod_flip.addTerm(new Literal(plan1));
            order.addRobotObj(plan1, plan2);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
            calcs.add(worse_rod);
            calcs.add(worse_rod_flip);
        } else if (p1much_worsep2rod == 1) {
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
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
    }
}

private void handleRobotDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        String plan1, String plan2) {
    
    PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
    PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
    int robot_danger_int = order.check_constraints_robot_danger(plan1, plan2);
    
    if (robot_danger_int == 1) {
        worse_rdd.addTerm(new Literal(plan1));
        worse_rdd.addTerm(new Literal(plan2));
        worse_rdd_flip.addTerm(new Literal(plan2));
        worse_rdd_flip.addTerm(new Literal(plan1));
        order.addRobotDanger(plan1, plan2);
        AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
        calcs.add(worse_rdd);
        calcs.add(worse_rdd_flip);
    } else if (robot_danger_int == 2) {
        worse_rdd.addTerm(new Literal(plan2));
        worse_rdd.addTerm(new Literal(plan1));
        worse_rdd_flip.addTerm(new Literal(plan1));
        worse_rdd_flip.addTerm(new Literal(plan2));
        order.addRobotDanger(plan2, plan1);
        AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_danger_dist')");
        calcs.add(worse_rdd);
        calcs.add(worse_rdd_flip);
    } else if (robot_danger_int == 3) {
        boolean p1much_worsep2rdd = random_bool_generator.nextBoolean();
        if (p1much_worsep2rdd) {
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
    } else if (robot_danger_int == 4) {
        boolean p1much_worsep2rdd = random_bool_generator.nextBoolean();
        if (p1much_worsep2rdd) {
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
    } else if (robot_danger_int == 5) {
        int p1much_worsep2rdd = random_int_generator.nextInt(3);
        if (p1much_worsep2rdd == 0) {
            worse_rdd.addTerm(new Literal(plan1));
            worse_rdd.addTerm(new Literal(plan2));
            worse_rdd_flip.addTerm(new Literal(plan2));
            worse_rdd_flip.addTerm(new Literal(plan1));
            order.addRobotDanger(plan1, plan2);
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
            calcs.add(worse_rdd);
            calcs.add(worse_rdd_flip);
        } else if (p1much_worsep2rdd == 1) {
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
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
    }
}