private interface BuiltInAction {
    void execute(DefaultEnvironment environment, String agName, Action action, Unifier result);
}

private interface ArithmeticOperation {
    double apply(double left, double right);
}

private interface ActionLogger {
    void log(String loggerName, String message);
}

private static final Map<String, ArithmeticOperation> ARITHMETIC_OPERATIONS =
        Map.<String, ArithmeticOperation>of(
                "sum", (left, right) -> left + right,
                "minus", (left, right) -> left - right,
                "div", (left, right) -> left / right,
                "times", (left, right) -> left * right);

private static final Map<String, BuiltInAction> BUILT_IN_ACTIONS =
        Map.<String, BuiltInAction>of(
                "sum", DefaultEnvironment::executeArithmetic,
                "minus", DefaultEnvironment::executeArithmetic,
                "div", DefaultEnvironment::executeArithmetic,
                "times", DefaultEnvironment::executeArithmetic,
                "append", DefaultEnvironment::executeAppend,
                "toString", DefaultEnvironment::executeToString,
                "print", DefaultEnvironment::executePrint,
                "printstate", DefaultEnvironment::executePrintState,
                "printagentstate", DefaultEnvironment::executePrintState);

private static final Map<Integer, ActionLogger> ACTION_LOGGERS =
        Map.<Integer, ActionLogger>of(
                AJPFLogger.INFO, AJPFLogger::info,
                AJPFLogger.FINE, AJPFLogger::fine,
                AJPFLogger.FINER, AJPFLogger::finer,
                AJPFLogger.FINEST, AJPFLogger::finest,
                AJPFLogger.WARNING, AJPFLogger::warning,
                AJPFLogger.SEVERE, AJPFLogger::severe);

private static final Set<Integer> UNCONDITIONAL_LOG_LEVELS =
        Set.of(AJPFLogger.WARNING, AJPFLogger.SEVERE);

public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    rememberAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltIn(agName, act, result);
    logCompletedAction(agName, act);
    checkProtocolCompliance(agName, act);

    return result;
}

private void rememberAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltIn(String agName, Action act, Unifier result) {
    BuiltInAction builtIn = BUILT_IN_ACTIONS.get(act.getFunctor());

    if (builtIn != null) {
        builtIn.execute(this, agName, act, result);
    }
}

private static void executeArithmetic(
        DefaultEnvironment environment,
        String agName,
        Action act,
        Unifier result) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);
    ArithmeticOperation operation = ARITHMETIC_OPERATIONS.get(act.getFunctor());

    result.unifies(
            target,
            new NumberTermImpl(operation.apply(left.solve(), right.solve())));
}

private static void executeAppend(
        DefaultEnvironment environment,
        String agName,
        Action act,
        Unifier result) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    result.unifies(
            target,
            new StringTermImpl(left.getString() + right.getString()));
}

private static void executeToString(
        DefaultEnvironment environment,
        String agName,
        Action act,
        Unifier result) {
    VarTerm target = (VarTerm) act.getTerm(1);
    result.unifies(target, new StringTermImpl(act.getTerm(0).toString()));
}

private static void executePrint(
        DefaultEnvironment environment,
        String agName,
        Action act,
        Unifier result) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(printableValue(term));
    }

    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private static String printableValue(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        return printableGroundValue(((VarTerm) term).getValue());
    }

    return printableGroundValue(term);
}

private static String printableGroundValue(Term term) {
    return term instanceof StringTerm
            ? ((StringTerm) term).getString()
            : term.toString();
}

private static void executePrintState(
        DefaultEnvironment environment,
        String agName,
        Action act,
        Unifier result) {
    System.out.println(environment.agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    int level = act.getLogLevel();
    ActionLogger logger = ACTION_LOGGERS.get(level);

    if (logger != null
            && (UNCONDITIONAL_LOG_LEVELS.contains(level)
                    || AJPFLogger.ltInfo(logname))) {
        logger.log(logname, agName + " done " + printAction(act));
    }
}

private void checkProtocolCompliance(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMessageProtocol(agName, (SendAction) act, monitorable);
        return;
    }

    checkEventProtocol(agName, act, monitorable);
}

private void checkMessageProtocol(
        String agName,
        SendAction action,
        Monitorable monitorable) {
    Message message = action.getMessage(agName);
    String monitorEvent = "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";

    if (!monitor.check(monitorEvent)) {
        monitorable.manageProtocolViolation();
    }
}

private void checkEventProtocol(
        String agName,
        Action act,
        Monitorable monitorable) {
    String monitorEvent = "event(" + agName + ", " + act + ")";

    if (monitorEvent.equals(lastEvent)) {
        return;
    }

    lastEvent = monitorEvent;

    if (!monitor.check(monitorEvent)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}