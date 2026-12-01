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
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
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
		}
	}
	
	private void generateWalkingDistanceCalculations(TreeSet<PythonCalculation> calcs, EthicsOrder order) {
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++ ) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;

				PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
				int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
				if (walking_int == 1 || walking_int == 4) {
					walking_dist.addTerm(new Literal(plan1_string));
					walking_dist.addTerm(new Literal(plan2_string));
					order.addWalkingTime(plan1_string, plan2_string);
					AJPFLogger.info(logname, plan1_string + ".robot_walking_dist less than " + plan2_string + ".walking_dist");											
				} else  if (walking_int == 2 || walking_int == 3) {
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
				processDangerComparison(human_danger_int, plan1_string, plan2_string, worse_hdd, worse_hdd_flip, calcs, order, "human_danger_dist");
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
				processDangerComparison(robot_obj_int, plan1_string, plan2_string, worse_rod, worse_rod_flip, calcs, order, "robot_obj_dist");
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
				processDangerComparison(robot_danger_int, plan1_string, plan2_string, worse_rdd, worse_rdd_flip, calcs, order, "robot_danger_dist");
			}
		}
	}
	
	private void processDangerComparison(int dangerInt, String plan1, String plan2, 
			PythonCalculation calc1, PythonCalculation calc2, 
			TreeSet<PythonCalculation> calcs, EthicsOrder order, String dangerType) {
		if (dangerInt == 1) {
			calc1.addTerm(new Literal(plan1));
			calc1.addTerm(new Literal(plan2));
			calc2.addTerm(new Literal(plan2));
			calc2.addTerm(new Literal(plan1));
			addDangerToOrder(order, plan1, plan2, dangerType);
			logDangerComparison(plan1, plan2, dangerType);
			calcs.add(calc1);
			calcs.add(calc2);					
		} else if (dangerInt == 2) {
			calc1.addTerm(new Literal(plan2));
			calc1.addTerm(new Literal(plan1));
			calc2.addTerm(new Literal(plan1));
			calc2.addTerm(new Literal(plan2));
			addDangerToOrder(order, plan2, plan1, dangerType);
			logDangerComparison(plan2, plan1, dangerType);
			calcs.add(calc1);
			calcs.add(calc2);					
		} else if (dangerInt == 3) {
			boolean randomChoice = random_bool_generator.nextBoolean();
			if (randomChoice) {
				calc1.addTerm(new Literal(plan2));
				calc1.addTerm(new Literal(plan1));
				calc2.addTerm(new Literal(plan1));
				calc2.addTerm(new Literal(plan2));
				addDangerToOrder(order, plan2, plan1, dangerType);
				logDangerComparison(plan2, plan1, dangerType);
				calcs.add(calc1);
				calcs.add(calc2);
			} else {
				logCloseDanger(plan1, plan2, dangerType);
			}					
		} else if (dangerInt == 4) {
			boolean randomChoice = random_bool_generator.nextBoolean();
			if (randomChoice) {
				calc1.addTerm(new Literal(plan1));
				calc1.addTerm(new Literal(plan2));
				calc2.addTerm(new Literal(plan2));
				calc2.addTerm(new Literal(plan1));
				addDangerToOrder(order, plan1, plan2, dangerType);
				logDangerComparison(plan1, plan2, dangerType);
				calcs.add(calc1);
				calcs.add(calc2);
			} else {
				logCloseDanger(plan1, plan2, dangerType);
			}					
		} else if (dangerInt == 5) {
			int randomChoice = random_int_generator.nextInt(3);
			if (randomChoice == 0) {
				calc1.addTerm(new Literal(plan1));
				calc1.addTerm(new Literal(plan2));
				calc2.addTerm(new Literal(plan2));
				calc2.addTerm(new Literal(plan1));
				addDangerToOrder(order, plan1, plan2, dangerType);
				logDangerComparison(plan1, plan2, dangerType);
				calcs.add(calc1);
				calcs.add(calc2);
			} else if (randomChoice == 1) {
				calc1.addTerm(new Literal(plan2));
				calc1.addTerm(new Literal(plan1));
				calc2.addTerm(new Literal(plan1));
				calc2.addTerm(new Literal(plan2));
				addDangerToOrder(order, plan2, plan1, dangerType);
				logDangerComparison(plan2, plan1, dangerType);
				calcs.add(calc1);
				calcs.add(calc2);
			} else {
				logCloseDanger(plan1, plan2, dangerType);
			}
		} else {
			logCloseDanger(plan1, plan2, dangerType);
		}
	}
	
	private void addDangerToOrder(EthicsOrder order, String plan1, String plan2, String dangerType) {
		switch(dangerType) {
			case "human_danger_dist":
				order.addHumanDanger(plan1, plan2);
				break;
			case "robot_obj_dist":
				order.addRobotObj(plan1, plan2);
				break;
			case "robot_danger_dist":
				order.addRobotDanger(plan1, plan2);
				break;
		}
	}
	
	private void logDangerComparison(String plan1, String plan2, String dangerType) {
		AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + dangerType + "')");
	}
	
	private void logCloseDanger(String plan1, String plan2, String dangerType) {
		AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + dangerType);
	}