private interface BuiltInAction {
    void execute(DefaultEnvironment environment, String agentName, Action action, Unifier result);
}

private interface NumericOperation {
    double apply(double left, double right);
}

private interface CompletionLogger {
    void log(DefaultEnvironment environment, String agentName, Action action);
}

private static final BuiltInAction NO_BUILT_IN_ACTION =
        (environment, agentName, action, result) -> { };

private static final CompletionLogger NO_COMPLETION_LOGGER =
        (environment, agentName, action) -> { };

private static final Map<String, BuiltInAction> BUILT_IN_ACTIONS = Map.of(
        "sum", (environment, agentName, action, result) ->
                environment.executeArithmetic(action, result, (left, right) -> left + right),
        "minus", (environment, agentName, action, result) ->
                environment.executeArithmetic(action, result, (left, right) -> left - right),
        "div", (environment, agentName, action, result) ->
                environment.executeArithmetic(action, result, (left, right) -> left / right),
        "times", (environment, agentName, action, result) ->
                environment.executeArithmetic(action, result, (left, right) -> left * right),
        "append", (environment, agentName, action, result) ->
                environment.executeAppend(action, result),
        "toString", (environment, agentName, action, result) ->
                environment.executeToString(action, result),
        "print", (environment, agentName, action, result) ->
                environment.executePrint(action),
        "printstate", (environment, agentName, action, result) ->
                environment.executePrintState(agentName, action),
        "printagentstate", (environment, agentName, action, result) ->
                environment.executePrintState(agentName, action));

private static final Map<Integer, CompletionLogger> INFORMATIONAL_LOGGERS = Map.of(
        AJPFLogger.INFO,
        (environment, agentName, action) ->
                AJPFLogger.info(environment.logname,
                        environment.completionMessage(agentName, action)),
        AJPFLogger.FINE,
        (environment, agentName, action) ->
                AJPFLogger.fine(environment.logname,
                        environment.completionMessage(agentName, action)),
        AJPFLogger.FINER,
        (environment, agentName, action) ->
                AJPFLogger.finer(environment.logname,
                        environment.completionMessage(agentName, action)),
        AJPFLogger.FINEST,
        (environment, agentName, action) ->
                AJPFLogger.finest(environment.logname,
                        environment.completionMessage(agentName, action)));

private static final Map<Integer, CompletionLogger> ALERT_LOGGERS = Map.of(
        AJPFLogger.SEVERE,
        (environment, agentName, action) ->
                AJPFLogger.severe(environment.logname,
                        environment.completionMessage(agentName, action)),
        AJPFLogger.WARNING,
        (environment, agentName, action) ->
                AJPFLogger.warning(environment.logname,
                        environment.completionMessage(agentName, action)));

public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    recordLastAction(agName, act);

    Unifier result = new Unifier();
    executeSendActionIfRequired(agName, act);
    executeBuiltInAction(agName, act, result);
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

private void executeSendActionIfRequired(String agName, Action act) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    BUILT_IN_ACTIONS
            .getOrDefault(act.getFunctor(), NO_BUILT_IN_ACTION)
            .execute(this, agName, act, result);
}

private void executeArithmetic(
        Action action,
        Unifier result,
        NumericOperation operation) {

    NumberTerm left = (NumberTerm) action.getTerm(0);
    NumberTerm right = (NumberTerm) action.getTerm(1);
    VarTerm target = (VarTerm) action.getTerm(2);

    double value = operation.apply(left.solve(), right.solve());
    result.unifies(target, new NumberTermImpl(value));
}

private void executeAppend(Action action, Unifier result) {
    StringTerm left = (StringTerm) action.getTerm(0);
    StringTerm right = (StringTerm) action.getTerm(1);
    VarTerm target = (VarTerm) action.getTerm(2);

    result.unifies(
            target,
            new StringTermImpl(left.getString() + right.getString()));
}

private void executeToString(Action action, Unifier result) {
    Term value = action.getTerm(0);
    VarTerm target = (VarTerm) action.getTerm(1);

    result.unifies(target, new StringTermImpl(value.toString()));
}

private void executePrint(Action action) {
    StringBuilder output = new StringBuilder();

    for (Term term : action.getTerms()) {
        output.append(printableValue(term));
    }

    System.out.println(output.toString());
    action.setLogLevel(AJPFLogger.FINER);
}

private String printableValue(Term term) {
    Term value = dereferenceGroundVariable(term);

    if (value instanceof StringTerm) {
        return ((StringTerm) value).getString();
    }

    return value.toString();
}

private Term dereferenceGroundVariable(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        return ((VarTerm) term).getValue();
    }

    return term;
}

private void executePrintState(String agName, Action action) {
    System.out.println(agentmap.get(agName).toString());
    action.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action action) {
    int logLevel = action.getLogLevel();

    if (AJPFLogger.ltInfo(logname)) {
        INFORMATIONAL_LOGGERS
                .getOrDefault(logLevel, NO_COMPLETION_LOGGER)
                .log(this, agName, action);
    }

    ALERT_LOGGERS
            .getOrDefault(logLevel, NO_COMPLETION_LOGGER)
            .log(this, agName, action);
}

private String completionMessage(String agName, Action action) {
    return agName + " done " + printAction(action);
}

private void checkMonitor(String agName, Action action) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (action instanceof SendAction) {
        checkMonitoredMessage(agName, (SendAction) action, monitorable);
        return;
    }

    checkMonitoredEvent(agName, action, monitorable);
}

private void checkMonitoredMessage(
        String agName,
        SendAction action,
        Monitorable monitorable) {

    Message message = action.getMessage(agName);

    if (!monitor.check(monitoredMessage(agName, message))) {
        monitorable.manageProtocolViolation();
    }
}

private String monitoredMessage(String agName, Message message) {
    return "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";
}

private void checkMonitoredEvent(
        String agName,
        Action action,
        Monitorable monitorable) {

    String event = "event(" + agName + ", " + action.toString() + ")";

    if (event.equals(lastEvent)) {
        return;
    }

    lastEvent = event;

    if (!monitor.check(event)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}