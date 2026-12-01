public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier u = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        processAction(act, u, agName);
    }

    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        monitorAction(agName, act);
    }

    return u;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void processAction(Action act, Unifier u, String agName) throws AILexception {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticActions(act, u);
            break;
        case "append":
            handleAppendAction(act, u);
            break;
        case "toString":
            handleToStringAction(act, u);
            break;
        case "print":
            handlePrintAction(act);
            break;
        case "printstate":
        case "printagentstate":
            handlePrintStateAction(agName);
            break;
        default:
            break;
    }
}

private void handleArithmeticActions(Action act, Unifier u) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    double computationResult = switch (act.getFunctor()) {
        case "sum" -> x.solve() + y.solve();
        case "minus" -> x.solve() - y.solve();
        case "div" -> x.solve() / y.solve();
        case "times" -> x.solve() * y.solve();
        default -> throw new IllegalArgumentException("Unsupported arithmetic operation");
    };

    u.unifies(result, new NumberTermImpl(computationResult));
}

private void handleAppendAction(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendResult = x.getString() + y.getString();
    u.unifies(result, new StringTermImpl(appendResult));
}

private void handleToStringAction(Action act, Unifier u) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    u.unifies(result, new StringTermImpl(x.toString()));
}

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        output.append(getTermString(t));
    }
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String getTermString(Term t) {
    if (t instanceof VarTerm && t.isGround()) {
        Term groundValue = ((VarTerm) t).getValue();
        return groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString();
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private void handlePrintStateAction(String agName) {
    System.out.println(agentmap.get(agName).toString());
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
        case AJPFLogger.INFO -> AJPFLogger.info(logname, message);
        case AJPFLogger.FINE -> AJPFLogger.fine(logname, message);
        case AJPFLogger.FINER -> AJPFLogger.finer(logname, message);
        case AJPFLogger.FINEST -> AJPFLogger.finest(logname, message);
        default -> {
        }
    }
}

private void monitorAction(String agName, Action act) throws AILexception {
    Monitorable monMe = (Monitorable) this;

    if (act instanceof SendAction) {
        monitorSendAction(agName, (SendAction) act, monMe);
    } else {
        monitorEvent(agName, act, monMe);
    }
}

private void monitorSendAction(String agName, SendAction act, Monitorable monMe) throws AILexception {
    Message m = act.getMessage(agName);
    if (!monitor.check("msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")")) {
        monMe.manageProtocolViolation();
    }
}

private void monitorEvent(String agName, Action act, Monitorable monMe) throws AILexception {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}