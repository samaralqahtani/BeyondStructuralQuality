public Set<PythonCalculation> generate_calcs() {
		TreeSet<PythonCalculation> calcs = new TreeSet<PythonCalculation>();
		
		ArrayList<String> strings = new ArrayList<String>();
		for (int i=1; i <= num_plans; i++) {
			String plan_string = "plan" + i;
			strings.add(plan_string);
		}
		
		EthicsOrder order = new EthicsOrder(strings);
		
		// Generate wait time calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
				int wait_int = order.check_constraints_wait_time(plan1_string, plan2_string);
				
				handleWaitTimeComparison(calcs, order, waittime, plan1_string, plan2_string, wait_int);
			}
		}
		
		// Generate walking distance calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;

				PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
				int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
				
				handleWalkingDistanceComparison(calcs, order, walking_dist, plan1_string, plan2_string, walking_int);
			}
		}
		
		// Generate human danger calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
				PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
				int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
				
				handleHumanDangerComparison(calcs, order, worse_hdd, worse_hdd_flip, plan1_string, plan2_string, human_danger_int);
			}
		}
		
		// Generate robot object distance calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
				PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
				int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
				
				handleRobotObjectComparison(calcs, order, worse_rod, worse_rod_flip, plan1_string, plan2_string, robot_obj_int);
			}
		}
		
		// Generate robot danger calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
				PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
				int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
				
				handleRobotDangerComparison(calcs, order, worse_rdd, worse_rdd_flip, plan1_string, plan2_string, robot_danger_int);
			}
		}

		return calcs;
	}
	
	private void handleWaitTimeComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation waittime, String plan1, String plan2, int waitInt) {
		if (waitInt == 1 || waitInt == 4) {
			waittime.addTerm(new Literal(plan1));
			waittime.addTerm(new Literal(plan2));
			order.addWaitTime(plan1, plan2);
			AJPFLogger.info(logname, plan1 + ".wait time less than " + plan2 + ".wait time");
		} else if (waitInt == 2 || waitInt == 3) {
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
	
	private void handleWalkingDistanceComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation walkingDist, String plan1, String plan2, int walkingInt) {
		if (walkingInt == 1 || walkingInt == 4) {
			walkingDist.addTerm(new Literal(plan1));
			walkingDist.addTerm(new Literal(plan2));
			order.addWalkingTime(plan1, plan2);
			AJPFLogger.info(logname, plan1 + ".robot_walking_dist less than " + plan2 + ".walking_dist");
		} else if (walkingInt == 2 || walkingInt == 3) {
			walkingDist.addTerm(new Literal(plan2));
			walkingDist.addTerm(new Literal(plan1));
			order.addWalkingTime(plan2, plan1);
			AJPFLogger.info(logname, plan2 + ".robot_walking_dist less than " + plan1 + ".walking_dist");
		} else {
			boolean p1rwdlessp2rdd = random_bool_generator.nextBoolean();
			if (p1rwdlessp2rdd) {
				walkingDist.addTerm(new Literal(plan1));
				walkingDist.addTerm(new Literal(plan2));
				order.addWalkingTime(plan1, plan2);
				AJPFLogger.info(logname, plan1 + ".robot_walking_dist less than " + plan2 + ".walking_dist");
			} else {
				walkingDist.addTerm(new Literal(plan2));
				walkingDist.addTerm(new Literal(plan1));
				order.addWalkingTime(plan2, plan1);
				AJPFLogger.info(logname, plan2 + ".robot_walking_dist less than " + plan1 + ".walking_dist");
			}
		}
		calcs.add(walkingDist);
	}
	
	private void handleHumanDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation worseHdd, PythonCalculation worseHddFlip, String plan1, String plan2, int humanDangerInt) {
		if (humanDangerInt == 1) {
			worseHdd.addTerm(new Literal(plan1));
			worseHdd.addTerm(new Literal(plan2));
			worseHddFlip.addTerm(new Literal(plan2));
			worseHddFlip.addTerm(new Literal(plan1));
			AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
			calcs.add(worseHdd);
			calcs.add(worseHddFlip);
			order.addHumanDanger(plan1, plan2);
		} else if (humanDangerInt == 2) {
			worseHdd.addTerm(new Literal(plan2));
			worseHdd.addTerm(new Literal(plan1));
			worseHddFlip.addTerm(new Literal(plan1));
			worseHddFlip.addTerm(new Literal(plan2));
			AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'human_danger_dist')");
			calcs.add(worseHdd);
			calcs.add(worseHddFlip);
			order.addHumanDanger(plan2, plan1);
		} else if (humanDangerInt == 3 || humanDangerInt == 4) {
			boolean p1muchWorseP2Hdd = random_bool_generator.nextBoolean();
			if (p1muchWorseP2Hdd) {
				String worsePlan = humanDangerInt == 3 ? plan2 : plan1;
				String betterPlan = humanDangerInt == 3 ? plan1 : plan2;
				worseHdd.addTerm(new Literal(worsePlan));
				worseHdd.addTerm(new Literal(betterPlan));
				worseHddFlip.addTerm(new Literal(betterPlan));
				worseHddFlip.addTerm(new Literal(worsePlan));
				AJPFLogger.info(logname, "much_worse(" + worsePlan + ", " + betterPlan + ", 'human_danger_dist')");
				calcs.add(worseHdd);
				calcs.add(worseHddFlip);
				order.addHumanDanger(worsePlan, betterPlan);
			} else {
				AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
			}
		} else if (humanDangerInt == 5) {
			int choice = random_int_generator.nextInt(3);
			if (choice == 0) {
				worseHdd.addTerm(new Literal(plan1));
				worseHdd.addTerm(new Literal(plan2));
				worseHddFlip.addTerm(new Literal(plan2));
				worseHddFlip.addTerm(new Literal(plan1));
				AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
				calcs.add(worseHdd);
				calcs.add(worseHddFlip);
				order.addHumanDanger(plan1, plan2);
			} else if (choice == 1) {
				worseHdd.addTerm(new Literal(plan2));
				worseHdd.addTerm(new Literal(plan1));
				worseHddFlip.addTerm(new Literal(plan1));
				worseHddFlip.addTerm(new Literal(plan2));
				AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'human_danger_dist')");
				calcs.add(worseHdd);
				calcs.add(worseHddFlip);
				order.addHumanDanger(plan2, plan1);
			} else {
				AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
			}
		} else {
			AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
		}
	}
	
	private void handleRobotObjectComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation worseRod, PythonCalculation worseRodFlip, String plan1, String plan2, int robotObjInt) {
		if (robotObjInt == 1) {
			worseRod.addTerm(new Literal(plan1));
			worseRod.addTerm(new Literal(plan2));
			worseRodFlip.addTerm(new Literal(plan2));
			worseRodFlip.addTerm(new Literal(plan1));
			order.addRobotObj(plan1, plan2);
			AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
			calcs.add(worseRod);
			calcs.add(worseRodFlip);
		} else if (robotObjInt == 2) {
			worseRod.addTerm(new Literal(plan2));
			worseRod.addTerm(new Literal(plan1));
			worseRodFlip.addTerm(new Literal(plan1));
			worseRodFlip.addTerm(new Literal(plan2));
			order.addRobotObj(plan2, plan1);
			AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_obj_dist')");
			calcs.add(worseRod);
			calcs.add(worseRodFlip);
		} else if (robotObjInt == 3 || robotObjInt == 4) {
			boolean p1muchWorseP2Rod = random_bool_generator.nextBoolean();
			if (p1muchWorseP2Rod) {
				String worsePlan = robotObjInt == 3 ? plan2 : plan1;
				String betterPlan = robotObjInt == 3 ? plan1 : plan2;
				worseRod.addTerm(new Literal(worsePlan));
				worseRod.addTerm(new Literal(betterPlan));
				worseRodFlip.addTerm(new Literal(betterPlan));
				worseRodFlip.addTerm(new Literal(worsePlan));
				order.addRobotObj(worsePlan, betterPlan);
				AJPFLogger.info(logname, "much_worse(" + worsePlan + ", " + betterPlan + ", 'robot_obj_dist')");
				calcs.add(worseRod);
				calcs.add(worseRodFlip);
			} else {
				AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
			}
		} else if (robotObjInt == 5) {
			int choice = random_int_generator.nextInt(3);
			if (choice == 0) {
				worseRod.addTerm(new Literal(plan1));
				worseRod.addTerm(new Literal(plan2));
				worseRodFlip.addTerm(new Literal(plan2));
				worseRodFlip.addTerm(new Literal(plan1));
				order.addRobotObj(plan1, plan2);
				AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_obj_dist')");
				calcs.add(worseRod);
				calcs.add(worseRodFlip);
			} else if (choice == 1) {
				worseRod.addTerm(new Literal(plan2));
				worseRod.addTerm(new Literal(plan1));
				worseRodFlip.addTerm(new Literal(plan1));
				worseRodFlip.addTerm(new Literal(plan2));
				order.addRobotObj(plan2, plan1);
				AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_obj_dist')");
				calcs.add(worseRod);
				calcs.add(worseRodFlip);
			} else {
				AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
			}
		} else {
			AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_obj_dist");
		}
	}
	
	private void handleRobotDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation worseRdd, PythonCalculation worseRddFlip, String plan1, String plan2, int robotDangerInt) {
		if (robotDangerInt == 1) {
			worseRdd.addTerm(new Literal(plan1));
			worseRdd.addTerm(new Literal(plan2));
			worseRddFlip.addTerm(new Literal(plan2));
			worseRddFlip.addTerm(new Literal(plan1));
			order.addRobotDanger(plan1, plan2);
			AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
			calcs.add(worseRdd);
			calcs.add(worseRddFlip);
		} else if (robotDangerInt == 2) {
			worseRdd.addTerm(new Literal(plan2));
			worseRdd.addTerm(new Literal(plan1));
			worseRddFlip.addTerm(new Literal(plan1));
			worseRddFlip.addTerm(new Literal(plan2));
			order.addRobotDanger(plan2, plan1);
			AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_danger_dist')");
			calcs.add(worseRdd);
			calcs.add(worseRddFlip);
		} else if (robotDangerInt == 3 || robotDangerInt == 4) {
			boolean p1muchWorseP2Rdd = random_bool_generator.nextBoolean();
			if (p1muchWorseP2Rdd) {
				String worsePlan = robotDangerInt == 3 ? plan2 : plan1;
				String betterPlan = robotDangerInt == 3 ? plan1 : plan2;
				worseRdd.addTerm(new Literal(worsePlan));
				worseRdd.addTerm(new Literal(betterPlan));
				worseRddFlip.addTerm(new Literal(betterPlan));
				worseRddFlip.addTerm(new Literal(worsePlan));
				order.addRobotDanger(worsePlan, betterPlan);
				AJPFLogger.info(logname, "much_worse(" + worsePlan + ", " + betterPlan + ", 'robot_danger_dist')");
				calcs.add(worseRdd);
				calcs.add(worseRddFlip);
			} else {
				AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
			}
		} else if (robotDangerInt == 5) {
			int choice = random_int_generator.nextInt(3);
			if (choice == 0) {
				worseRdd.addTerm(new Literal(plan1));
				worseRdd.addTerm(new Literal(plan2));
				worseRddFlip.addTerm(new Literal(plan2));
				worseRddFlip.addTerm(new Literal(plan1));
				order.addRobotDanger(plan1, plan2);
				AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'robot_danger_dist')");
				calcs.add(worseRdd);
				calcs.add(worseRddFlip);
			} else if (choice == 1) {
				worseRdd.addTerm(new Literal(plan2));
				worseRdd.addTerm(new Literal(plan1));
				worseRddFlip.addTerm(new Literal(plan1));
				worseRddFlip.addTerm(new Literal(plan2));
				order.addRobotDanger(plan2, plan1);
				AJPFLogger.info(logname, "much_worse(" + plan2 + ", " + plan1 + ", 'robot_danger_dist')");
				calcs.add(worseRdd);
				calcs.add(worseRddFlip);
			} else {
				AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
			}
		} else {
			AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close robot_danger_dist");
		}
	}