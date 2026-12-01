private interface ActionHandler {
    void execute(String agentName, Action action, Unifier unifier);
}

private static final ActionHandler NO_ACTION =
        (agentName, action, unifier) -> { };

private static final java.util.function.BiConsumer<String, String> NO_LOG =
        (loggerName, message) -> { };

private static final java.util.Map<String, java.util.function.DoubleBinaryOperator>
        ARITHMETIC_OPERATIONS = createArithmeticOperations();

private static final java.util.Map<Integer, java.util.function.BiConsumer<String, String>>
        ACTION_LOGGERS = createActionLoggers();

private final java.util.Map<String, ActionHandler> builtInActions =
        createBuiltInActions();

public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    rememberLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    builtInActions
            .getOrDefault(act.getFunctor(), NO_ACTION)
            .execute(agName, act, unifier);

    logCompletedAction(agName, act);
    monitorAction(agName, act);

    return unifier;
}

private java.util.Map<String, ActionHandler> createBuiltInActions() {
    java.util.Map<String, ActionHandler> actions = new java.util.HashMap<>();

    actions.put("sum", this::executeArithmeticAction);
    actions.put("minus", this::executeArithmeticAction);
    actions.put("div", this::executeArithmeticAction);
    actions.put("times", this::executeArithmeticAction);
    actions.put("append", this::executeAppendAction);
    actions.put("toString", this::executeToStringAction);
    actions.put("print", this::executePrintAction);
    actions.put("printstate", this::executePrintStateAction);
    actions.put("printagentstate", this::executePrintStateAction);

    return java.util.Collections.unmodifiableMap(actions);
}

private static java.util.Map<String, java.util.function.DoubleBinaryOperator>
        createArithmeticOperations() {
    java.util.Map<String, java.util.function.DoubleBinaryOperator> operations =
            new java.util.HashMap<>();

    operations.put("sum", (left, right) -> left + right);
    operations.put("minus", (left, right) -> left - right);
    operations.put("div", (left, right) -> left / right);
    operations.put("times", (left, right) -> left * right);

    return java.util.Collections.unmodifiableMap(operations);
}

private static java.util.Map<Integer, java.util.function.BiConsumer<String, String>>
        createActionLoggers() {
    java.util.Map<Integer, java.util.function.BiConsumer<String, String>> loggers =
            new java.util.HashMap<>();

    loggers.put(
            AJPFLogger.INFO,
            detailedLogger((name, message) -> AJPFLogger.info(name, message)));
    loggers.put(
            AJPFLogger.FINE,
            detailedLogger((name, message) -> AJPFLogger.fine(name, message)));
    loggers.put(
            AJPFLogger.FINER,
            detailedLogger((name, message) -> AJPFLogger.finer(name, message)));
    loggers.put(
            AJPFLogger.FINEST,
            detailedLogger((name, message) -> AJPFLogger.finest(name, message)));
    loggers.put(
            AJPFLogger.SEVERE,
            (name, message) -> AJPFLogger.severe(name, message));
    loggers.put(
            AJPFLogger.WARNING,
            (name, message) -> AJPFLogger.warning(name, message));

    return java.util.Collections.unmodifiableMap(loggers);
}

private static java.util.function.BiConsumer<String, String> detailedLogger(
        java.util.function.BiConsumer<String, String> logger) {
    return (name, message) -> {
        if (AJPFLogger.ltInfo(name)) {
            logger.accept(name, message);
        }
    };
}

private void rememberLastAction(String agName, Action act) {
    if ("print".equals(act.getFunctor())) {
        return;
    }

    lastAgent = agName;
    lastAction = act;
}

private void executeArithmeticAction(
        String agName, Action act, Unifier unifier) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    double value = ARITHMETIC_OPERATIONS
            .get(act.getFunctor())
            .applyAsDouble(left.solve(), right.solve());

    unifier.unifies(result, new NumberTermImpl(value));
}

private void executeAppendAction(
        String agName, Action act, Unifier unifier) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    unifier.unifies(
            result,
            new StringTermImpl(left.getString() + right.getString()));
}

private void executeToStringAction(
        String agName, Action act, Unifier unifier) {
    Term value = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(value.toString()));
}

private void executePrintAction(
        String agName, Action act, Unifier unifier) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(toPrintableString(term));
    }

    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String toPrintableString(Term term) {
    if (term instanceof VarTerm) {
        VarTerm variable = (VarTerm) term;
        return variable.isGround()
                ? toPrintableString(variable.getValue())
                : variable.toString();
    }

    return term instanceof StringTerm
            ? ((StringTerm) term).getString()
            : term.toString();
}

private void executePrintStateAction(
        String agName, Action act, Unifier unifier) {
    System.out.println(agentmap.get(agName));
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);

    ACTION_LOGGERS
            .getOrDefault(act.getLogLevel(), NO_LOG)
            .accept(logname, message);
}

private void monitorAction(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        monitorSendAction(agName, (SendAction) act, monitorable);
        return;
    }

    monitorEventAction(agName, act, monitorable);
}

private void monitorSendAction(
        String agName,
        SendAction action,
        Monitorable monitorable) {
    Message message = action.getMessage(agName);
    String monitoredMessage = "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";

    if (!monitor.check(monitoredMessage)) {
        monitorable.manageProtocolViolation();
    }
}

private void monitorEventAction(
        String agName,
        Action action,
        Monitorable monitorable) {
    String event = "event(" + agName + ", " + action + ")";

    if (event.equals(lastEvent)) {
        return;
    }

    lastEvent = event;

    if (!monitor.check(event)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}