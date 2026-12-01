public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        handleBasicActions(act, unifier);
    }

    handlePrintActions(agName, act);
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

private void handleBasicActions(Action act, Unifier unifier) throws AILexception {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticActions(act, unifier);
            break;
        case "append":
            handleAppendAction(act, unifier);
            break;
        case "toString":
            handleToStringAction(act, unifier);
            break;
        default:
            break;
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
    String appendResult = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    unifier.unifies(result, new StringTermImpl(appendResult));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);
    unifier.unifies(result, new StringTermImpl(x.toString()));
}

private void handlePrintActions(String agName, Action act) {
    if (act.getFunctor().equals("print")) {
        printActionContent(act);
    } else if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        System.out.println(agentmap.get(agName).toString());
        act.setLogLevel(AJPFLogger.FINER);
    }
}

private void printActionContent(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term term : act.getTerms()) {
        if (term instanceof VarTerm varTerm) {
            if (varTerm.isGround()) {
                Term groundValue = varTerm.getValue();
                output.append(groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString());
            } else {
                output.append(varTerm.toString());
            }
        } else if (term instanceof StringTerm stringTerm) {
            output.append(stringTerm.getString());
        } else {
            output.append(term.toString());
        }
    }
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logActionByLevel(agName, act);
    }
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, formatLogMessage(agName, act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, formatLogMessage(agName, act));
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
        }
    }
}

private String formatLogMessage(String agName, Action act) {
    return agName + " done " + printAction(act);
}

private void handleMonitoring(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;
    if (act instanceof SendAction sendAction) {
        Message message = sendAction.getMessage(agName);
        if (!monitor.check(formatMessageEvent(agName, message))) {
            monitorable.manageProtocolViolation();
        }
    } else {
        handleEventMonitoring(agName, act, monitorable);
    }
}

private String formatMessageEvent(String agName, Message message) {
    return "msg(" + message.getIlForce() + ", " + agName + ", " + message.getReceiver() + ", " + message.getPropCont() + ")";
}

private void handleEventMonitoring(String agName, Action act, Monitorable monitorable) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}