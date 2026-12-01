public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return unifier;
    }

    handleActionByFunctor(agName, act, unifier);
    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        handleMonitorableAction(agName, act);
    }

    return unifier;
}

private void handleActionByFunctor(String agName, Action act, Unifier unifier) throws AILexception {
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
    double computedValue = computeArithmeticValue(act.getFunctor(), x, y);
    unifier.unifies(result, new NumberTermImpl(computedValue));
}

private double computeArithmeticValue(String functor, NumberTerm x, NumberTerm y) throws AILexception {
    switch (functor) {
        case "sum":
            return x.solve() + y.solve();
        case "minus":
            return x.solve() - y.solve();
        case "div":
            return x.solve() / y.solve();
        case "times":
            return x.solve() * y.solve();
        default:
            throw new AILexception("Unsupported arithmetic operation: " + functor);
    }
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendedString = x.getString() + y.getString();
    unifier.unifies(result, new StringTermImpl(appendedString));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(x.toString()));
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
        String logMessage = agName + " done " + printAction(act);
        logByLevel(act.getLogLevel(), logMessage);
    }

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void logByLevel(int logLevel, String message) {
    switch (logLevel) {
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

private void handleMonitorableAction(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        handleMonitorableSendAction(agName, (SendAction) act, monitorable);
    } else {
        handleMonitorableEventAction(agName, act, monitorable);
    }
}

private void handleMonitorableSendAction(String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String monitorCheck = "msg(" + message.getIlForce() + ", " + agName + ", " + message.getReceiver() + ", " + message.getPropCont() + ")";
    if (!monitor.check(monitorCheck)) {
        monitorable.manageProtocolViolation();
    }
}

private void handleMonitorableEventAction(String agName, Action act, Monitorable monitorable) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}