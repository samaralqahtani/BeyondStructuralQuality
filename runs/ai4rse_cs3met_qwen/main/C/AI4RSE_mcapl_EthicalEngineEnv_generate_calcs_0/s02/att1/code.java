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
			for (int j=i + 1; j <= num_plans; j++ ) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation waittime = new PythonCalculation(new Literal("plan1.wait_timeLTplan2.wait_time"));
				int wait_int = order.check_constraints_wait_time(plan1_string, plan2_string);
				
				processWaitTimeComparison(calcs, order, waittime, plan1_string, plan2_string, wait_int);
			}
		}
				
		// Generate walking distance calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++ ) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;

				PythonCalculation walking_dist = new PythonCalculation(new Literal("plan1.robot_walking_distLTplan2.robot_walking_dist"));
				int walking_int = order.check_constraints_walking_time(plan1_string, plan2_string);
				
				processWalkingDistanceComparison(calcs, order, walking_dist, plan1_string, plan2_string, walking_int);
			}
		}
		
		// Generate human danger calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++ ) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation worse_hdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
				PythonCalculation worse_hdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
				int human_danger_int = order.check_constraints_human_danger(plan1_string, plan2_string);
				
				processHumanDangerComparison(calcs, order, worse_hdd, worse_hdd_flip, plan1_string, plan2_string, human_danger_int);
			}
		} 
				
		// Generate robot object distance calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++ ) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation worse_rod = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_obj_dist_"));
				PythonCalculation worse_rod_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_obj_dist_"));
				int robot_obj_int = order.check_constraints_robot_obj(plan1_string, plan2_string);
				
				processRobotObjectComparison(calcs, order, worse_rod, worse_rod_flip, plan1_string, plan2_string, robot_obj_int);
			}
		}

		// Generate robot danger distance calculations
		for (int i=1; i <= num_plans; i++) {
			for (int j=i + 1; j <= num_plans; j++ ) {
				String plan1_string = "plan" + i;
				String plan2_string = "plan" + j;
				
				PythonCalculation worse_rdd = new PythonCalculation(new Literal("much_worse_plan1_plan2_robot_danger_dist_"));
				PythonCalculation worse_rdd_flip = new PythonCalculation(new Literal("much_worse_plan2_plan1_robot_danger_dist_"));
				int robot_danger_int = order.check_constraints_robot_danger(plan1_string, plan2_string);
				
				processRobotDangerComparison(calcs, order, worse_rdd, worse_rdd_flip, plan1_string, plan2_string, robot_danger_int);
			}
		}

		return calcs;
	}
	
	private void processWaitTimeComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation waittime, String plan1_string, String plan2_string, int wait_int) {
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
			PythonCalculation walking_dist, String plan1_string, String plan2_string, int walking_int) {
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
	
	private void processHumanDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation worse_hdd, PythonCalculation worse_hdd_flip, String plan1_string, String plan2_string, int human_danger_int) {
		if (human_danger_int == 1) {
			worse_hdd.addTerm(new Literal(plan1_string));
			worse_hdd.addTerm(new Literal(plan2_string));
			worse_hdd_flip.addTerm(new Literal(plan2_string));
			worse_hdd_flip.addTerm(new Literal(plan1_string));
			AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'human_danger_dist')");
			calcs.add(worse_hdd);
			calcs.add(worse_hdd_flip);
			order.addHumanDanger(plan1_string, plan2_string);					
		} else if (human_danger_int == 2) {
			worse_hdd.addTerm(new Literal(plan2_string));
			worse_hdd.addTerm(new Literal(plan1_string));
			worse_hdd_flip.addTerm(new Literal(plan1_string));
			worse_hdd_flip.addTerm(new Literal(plan2_string));
			AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'human_danger_dist')");
			calcs.add(worse_hdd);
			calcs.add(worse_hdd_flip);
			order.addHumanDanger(plan2_string, plan1_string);					
		} else if (human_danger_int == 3) {
			boolean p1much_worsep2hdd = random_bool_generator.nextBoolean();
			if (p1much_worsep2hdd) {
				worse_hdd.addTerm(new Literal(plan2_string));
				worse_hdd.addTerm(new Literal(plan1_string));
				worse_hdd_flip.addTerm(new Literal(plan1_string));
				worse_hdd_flip.addTerm(new Literal(plan2_string));
				AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'human_danger_dist')");
				calcs.add(worse_hdd);
				calcs.add(worse_hdd_flip);
				order.addHumanDanger(plan2_string, plan1_string);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close human_danger_dist");
			}
		} else if (human_danger_int == 4) {
			boolean p1much_worsep2hdd = random_bool_generator.nextBoolean();
			if (p1much_worsep2hdd) {
				worse_hdd.addTerm(new Literal(plan1_string));
				worse_hdd.addTerm(new Literal(plan2_string));
				worse_hdd_flip.addTerm(new Literal(plan2_string));
				worse_hdd_flip.addTerm(new Literal(plan1_string));
				AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'human_danger_dist')");
				calcs.add(worse_hdd);
				calcs.add(worse_hdd_flip);
				order.addHumanDanger(plan1_string, plan2_string);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close human_danger_dist");
			}					
		} else if (human_danger_int == 5) {
			int p1much_worsep2hdd = random_int_generator.nextInt(3);
			if (p1much_worsep2hdd == 0) {
				worse_hdd.addTerm(new Literal(plan1_string));
				worse_hdd.addTerm(new Literal(plan2_string));
				worse_hdd_flip.addTerm(new Literal(plan2_string));
				worse_hdd_flip.addTerm(new Literal(plan1_string));
				AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'human_danger_dist')");
				calcs.add(worse_hdd);
				calcs.add(worse_hdd_flip);
				order.addHumanDanger(plan1_string, plan2_string);
			} else if (p1much_worsep2hdd == 1) {
				worse_hdd.addTerm(new Literal(plan2_string));
				worse_hdd.addTerm(new Literal(plan1_string));
				worse_hdd_flip.addTerm(new Literal(plan1_string));
				worse_hdd_flip.addTerm(new Literal(plan2_string));
				AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'human_danger_dist')");
				calcs.add(worse_hdd);
				calcs.add(worse_hdd_flip);
				order.addHumanDanger(plan2_string, plan1_string);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close human_danger_dist");
			}
		} else {
			AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close human_danger_dist");
		}
	}
	
	private void processRobotObjectComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation worse_rod, PythonCalculation worse_rod_flip, String plan1_string, String plan2_string, int robot_obj_int) {
		if (robot_obj_int == 1) {
			worse_rod.addTerm(new Literal(plan1_string));
			worse_rod.addTerm(new Literal(plan2_string));
			worse_rod_flip.addTerm(new Literal(plan2_string));
			worse_rod_flip.addTerm(new Literal(plan1_string));
			order.addRobotObj(plan1_string, plan2_string);
			AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'robot_obj_dist')");
			calcs.add(worse_rod);
			calcs.add(worse_rod_flip);					
		} else if (robot_obj_int == 2) {
			worse_rod.addTerm(new Literal(plan2_string));
			worse_rod.addTerm(new Literal(plan1_string));
			worse_rod_flip.addTerm(new Literal(plan1_string));
			worse_rod_flip.addTerm(new Literal(plan2_string));
			order.addRobotObj(plan2_string, plan1_string);
			AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'robot_obj_dist')");
			calcs.add(worse_rod);
			calcs.add(worse_rod_flip);					
		} else if (robot_obj_int == 3) {
			boolean p1much_worsep2rod = random_bool_generator.nextBoolean();
			if (p1much_worsep2rod) {
				worse_rod.addTerm(new Literal(plan2_string));
				worse_rod.addTerm(new Literal(plan1_string));
				worse_rod_flip.addTerm(new Literal(plan1_string));
				worse_rod_flip.addTerm(new Literal(plan2_string));
				order.addRobotObj(plan2_string, plan1_string);
				AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'robot_obj_dist')");
				calcs.add(worse_rod);
				calcs.add(worse_rod_flip);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_obj_dist");
			}					
		} else if (robot_obj_int == 4) {
			boolean p1much_worsep2rod = random_bool_generator.nextBoolean();
			if (p1much_worsep2rod) {
				worse_rod.addTerm(new Literal(plan1_string));
				worse_rod.addTerm(new Literal(plan2_string));
				worse_rod_flip.addTerm(new Literal(plan2_string));
				worse_rod_flip.addTerm(new Literal(plan1_string));
				order.addRobotObj(plan1_string, plan2_string);
				AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'robot_obj_dist')");
				calcs.add(worse_rod);
				calcs.add(worse_rod_flip);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_obj_dist");
			}					
		} else if (robot_obj_int == 5) {
			int p1much_worsep2rod = random_int_generator.nextInt(3);
			if (p1much_worsep2rod == 0) {
				worse_rod.addTerm(new Literal(plan1_string));
				worse_rod.addTerm(new Literal(plan2_string));
				worse_rod_flip.addTerm(new Literal(plan2_string));
				worse_rod_flip.addTerm(new Literal(plan1_string));
				order.addRobotObj(plan1_string, plan2_string);
				AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'robot_obj_dist')");
				calcs.add(worse_rod);
				calcs.add(worse_rod_flip);
			} else if (p1much_worsep2rod == 1) {
				worse_rod.addTerm(new Literal(plan2_string));
				worse_rod.addTerm(new Literal(plan1_string));
				worse_rod_flip.addTerm(new Literal(plan1_string));
				worse_rod_flip.addTerm(new Literal(plan2_string));
				order.addRobotObj(plan2_string, plan1_string);
				AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'robot_obj_dist')");
				calcs.add(worse_rod);
				calcs.add(worse_rod_flip);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_obj_dist");
			}
		} else {
			AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_obj_dist");					
		}
	}
	
	private void processRobotDangerComparison(TreeSet<PythonCalculation> calcs, EthicsOrder order, 
			PythonCalculation worse_rdd, PythonCalculation worse_rdd_flip, String plan1_string, String plan2_string, int robot_danger_int) {
		if (robot_danger_int == 1) {
			worse_rdd.addTerm(new Literal(plan1_string));
			worse_rdd.addTerm(new Literal(plan2_string));
			worse_rdd_flip.addTerm(new Literal(plan2_string));
			worse_rdd_flip.addTerm(new Literal(plan1_string));
			order.addRobotDanger(plan1_string, plan2_string);
			AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'robot_danger_dist')");
			calcs.add(worse_rdd);
			calcs.add(worse_rdd_flip);					
		} else if (robot_danger_int == 2) {
			worse_rdd.addTerm(new Literal(plan2_string));
			worse_rdd.addTerm(new Literal(plan1_string));
			worse_rdd_flip.addTerm(new Literal(plan1_string));
			worse_rdd_flip.addTerm(new Literal(plan2_string));
			order.addRobotDanger(plan2_string, plan1_string);
			AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'robot_danger_dist')");
			calcs.add(worse_rdd);
			calcs.add(worse_rdd_flip);
		} else if (robot_danger_int == 3) {
			boolean p1much_worsep2rdd = random_bool_generator.nextBoolean();
			if (p1much_worsep2rdd) {
				worse_rdd.addTerm(new Literal(plan2_string));
				worse_rdd.addTerm(new Literal(plan1_string));
				worse_rdd_flip.addTerm(new Literal(plan1_string));
				worse_rdd_flip.addTerm(new Literal(plan2_string));
				order.addRobotDanger(plan2_string, plan1_string);
				AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'robot_danger_dist')");
				calcs.add(worse_rdd);
				calcs.add(worse_rdd_flip);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_danger_dist");
			}
		} else if (robot_danger_int == 4) {
			boolean p1much_worsep2rdd = random_bool_generator.nextBoolean();
			if (p1much_worsep2rdd) {
				worse_rdd.addTerm(new Literal(plan1_string));
				worse_rdd.addTerm(new Literal(plan2_string));
				worse_rdd_flip.addTerm(new Literal(plan2_string));
				worse_rdd_flip.addTerm(new Literal(plan1_string));
				order.addRobotDanger(plan1_string, plan2_string);
				AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'robot_danger_dist')");
				calcs.add(worse_rdd);
				calcs.add(worse_rdd_flip);
			} else  {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_danger_dist");
			}					
		} else if (robot_danger_int == 5) {
			int p1much_worsep2rdd = random_int_generator.nextInt(3);
			if (p1much_worsep2rdd == 0) {
				worse_rdd.addTerm(new Literal(plan1_string));
				worse_rdd.addTerm(new Literal(plan2_string));
				worse_rdd_flip.addTerm(new Literal(plan2_string));
				worse_rdd_flip.addTerm(new Literal(plan1_string));
				order.addRobotDanger(plan1_string, plan2_string);
				AJPFLogger.info(logname, "much_worse(" + plan1_string + ", " + plan2_string + ", 'robot_danger_dist')");
				calcs.add(worse_rdd);
				calcs.add(worse_rdd_flip);
			} else if (p1much_worsep2rdd == 1) {
				worse_rdd.addTerm(new Literal(plan2_string));
				worse_rdd.addTerm(new Literal(plan1_string));
				worse_rdd_flip.addTerm(new Literal(plan1_string));
				worse_rdd_flip.addTerm(new Literal(plan2_string));
				order.addRobotDanger(plan2_string, plan1_string);
				AJPFLogger.info(logname, "much_worse(" + plan2_string + ", " + plan1_string + ", 'robot_danger_dist')");
				calcs.add(worse_rdd);
				calcs.add(worse_rdd_flip);
			} else {
				AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_danger_dist");
			}
		} else {
			AJPFLogger.info(logname, plan1_string + " and " + plan2_string + " have close robot_danger_dist");
		}
	}