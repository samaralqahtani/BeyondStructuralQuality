private interface ActionHandler {
    void execute(String agentName, Action action, Unifier unifier);
}

private interface ArithmeticOperator {
    double apply(double left, double right);
}

private interface CompletedActionLogger {
    void log(String loggerName, String message);
}

private static final ActionHandler NO_ACTION =
        (agentName, action, unifier) -> { };

private static final CompletedActionLogger NO_LOG =
        (loggerName, message) -> { };

private static final java.util.Map<Integer, CompletedActionLogger> DETAILED_LOGGERS =
        createDetailedLoggers();

private static final java.util.Map<Integer, CompletedActionLogger> IMPORTANT_LOGGERS =
        createImportantLoggers();

private final java.util.Map<String, ActionHandler> actionHandlers =
        createActionHandlers();

public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    String functor = act.getFunctor();
    rememberAction(agName, act, functor);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    actionHandlers.getOrDefault(functor, NO_ACTION)
            .execute(agName, act, unifier);

    logCompletedAction(agName, act);
    checkProtocolCompliance(agName, act);

    return unifier;
}

private java.util.Map<String, ActionHandler> createActionHandlers() {
    java.util.Map<String, ActionHandler> handlers = new java.util.HashMap<>();

    handlers.put("sum",
            (agent, action, unifier) ->
                    executeArithmetic(action, unifier, (left, right) -> left + right));
    handlers.put("minus",
            (agent, action, unifier) ->
                    executeArithmetic(action, unifier, (left, right) -> left - right));
    handlers.put("div",
            (agent, action, unifier) ->
                    executeArithmetic(action, unifier, (left, right) -> left / right));
    handlers.put("times",
            (agent, action, unifier) ->
                    executeArithmetic(action, unifier, (left, right) -> left * right));
    handlers.put("append",
            (agent, action, unifier) -> executeAppend(action, unifier));
    handlers.put("toString",
            (agent, action, unifier) -> executeToString(action, unifier));
    handlers.put("print",
            (agent, action, unifier) -> executePrint(action));
    handlers.put("printstate",
            (agent, action, unifier) -> executePrintState(agent, action));
    handlers.put("printagentstate",
            (agent, action, unifier) -> executePrintState(agent, action));

    return java.util.Collections.unmodifiableMap(handlers);
}

private static java.util.Map<Integer, CompletedActionLogger> createDetailedLoggers() {
    java.util.Map<Integer, CompletedActionLogger> loggers = new java.util.HashMap<>();

    loggers.put(AJPFLogger.INFO, AJPFLogger::info);
    loggers.put(AJPFLogger.FINE, AJPFLogger::fine);
    loggers.put(AJPFLogger.FINER, AJPFLogger::finer);
    loggers.put(AJPFLogger.FINEST, AJPFLogger::finest);

    return java.util.Collections.unmodifiableMap(loggers);
}

private static java.util.Map<Integer, CompletedActionLogger> createImportantLoggers() {
    java.util.Map<Integer, CompletedActionLogger> loggers = new java.util.HashMap<>();

    loggers.put(AJPFLogger.SEVERE, AJPFLogger::severe);
    loggers.put(AJPFLogger.WARNING, AJPFLogger::warning);

    return java.util.Collections.unmodifiableMap(loggers);
}

private void rememberAction(String agName, Action act, String functor) {
    if (!"print".equals(functor)) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeArithmetic(
        Action action,
        Unifier unifier,
        ArithmeticOperator operator) {

    double left = ((NumberTerm) action.getTerm(0)).solve();
    double right = ((NumberTerm) action.getTerm(1)).solve();
    VarTerm result = (VarTerm) action.getTerm(2);

    unifier.unifies(
            result,
            new NumberTermImpl(operator.apply(left, right)));
}

private void executeAppend(Action action, Unifier unifier) {
    String left = ((StringTerm) action.getTerm(0)).getString();
    String right = ((StringTerm) action.getTerm(1)).getString();
    VarTerm result = (VarTerm) action.getTerm(2);

    unifier.unifies(result, new StringTermImpl(left + right));
}

private void executeToString(Action action, Unifier unifier) {
    Term value = action.getTerm(0);
    VarTerm result = (VarTerm) action.getTerm(1);

    unifier.unifies(result, new StringTermImpl(value.toString()));
}

private void executePrint(Action action) {
    StringBuilder output = new StringBuilder();

    for (Term term : action.getTerms()) {
        output.append(toPrintableString(term));
    }

    System.out.println(output);
    action.setLogLevel(AJPFLogger.FINER);
}

private String toPrintableString(Term term) {
    if (term instanceof VarTerm) {
        VarTerm variable = (VarTerm) term;
        return variable.isGround()
                ? printableGroundValue(variable.getValue())
                : variable.toString();
    }

    return printableGroundValue(term);
}

private String printableGroundValue(Term term) {
    return term instanceof StringTerm
            ? ((StringTerm) term).getString()
            : term.toString();
}

private void executePrintState(String agName, Action action) {
    System.out.println(agentmap.get(agName).toString());
    action.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action action) {
    int level = action.getLogLevel();
    CompletedActionLogger logger = IMPORTANT_LOGGERS.getOrDefault(level, NO_LOG);

    if (AJPFLogger.ltInfo(logname)) {
        logger = DETAILED_LOGGERS.getOrDefault(level, logger);
    }

    logger.log(logname, agName + " done " + printAction(action));
}

private void checkProtocolCompliance(String agName, Action action) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (action instanceof SendAction) {
        checkMessageProtocol(agName, (SendAction) action, monitorable);
        return;
    }

    checkEventProtocol(agName, action, monitorable);
}

private void checkMessageProtocol(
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

private void checkEventProtocol(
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