import java.util.ArrayList;
import java.util.Set;
import java.util.TreeSet;

public Set<PythonCalculation> generate_calcs() {
    TreeSet<PythonCalculation> calcs = new TreeSet<>();
    ArrayList<String> planStrings = generatePlanStrings();
    EthicsOrder order = new EthicsOrder(planStrings);

    for (int i = 1; i <= num_plans; i++) {
        for (int j = i + 1; j <= num_plans; j++) {
            String plan1 = "plan" + i;
            String plan2 = "plan" + j;

            processCalculation(calcs, order, plan1, plan2, "wait_time",
                (p1, p2) -> order.check_constraints_wait_time(p1, p2),
                (p1, p2) -> order.addWaitTime(p1, p2));

            processCalculation(calcs, order, plan1, plan2, "robot_walking_dist",
                (p1, p2) -> order.check_constraints_walking_time(p1, p2),
                (p1, p2) -> order.addWalkingTime(p1, p2));

            processHumanDangerCalculation(calcs, order, plan1, plan2);

            processComplexCalculation(calcs, order, plan1, plan2, "robot_obj_dist",
                (p1, p2) -> order.check_constraints_robot_obj(p1, p2),
                (p1, p2) -> order.addRobotObj(p1, p2));

            processComplexCalculation(calcs, order, plan1, plan2, "robot_danger_dist",
                (p1, p2) -> order.check_constraints_robot_danger(p1, p2),
                (p1, p2) -> order.addRobotDanger(p1, p2));
        }
    }

    return calcs;
}

private ArrayList<String> generatePlanStrings() {
    ArrayList<String> strings = new ArrayList<>();
    for (int i = 1; i <= num_plans; i++) {
        strings.add("plan" + i);
    }
    return strings;
}

private void processCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2,
                                String metric, ConstraintChecker constraintChecker, OrderUpdater orderUpdater) {
    PythonCalculation calc = new PythonCalculation(new Literal("plan1." + metric + "LTplan2." + metric));
    int result = constraintChecker.check(plan1, plan2);

    if (result == 1 || result == 4) {
        addTermsAndLog(calc, plan1, plan2, metric, orderUpdater);
    } else if (result == 2 || result == 3) {
        addTermsAndLog(calc, plan2, plan1, metric, orderUpdater);
    } else {
        boolean randomDecision = random_bool_generator.nextBoolean();
        if (randomDecision) {
            addTermsAndLog(calc, plan1, plan2, metric, orderUpdater);
        } else {
            addTermsAndLog(calc, plan2, plan1, metric, orderUpdater);
        }
    }
    calcs.add(calc);
}

private void processHumanDangerCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_human_danger_dist_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_human_danger_dist_"));
    int result = order.check_constraints_human_danger(plan1, plan2);

    if (result == 1 || result == 4 || result == 5) {
        handleHumanDangerCases(calcs, calc, calcFlip, plan1, plan2, result, (p1, p2) -> order.addHumanDanger(p1, p2));
    } else if (result == 2 || result == 3) {
        handleHumanDangerCases(calcs, calc, calcFlip, plan2, plan1, result, (p1, p2) -> order.addHumanDanger(p1, p2));
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
    }
}

private void processComplexCalculation(Set<PythonCalculation> calcs, EthicsOrder order, String plan1, String plan2,
                                       String metric, ConstraintChecker constraintChecker, OrderUpdater orderUpdater) {
    PythonCalculation calc = new PythonCalculation(new Literal("much_worse_plan1_plan2_" + metric + "_"));
    PythonCalculation calcFlip = new PythonCalculation(new Literal("much_worse_plan2_plan1_" + metric + "_"));
    int result = constraintChecker.check(plan1, plan2);

    if (result == 1 || result == 4 || result == 5) {
        handleComplexCases(calcs, calc, calcFlip, plan1, plan2, result, metric, orderUpdater);
    } else if (result == 2 || result == 3) {
        handleComplexCases(calcs, calc, calcFlip, plan2, plan1, result, metric, orderUpdater);
    } else {
        AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
    }
}

private void addTermsAndLog(PythonCalculation calc, String plan1, String plan2, String metric, OrderUpdater orderUpdater) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    orderUpdater.update(plan1, plan2);
    AJPFLogger.info(logname, plan1 + "." + metric + " less than " + plan2 + "." + metric);
}

private void handleHumanDangerCases(Set<PythonCalculation> calcs, PythonCalculation calc, PythonCalculation calcFlip,
                                    String plan1, String plan2, int result, OrderUpdater orderUpdater) {
    if (result == 5) {
        int randomDecision = random_int_generator.nextInt(3);
        if (randomDecision == 0) {
            addHumanDangerTermsAndLog(calcs, calc, calcFlip, plan1, plan2, orderUpdater);
        } else if (randomDecision == 1) {
            addHumanDangerTermsAndLog(calcs, calc, calcFlip, plan2, plan1, orderUpdater);
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close human_danger_dist");
        }
    } else {
        addHumanDangerTermsAndLog(calcs, calc, calcFlip, plan1, plan2, orderUpdater);
    }
}

private void handleComplexCases(Set<PythonCalculation> calcs, PythonCalculation calc, PythonCalculation calcFlip,
                                String plan1, String plan2, int result, String metric, OrderUpdater orderUpdater) {
    if (result == 5) {
        int randomDecision = random_int_generator.nextInt(3);
        if (randomDecision == 0) {
            addComplexTermsAndLog(calcs, calc, calcFlip, plan1, plan2, metric, orderUpdater);
        } else if (randomDecision == 1) {
            addComplexTermsAndLog(calcs, calc, calcFlip, plan2, plan1, metric, orderUpdater);
        } else {
            AJPFLogger.info(logname, plan1 + " and " + plan2 + " have close " + metric);
        }
    } else {
        addComplexTermsAndLog(calcs, calc, calcFlip, plan1, plan2, metric, orderUpdater);
    }
}

private void addHumanDangerTermsAndLog(Set<PythonCalculation> calcs, PythonCalculation calc, PythonCalculation calcFlip,
                                       String plan1, String plan2, OrderUpdater orderUpdater) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    calcs.add(calc);
    calcs.add(calcFlip);
    orderUpdater.update(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", 'human_danger_dist')");
}

private void addComplexTermsAndLog(Set<PythonCalculation> calcs, PythonCalculation calc, PythonCalculation calcFlip,
                                   String plan1, String plan2, String metric, OrderUpdater orderUpdater) {
    calc.addTerm(new Literal(plan1));
    calc.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan2));
    calcFlip.addTerm(new Literal(plan1));
    calcs.add(calc);
    calcs.add(calcFlip);
    orderUpdater.update(plan1, plan2);
    AJPFLogger.info(logname, "much_worse(" + plan1 + ", " + plan2 + ", '" + metric + "')");
}

@FunctionalInterface
private interface ConstraintChecker {
    int check(String plan1, String plan2);
}

@FunctionalInterface
private interface OrderUpdater {
    void update(String plan1, String plan2);
}