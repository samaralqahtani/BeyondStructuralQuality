private interface BuiltInAction {
    void execute(DefaultEnvironment environment, String agentName,
            Action action, Unifier result) throws AILexception;
}

private interface ArithmeticOperation {
    double apply(double left, double right);
}

private interface LogAction {
    void log(String loggerName, String message);
}

private static final BuiltInAction NO_ACTION =
        (environment, agentName, action, result) -> { };

private static final LogAction NO_LOG =
        (loggerName, message) -> { };

private static final Map<String, BuiltInAction> BUILT_IN_ACTIONS =
        createBuiltInActions();

private static final Map<Integer, LogAction> STANDARD_LOGGERS =
        createStandardLoggers();

private static final Map<Integer, LogAction> VERBOSE_LOGGERS =
        createVerboseLoggers();

private static Map<String, BuiltInAction> createBuiltInActions() {
    Map<String, BuiltInAction> actions = new VerifyMap<>();

    actions.put("sum", (environment, agentName, action, result) ->
            environment.executeArithmetic(
                    action, result, (left, right) -> left + right));
    actions.put("minus", (environment, agentName, action, result) ->
            environment.executeArithmetic(
                    action, result, (left, right) -> left - right));
    actions.put("div", (environment, agentName, action, result) ->
            environment.executeArithmetic(
                    action, result, (left, right) -> left / right));
    actions.put("times", (environment, agentName, action, result) ->
            environment.executeArithmetic(
                    action, result, (left, right) -> left * right));
    actions.put("append", (environment, agentName, action, result) ->
            environment.executeAppend(action, result));
    actions.put("toString", (environment, agentName, action, result) ->
            environment.executeToString(action, result));
    actions.put("print", (environment, agentName, action, result) ->
            environment.executePrint(action));
    actions.put("printstate", (environment, agentName, action, result) ->
            environment.executePrintState(agentName, action));
    actions.put("printagentstate",
            (environment, agentName, action, result) ->
                    environment.executePrintState(agentName, action));

    return actions;
}

private static Map<Integer, LogAction> createStandardLoggers() {
    Map<Integer, LogAction> loggers = new VerifyMap<>();
    loggers.put(AJPFLogger.SEVERE, AJPFLogger::severe);
    loggers.put(AJPFLogger.WARNING, AJPFLogger::warning);
    return loggers;
}

private static Map<Integer, LogAction> createVerboseLoggers() {
    Map<Integer, LogAction> loggers = new VerifyMap<>();
    loggers.put(AJPFLogger.INFO, AJPFLogger::info);
    loggers.put(AJPFLogger.FINE, AJPFLogger::fine);
    loggers.put(AJPFLogger.FINER, AJPFLogger::finer);
    loggers.put(AJPFLogger.FINEST, AJPFLogger::finest);
    return loggers;
}

public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    recordLastAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    BUILT_IN_ACTIONS
            .getOrDefault(act.getFunctor(), NO_ACTION)
            .execute(this, agName, act, result);

    logCompletedAction(agName, act);
    checkMonitor(agName, act);

    return result;
}

private void recordLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeArithmetic(Action act, Unifier result,
        ArithmeticOperation operation) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    double value = operation.apply(left.solve(), right.solve());
    result.unifies(target, new NumberTermImpl(value));
}

private void executeAppend(Action act, Unifier result) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    result.unifies(
            target,
            new StringTermImpl(left.getString() + right.getString()));
}

private void executeToString(Action act, Unifier result) {
    Term value = act.getTerm(0);
    VarTerm target = (VarTerm) act.getTerm(1);

    result.unifies(target, new StringTermImpl(value.toString()));
}

private void executePrint(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(toPrintableString(term));
    }

    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String toPrintableString(Term term) {
    Term printableTerm = dereferenceGroundVariable(term);

    if (printableTerm instanceof StringTerm) {
        return ((StringTerm) printableTerm).getString();
    }

    return printableTerm.toString();
}

private Term dereferenceGroundVariable(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        return ((VarTerm) term).getValue();
    }

    return term;
}

private void executePrintState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    int level = act.getLogLevel();
    String message = agName + " done " + printAction(act);

    STANDARD_LOGGERS
            .getOrDefault(level, NO_LOG)
            .log(logname, message);

    if (AJPFLogger.ltInfo(logname)) {
        VERBOSE_LOGGERS
                .getOrDefault(level, NO_LOG)
                .log(logname, message);
    }
}

private void checkMonitor(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMessageMonitor(agName, (SendAction) act, monitorable);
        return;
    }

    checkEventMonitor(agName, act, monitorable);
}

private void checkMessageMonitor(String agName, SendAction action,
        Monitorable monitorable) {
    Message message = action.getMessage(agName);
    String event = "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";

    reportViolationIfRejected(event, monitorable, false);
}

private void checkEventMonitor(String agName, Action act,
        Monitorable monitorable) {
    String event = "event(" + agName + ", " + act + ")";

    if (event.equals(lastEvent)) {
        return;
    }

    lastEvent = event;
    reportViolationIfRejected(event, monitorable, true);
}

private void reportViolationIfRejected(String event,
        Monitorable monitorable, boolean markInconsistent) {
    if (monitor.check(event)) {
        return;
    }

    if (markInconsistent) {
        consistent = false;
    }

    monitorable.manageProtocolViolation();
}