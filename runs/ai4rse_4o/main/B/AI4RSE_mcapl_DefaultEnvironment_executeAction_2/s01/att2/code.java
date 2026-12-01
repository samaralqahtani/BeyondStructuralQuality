public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        processAction(agName, act, unifier);
    }

    return unifier;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void processAction(String agName, Action act, Unifier unifier) {
    switch (act.getFunctor()) {
        case "sum", "minus", "div", "times" -> handleArithmeticActions(act, unifier);
        case "append", "toString" -> handleStringActions(act, unifier);
        case "print", "printstate", "printagentstate" -> handlePrintActions(agName, act);
        default -> {
            // Handle monitoring and logging for other actions
            handleMonitoring(agName, act);
            handleLogging(agName, act);
        }
    }
}

private void handleArithmeticActions(Action act, Unifier unifier) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double value = switch (act.getFunctor()) {
        case "sum" -> x.solve() + y.solve();
        case "minus" -> x.solve() - y.solve();
        case "div" -> x.solve() / y.solve();
        case "times" -> x.solve() * y.solve();
        default -> 0;
    };
    unifier.unifies(result, new NumberTermImpl(value));
}

private void handleStringActions(Action act, Unifier unifier) {
    switch (act.getFunctor()) {
        case "append" -> {
            StringTerm x = (StringTerm) act.getTerm(0);
            StringTerm y = (StringTerm) act.getTerm(1);
            VarTerm result = (VarTerm) act.getTerm(2);
            String appended = x.getString() + y.getString();
            unifier.unifies(result, new StringTermImpl(appended));
        }
        case "toString" -> {
            Term x = act.getTerm(0);
            VarTerm result = (VarTerm) act.getTerm(1);
            unifier.unifies(result, new StringTermImpl(x.toString()));
        }
    }
}

private void handlePrintActions(String agName, Action act) {
    switch (act.getFunctor()) {
        case "print" -> handlePrintAction(act);
        case "printstate", "printagentstate" -> handlePrintStateAction(agName, act);
    }
}

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        output.append(termToString(t));
    }
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String termToString(Term t) {
    if (t instanceof VarTerm varTerm) {
        if (varTerm.isGround()) {
            Term groundValue = varTerm.getValue();
            return (groundValue instanceof StringTerm stringTerm) ? stringTerm.getString() : groundValue.toString();
        } else {
            return varTerm.toString();
        }
    } else if (t instanceof StringTerm stringTerm) {
        return stringTerm.getString();
    } else {
        return t.toString();
    }
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logAction(agName, act);
    }
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void logAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.INFO -> AJPFLogger.info(logname, message);
        case AJPFLogger.FINE -> AJPFLogger.fine(logname, message);
        case AJPFLogger.FINER -> AJPFLogger.finer(logname, message);
        case AJPFLogger.FINEST -> AJPFLogger.finest(logname, message);
    }
}

private void handleMonitoring(String agName, Action act) {
    if (this instanceof Monitorable monitorable && consistent) {
        if (act instanceof SendAction sendAction) {
            handleSendActionMonitoring(agName, sendAction, monitorable);
        } else {
            handleEventMonitoring(agName, act, monitorable);
        }
    }
}

private void handleSendActionMonitoring(String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String monitorCheck = "msg(" + message.getIlForce() + ", " + agName + ", " + message.getReceiver() + ", " + message.getPropCont() + ")";
    if (!monitor.check(monitorCheck)) {
        monitorable.manageProtocolViolation();
    }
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