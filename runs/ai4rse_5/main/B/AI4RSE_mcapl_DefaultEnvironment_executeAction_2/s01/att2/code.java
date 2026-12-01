private static final Map<Integer, java.util.function.BiConsumer<String, String>> ACTION_LOGGERS =
        Map.of(
                AJPFLogger.INFO, AJPFLogger::info,
                AJPFLogger.FINE, AJPFLogger::fine,
                AJPFLogger.FINER, AJPFLogger::finer,
                AJPFLogger.FINEST, AJPFLogger::finest,
                AJPFLogger.WARNING, AJPFLogger::warning,
                AJPFLogger.SEVERE, AJPFLogger::severe);

private static final Set<Integer> INFORMATIONAL_LOG_LEVELS =
        Set.of(
                AJPFLogger.INFO,
                AJPFLogger.FINE,
                AJPFLogger.FINER,
                AJPFLogger.FINEST);

public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    recordLastAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, result);
    logCompletedAction(agName, act);
    checkMonitor(agName, act);

    return result;
}

private void recordLastAction(String agName, Action act) {
    if ("print".equals(act.getFunctor())) {
        return;
    }

    lastAgent = agName;
    lastAction = act;
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    switch (act.getFunctor()) {
        case "sum":
            executeArithmetic(act, result, (left, right) -> left + right);
            return;
        case "minus":
            executeArithmetic(act, result, (left, right) -> left - right);
            return;
        case "div":
            executeArithmetic(act, result, (left, right) -> left / right);
            return;
        case "times":
            executeArithmetic(act, result, (left, right) -> left * right);
            return;
        case "append":
            executeAppend(act, result);
            return;
        case "toString":
            executeToString(act, result);
            return;
        case "print":
            executePrint(act);
            return;
        case "printstate":
        case "printagentstate":
            executePrintState(agName, act);
            return;
        default:
            return;
    }
}

private void executeArithmetic(
        Action act,
        Unifier result,
        java.util.function.DoubleBinaryOperator operation) {

    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    double value = operation.applyAsDouble(left.solve(), right.solve());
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
    if (!(term instanceof VarTerm)) {
        return toPrintableGroundString(term);
    }

    VarTerm variable = (VarTerm) term;
    return variable.isGround()
            ? toPrintableGroundString(variable.getValue())
            : variable.toString();
}

private String toPrintableGroundString(Term term) {
    return term instanceof StringTerm
            ? ((StringTerm) term).getString()
            : term.toString();
}

private void executePrintState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    int level = act.getLogLevel();
    java.util.function.BiConsumer<String, String> logger =
            ACTION_LOGGERS.get(level);

    if (logger == null || isFilteredInformationalLevel(level)) {
        return;
    }

    logger.accept(logname, agName + " done " + printAction(act));
}

private boolean isFilteredInformationalLevel(int level) {
    return INFORMATIONAL_LOG_LEVELS.contains(level)
            && !AJPFLogger.ltInfo(logname);
}

private void checkMonitor(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMonitoredMessage(
                agName,
                (SendAction) act,
                monitorable);
        return;
    }

    checkMonitoredEvent(agName, act, monitorable);
}

private void checkMonitoredMessage(
        String agName,
        SendAction action,
        Monitorable monitorable) {

    Message message = action.getMessage(agName);
    String monitoredMessage = createMonitoredMessage(agName, message);

    if (!monitor.check(monitoredMessage)) {
        monitorable.manageProtocolViolation();
    }
}

private String createMonitoredMessage(String agName, Message message) {
    return "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";
}

private void checkMonitoredEvent(
        String agName,
        Action act,
        Monitorable monitorable) {

    String event = "event(" + agName + ", " + act + ")";

    if (event.equals(lastEvent)) {
        return;
    }

    lastEvent = event;

    if (!monitor.check(event)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}