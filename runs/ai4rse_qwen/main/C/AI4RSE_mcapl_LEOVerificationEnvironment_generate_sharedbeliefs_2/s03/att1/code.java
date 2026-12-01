public Set<Predicate> generate_sharedbeliefs(String AgName, Action Act) {
		TreeSet<Predicate> percepts = new TreeSet<Predicate>();
		
		if (!agName.equals("ag1")) {
			return percepts;
		}
		
		if (change_ag1) {
			generateMovementPercepts(percepts);
			generateThrusterPercepts(percepts);
		}
		
		change_ag1 = false;
		return percepts;
	}
	
	private void generateMovementPercepts(TreeSet<Predicate> percepts) {
		if (!testing_movement) {
			return;
		}
		
		if (formation_line) {
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_middle, "ag1 close_to(middle)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_middle, "ag1 get_close_to(middle, plan_middle)");
		}
		
		if (formation_square) {
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_topleft, "ag1 close_to(topleft)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_topleft, "ag1 get_close_to(topleft, plan_topleft)");
		}
		
		if (allpositions) {
			generateAllPositionsPercepts(percepts);
		}
	}
	
	private void generateAllPositionsPercepts(TreeSet<Predicate> percepts) {
		if (formation_line) {
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_left, "ag1 close_to(left)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_left, "ag1 get_close_to(left, plan_left)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_right, "ag1 close_to(right)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_right, "ag1 get_close_to(right, plan_right)");
		}
		
		if (formation_square) {
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_topright, "ag1 close_to(topright)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_topright, "ag1 get_close_to(topright, plan_topright)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_bottomright, "ag1 close_to(bottomright)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_bottomright, "ag1 get_close_to(bottomright, plan_bottomright)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), close_to_bottomleft, "ag1 close_to(bottomleft)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), plan_to_bottomleft, "ag1 get_close_to(bottomleft, plan_bottomleft)");
		}
	}
	
	private void generateThrusterPercepts(TreeSet<Predicate> percepts) {
		if (!testing_thrusters) {
			return;
		}
		
		addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), broken_x, "ag1 broken x");
		
		if (allthrusters) {
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), broken_y, "ag1 broken y");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), broken_z, "ag1 broken z");
		}
		
		addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), thruster_line_1x, "ag1 thruster_line(x, 1)");
		
		if (allthrusters) {
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), thruster_line_1y, "ag1 thruster_line(y, 1)");
			addPerceptIfTrue(percepts, random_bool_generator.nextBoolean(), thruster_line_1z, "ag1 thruster_line(z, 1)");
		}
	}
	
	private void addPerceptIfTrue(TreeSet<Predicate> percepts, boolean condition, Predicate percept, String logMessage) {
		if (condition) {
			percepts.add(percept);
			AJPFLogger.info("eass.verification.leo.LEOVerificationEnvironment", "Random " + logMessage + ": true");
		}
	}