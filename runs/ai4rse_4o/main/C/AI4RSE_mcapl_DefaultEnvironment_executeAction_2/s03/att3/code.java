public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return unifier;
    }

    processAction(agName, act, unifier);
    logAction(agName, act);
    monitorAction(agName, act);

    return unifier;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void processAction(String agName, Action act, Unifier unifier) throws AILexception {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticAction(act, unifier);
            break;
        case "append":
            handleAppendAction(act, unifier);
            break;
        case "toString":
            handleToStringAction(act, unifier);
            break;
        case "print":
            handlePrintAction(act);
            break;
        case "printstate":
        case "printagentstate":
            handlePrintStateAction(agName, act);
            break;
        default:
            break;
    }
}

private void handleArithmeticAction(Action act, Unifier unifier) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double value = calculateArithmeticResult(act.getFunctor(), x.solve(), y.solve());
    unifier.unifies(result, new NumberTermImpl(value));
}

private double calculateArithmeticResult(String operation, double x, double y) throws AILexception {
    switch (operation) {
        case "sum":
            return x + y;
        case "minus":
            return x - y;
        case "div":
            return x / y;
        case "times":
            return x * y;
        default:
            throw new AILexception("Unsupported arithmetic operation: " + operation);
    }
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appended = x.getString() + y.getString();
    unifier.unifies(result, new StringTermImpl(appended));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(x.toString()));
}

private void handlePrintAction(Action act) {
    String output = act.getTerms().stream()
            .map(this::getTermString)
            .reduce("", String::concat);
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String getTermString(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        Term groundValue = ((VarTerm) term).getValue();
        return groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString();
    } else if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    } else {
        return term.toString();
    }
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logActionDetails(agName, act);
    }

    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, agName + " done " + printAction(act));
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, agName + " done " + printAction(act));
            break;
        default:
            break;
    }
}

private void logActionDetails(String agName, Action act) {
    String actionDetails = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.INFO:
            AJPFLogger.info(logname, actionDetails);
            break;
        case AJPFLogger.FINE:
            AJPFLogger.fine(logname, actionDetails);
            break;
        case AJPFLogger.FINER:
            AJPFLogger.finer(logname, actionDetails);
            break;
        case AJPFLogger.FINEST:
            AJPFLogger.finest(logname, actionDetails);
            break;
        default:
            break;
    }
}

private void monitorAction(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        monitorSendAction(agName, (SendAction) act, monitorable);
    } else {
        monitorEventAction(agName, act, monitorable);
    }
}

private void monitorSendAction(String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String monitorCheck = String.format("msg(%s, %s, %s, %s)", message.getIlForce(), agName, message.getReceiver(), message.getPropCont());
    if (!monitor.check(monitorCheck)) {
        monitorable.manageProtocolViolation();
    }
}

private void monitorEventAction(String agName, Action act, Monitorable monitorable) {
    String event = String.format("event(%s, %s)", agName, act.toString());
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}