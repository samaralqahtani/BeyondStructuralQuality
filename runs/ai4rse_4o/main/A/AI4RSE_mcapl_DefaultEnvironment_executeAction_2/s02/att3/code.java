public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        processAction(act, unifier);
    }

    handlePrintActions(agName, act);
    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        monitorAction(agName, act);
    }

    return unifier;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void processAction(Action act, Unifier unifier) throws AILexception {
    switch (act.getFunctor()) {
        case "sum", "minus", "div", "times" -> handleArithmeticActions(act, unifier);
        case "append" -> handleAppendAction(act, unifier);
        case "toString" -> handleToStringAction(act, unifier);
        default -> {
            // No action for unsupported functors
        }
    }
}

private void handleArithmeticActions(Action act, Unifier unifier) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    double computationResult = switch (act.getFunctor()) {
        case "sum" -> x.solve() + y.solve();
        case "minus" -> x.solve() - y.solve();
        case "div" -> x.solve() / y.solve();
        case "times" -> x.solve() * y.solve();
        default -> throw new AILexception("Unsupported arithmetic operation");
    };

    unifier.unifies(result, new NumberTermImpl(computationResult));
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendResult = x.getString() + y.getString();
    unifier.unifies(result, new StringTermImpl(appendResult));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(x.toString()));
}

private void handlePrintActions(String agName, Action act) {
    if ("print".equals(act.getFunctor())) {
        printActionContent(act);
    } else if ("printstate".equals(act.getFunctor()) || "printagentstate".equals(act.getFunctor())) {
        printAgentState(agName, act);
    }
}

private void printActionContent(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        if (term instanceof VarTerm varTerm) {
            appendVarTermContent(output, varTerm);
        } else if (term instanceof StringTerm stringTerm) {
            output.append(stringTerm.getString());
        } else {
            output.append(term.toString());
        }
    }

    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private void appendVarTermContent(StringBuilder output, VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term groundValue = varTerm.getValue();
        output.append(groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString());
    } else {
        output.append(varTerm.toString());
    }
}

private void printAgentState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logActionByLevel(agName, act);
    }

    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE -> AJPFLogger.severe(logname, formatLogMessage(agName, act));
        case AJPFLogger.WARNING -> AJPFLogger.warning(logname, formatLogMessage(agName, act));
        default -> {
            // No action for other log levels
        }
    }
}

private void logActionByLevel(String agName, Action act) {
    String message = formatLogMessage(agName, act);

    switch (act.getLogLevel()) {
        case AJPFLogger.INFO -> AJPFLogger.info(logname, message);
        case AJPFLogger.FINE -> AJPFLogger.fine(logname, message);
        case AJPFLogger.FINER -> AJPFLogger.finer(logname, message);
        case AJPFLogger.FINEST -> AJPFLogger.finest(logname, message);
        default -> {
            // No action for unsupported log levels
        }
    }
}

private String formatLogMessage(String agName, Action act) {
    return agName + " done " + printAction(act);
}

private void monitorAction(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction sendAction) {
        monitorMessage(agName, sendAction, monitorable);
    } else {
        monitorEvent(agName, act, monitorable);
    }
}

private void monitorMessage(String agName, SendAction sendAction, Monitorable monitorable) {
    Message message = sendAction.getMessage(agName);

    if (!monitor.check(formatMessageEvent(agName, message))) {
        monitorable.manageProtocolViolation();
    }
}

private String formatMessageEvent(String agName, Message message) {
    return "msg(" + message.getIlForce() + ", " + agName + ", " + message.getReceiver() + ", " + message.getPropCont() + ")";
}

private void monitorEvent(String agName, Action act, Monitorable monitorable) {
    String event = "event(" + agName + ", " + act.toString() + ")";

    if (!event.equals(lastEvent)) {
        lastEvent = event;

        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}