public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return unifier;
    }

    handleAction(agName, act, unifier);
    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        handleMonitoring(agName, act);
    }

    return unifier;
}

private void updateLastAction(String agName, Action act) {
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void handleAction(String agName, Action act, Unifier unifier) throws AILexception {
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

    double computationResult = switch (act.getFunctor()) {
        case "sum" -> x.solve() + y.solve();
        case "minus" -> x.solve() - y.solve();
        case "div" -> x.solve() / y.solve();
        case "times" -> x.solve() * y.solve();
        default -> throw new AILexception("Unsupported arithmetic operation: " + act.getFunctor());
    };

    unifier.unifies(result, new NumberTermImpl(computationResult));
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendedString = x.getString() + y.getString();
    unifier.unifies(result, new StringTermImpl(appendedString));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term term = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(term.toString()));
}

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(getTermString(term));
    }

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
        logInfo(agName, act);
    }

    logWarningsOrErrors(agName, act);
}

private void logInfo(String agName, Action act) {
    String logMessage = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.INFO -> AJPFLogger.info(logname, logMessage);
        case AJPFLogger.FINE -> AJPFLogger.fine(logname, logMessage);
        case AJPFLogger.FINER -> AJPFLogger.finer(logname, logMessage);
        case AJPFLogger.FINEST -> AJPFLogger.finest(logname, logMessage);
    }
}

private void logWarningsOrErrors(String agName, Action act) {
    String logMessage = agName + " done " + printAction(act);
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, logMessage);
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, logMessage);
    }
}

private void handleMonitoring(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        handleSendActionMonitoring(agName, (SendAction) act, monitorable);
    } else {
        handleEventMonitoring(agName, act, monitorable);
    }
}

private void handleSendActionMonitoring(String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String monitorCheck = String.format("msg(%s, %s, %s, %s)", message.getIlForce(), agName, message.getReceiver(), message.getPropCont());
    if (!monitor.check(monitorCheck)) {
        monitorable.manageProtocolViolation();
    }
}

private void handleEventMonitoring(String agName, Action act, Monitorable monitorable) {
    String event = String.format("event(%s, %s)", agName, act.toString());
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}