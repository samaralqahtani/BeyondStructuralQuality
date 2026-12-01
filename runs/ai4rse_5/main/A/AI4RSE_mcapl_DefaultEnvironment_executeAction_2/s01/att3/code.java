public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    rememberLastAction(agName, act);

    Unifier unifier = new Unifier();

    executeSendIfRequired(agName, act);
    executeBuiltInAction(agName, act, unifier);
    logCompletedAction(agName, act);
    checkProtocolCompliance(agName, act);

    return unifier;
}

private void rememberLastAction(String agName, Action act) {
    if ("print".equals(act.getFunctor())) {
        return;
    }

    lastAgent = agName;
    lastAction = act;
}

private void executeSendIfRequired(String agName, Action act) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
}

private void executeBuiltInAction(
        String agName,
        Action act,
        Unifier unifier) {

    switch (act.getFunctor()) {
        case "sum":
            executeSum(act, unifier);
            break;
        case "minus":
            executeSubtraction(act, unifier);
            break;
        case "div":
            executeDivision(act, unifier);
            break;
        case "times":
            executeMultiplication(act, unifier);
            break;
        case "append":
            executeAppend(act, unifier);
            break;
        case "toString":
            executeToString(act, unifier);
            break;
        case "print":
            executePrint(act);
            break;
        case "printstate":
        case "printagentstate":
            executePrintState(agName, act);
            break;
        default:
            break;
    }
}

private void executeSum(Action act, Unifier unifier) {
    unifyNumericResult(
            act,
            unifier,
            numericValue(act, 0) + numericValue(act, 1));
}

private void executeSubtraction(Action act, Unifier unifier) {
    unifyNumericResult(
            act,
            unifier,
            numericValue(act, 0) - numericValue(act, 1));
}

private void executeDivision(Action act, Unifier unifier) {
    unifyNumericResult(
            act,
            unifier,
            numericValue(act, 0) / numericValue(act, 1));
}

private void executeMultiplication(Action act, Unifier unifier) {
    unifyNumericResult(
            act,
            unifier,
            numericValue(act, 0) * numericValue(act, 1));
}

private double numericValue(Action act, int index) {
    return ((NumberTerm) act.getTerm(index)).solve();
}

private void unifyNumericResult(
        Action act,
        Unifier unifier,
        double result) {

    unifier.unifies(
            (VarTerm) act.getTerm(2),
            new NumberTermImpl(result));
}

private void executeAppend(Action act, Unifier unifier) {
    String left = ((StringTerm) act.getTerm(0)).getString();
    String right = ((StringTerm) act.getTerm(1)).getString();

    unifier.unifies(
            (VarTerm) act.getTerm(2),
            new StringTermImpl(left + right));
}

private void executeToString(Action act, Unifier unifier) {
    unifier.unifies(
            (VarTerm) act.getTerm(1),
            new StringTermImpl(act.getTerm(0).toString()));
}

private void executePrint(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(formatForPrinting(term));
    }

    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String formatForPrinting(Term term) {
    if (!(term instanceof VarTerm)) {
        return formatGroundTerm(term);
    }

    VarTerm variable = (VarTerm) term;
    if (!variable.isGround()) {
        return variable.toString();
    }

    return formatGroundTerm(variable.getValue());
}

private String formatGroundTerm(Term term) {
    if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    }

    return term.toString();
}

private void executePrintState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    logDetailedAction(agName, act);
    logImportantAction(agName, act);
}

private void logDetailedAction(String agName, Action act) {
    if (!AJPFLogger.ltInfo(logname)) {
        return;
    }

    String message = completedActionMessage(agName, act);

    switch (act.getLogLevel()) {
        case AJPFLogger.INFO:
            AJPFLogger.info(logname, message);
            break;
        case AJPFLogger.FINE:
            AJPFLogger.fine(logname, message);
            break;
        case AJPFLogger.FINER:
            AJPFLogger.finer(logname, message);
            break;
        case AJPFLogger.FINEST:
            AJPFLogger.finest(logname, message);
            break;
        default:
            break;
    }
}

private void logImportantAction(String agName, Action act) {
    String message;

    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            message = completedActionMessage(agName, act);
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            message = completedActionMessage(agName, act);
            AJPFLogger.warning(logname, message);
            break;
        default:
            break;
    }
}

private String completedActionMessage(String agName, Action act) {
    return agName + " done " + printAction(act);
}

private void checkProtocolCompliance(String agName, Action act) {
    if (!(this instanceof Monitorable)) {
        return;
    }

    if (!consistent) {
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
    String protocolMessage = createProtocolMessage(agName, message);

    if (!monitor.check(protocolMessage)) {
        monitorable.manageProtocolViolation();
    }
}

private String createProtocolMessage(String agName, Message message) {
    return "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";
}

private void checkEventProtocol(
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