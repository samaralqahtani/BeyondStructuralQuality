public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        handleBasicActions(act, unifier);
        handleStringActions(act, unifier);
        handlePrintActions(agName, act);
        handleLogging(agName, act);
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

private void handleBasicActions(Action act, Unifier unifier) {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticActions(act, unifier);
            break;
        default:
            break;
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

private void handlePrintActions(String agName, Action act) {
    switch (act.getFunctor()) {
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

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        output.append(termToString(t));
    }
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String termToString(Term t) {
    if (t instanceof VarTerm) {
        if (t.isGround()) {
            Term groundValue = ((VarTerm) t).getValue();
            return (groundValue instanceof StringTerm) ? ((StringTerm) groundValue).getString() : groundValue.toString();
        } else {
            return t.toString();
        }
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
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
        default -> {
        }
    }
}

private void handleMonitoring(String agName, Action act) {
    if (this instanceof Monitorable && consistent) {
        Monitorable monitorable = (Monitorable) this;
        if (act instanceof SendAction) {
            handleSendActionMonitoring(agName, (SendAction) act, monitorable);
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