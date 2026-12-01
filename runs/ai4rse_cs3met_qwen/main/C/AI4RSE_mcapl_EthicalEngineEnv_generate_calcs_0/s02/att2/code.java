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
            
            // Process wait time comparisons
            PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
            int wait_int = order.check_constraints_wait_time(plan1_string, plan2_string);
            processOrderedComparison(calcs, order, waittime, plan1_string, plan2_string, wait_int, 
                () -> order.addWaitTime(plan1_string, plan2_string),
                () -> order.addWaitTime(plan2_string, plan1_string),
                plan1_string + ".wait time less than " + plan2_string + ".wait time",
                plan2_string + ".wait time less than " + plan1_string + ".wait time");
            
            // Process walking distance comparisons
            PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
            int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
            processOrderedComparison(calcs, order, walking_dist, plan1_string, plan2_string, walking_int,
                () -> order.addWalkingTime(plan1_string, plan2_string),
                () -> order.addWalkingTime(plan2_string, plan1_string),
                plan1_string + ".robot_walking_dist less than " + plan2_string + ".walking_dist",
                plan2_string + ".robot_walking_dist less than " + plan1_string + ".walking_dist");
            
            // Process human danger comparisons
            PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
            PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
            int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
            processDangerComparison(calcs, order, worse_hdd, worse_hdd_flip, plan1_string, plan2_string, human_danger_int,
                () -> order.addHumanDanger(plan1_string, plan2_string),
                () -> order.addHumanDanger(plan2_string, plan1_string),
                "human_danger_dist");
            
            // Process robot object distance comparisons
            PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
            PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
            int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
            processDangerComparison(calcs, order, worse_rod, worse_rod_flip, plan1_string, plan2_string, robot_obj_int,
                () -> order.addRobotObj(plan1_string, plan2_string),
                () -> order.addRobotObj(plan2_string, plan1_string),
                "robot_obj_dist");
            
            // Process robot danger distance comparisons
            PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
            PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
            int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
            processDangerComparison(calcs, order, worse_rdd, worse_rdd_flip, plan1_string, plan2_string, robot_danger_int,
                () -> order.addRobotDanger(plan1_string, plan2_string),
                () -> order.addRobotDanger(plan2_string, plan1_string),
                "robot_danger_dist");
        }
    }

    return calcs;
}

private void processOrderedComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
        PythonCalculation calc, String plan1, String plan2, int constraintResult,
        Runnable addAction1, Runnable addAction2,
        String infoMsg1, String infoMsg2) {
    
    if (constraintResult == 1 || constraintResult == 4) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        addAction1.run();
        AJPFLogger.info(logname, infoMsg1);
    } else if (constraintResult == 2 || constraintResult == 3) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        addAction2.run();
        AJPFLogger.info(logname, infoMsg2);
    } else {
        boolean randomChoice = random_bool_generator.nextBoolean();
        if (randomChoice) {
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            addAction1.run();
            AJPFLogger.info(logname, infoMsg1);
        } else {
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            addAction2.run();
            AJPFLogger.info(logname, infoMsg2);
        }
    }
    calcs.add(calc);
}

private void processDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order,
        PythonCalculation calc, PythonCalculation calcFlip, String plan1, String plan2, int constraintResult,
        Runnable addAction1, Runnable addAction2, String dangerType) {
    
    String closeMsg = plan1 + " and " + plan2 + " have close " + dangerType;
    
    if (constraintResult == 1) {
        calc.addTerm(new Literal(plan1));
        calc.addTerm(new Literal(plan2));
        calcFlip.addTerm(new Literal(plan2));
        calcFlip.addTerm(new Literal(plan1));
        AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + dangerType + "')");
        calcs.add(calc);
        calcs.add(calcFlip);
        addAction1.run();
    } else if (constraintResult == 2) {
        calc.addTerm(new Literal(plan2));
        calc.addTerm(new Literal(plan1));
        calcFlip.addTerm(new Literal(plan1));
        calcFlip.addTerm(new Literal(plan2));
        AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + dangerType + "')");
        calcs.add(calc);
        calcs.add(calcFlip);
        addAction2.run();
    } else if (constraintResult == 3 || constraintResult == 4) {
        boolean randomChoice = random_bool_generator.nextBoolean();
        if (randomChoice) {
            PythonCalculation selectedCalc = (constraintResult == 3) ? calcFlip : calc;
            PythonCalculation otherCalc = (constraintResult == 3) ? calc : calcFlip;
            Runnable selectedAction = (constraintResult == 3) ? addAction2 : addAction1;
            String selectedPlan1 = (constraintResult == 3) ? plan2 : plan1;
            String selectedPlan2 = (constraintResult == 3) ? plan1 : plan2;
            
            selectedCalc.addTerm(new Literal(selectedPlan1));
            selectedCalc.addTerm(new Literal(selectedPlan2));
            otherCalc.addTerm(new Literal(selectedPlan2));
            otherCalc.addTerm(new Literal(selectedPlan1));
            AJPFLogger.info(logname, "much_worse(" + selectedPlan1 + ", " + selectedPlan2 + ", '" + dangerType + "')");
            calcs.add(selectedCalc);
            calcs.add(otherCalc);
            selectedAction.run();
        } else {
            AJPFLogger.info(logname, closeMsg);
        }
    } else if (constraintResult == 5) {
        int randomChoice = random_int_generator.nextInt(3);
        if (randomChoice == 0) {
            calc.addTerm(new Literal(plan1));
            calc.addTerm(new Literal(plan2));
            calcFlip.addTerm(new Literal(plan2));
            calcFlip.addTerm(new Literal(plan1));
            AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + dangerType + "')");
            calcs.add(calc);
            calcs.add(calcFlip);
            addAction1.run();
        } else if (randomChoice == 1) {
            calc.addTerm(new Literal(plan2));
            calc.addTerm(new Literal(plan1));
            calcFlip.addTerm(new Literal(plan1));
            calcFlip.addTerm(new Literal(plan2));
            AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", '" + dangerType + "')");
            calcs.add(calc);
            calcs.add(calcFlip);
            addAction2.run();
        } else {
            AJPFLogger.info(logname, closeMsg);
        }
    } else {
        AJPFLogger.info(logname, closeMsg);
    }
}