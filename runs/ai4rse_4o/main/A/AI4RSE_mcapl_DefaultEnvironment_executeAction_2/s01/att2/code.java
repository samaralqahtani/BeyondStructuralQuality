public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }

    Unifier u = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return u;
    }

    handleAction(agName, act, u);
    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        handleMonitoring(agName, act);
    }

    return u;
}

private void handleAction(String agName, Action act, Unifier u) throws AILexception {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticAction(act, u);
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
            handlePrintStateAction(agName, act);
            break;

        default:
            break;
    }
}

private void handleArithmeticAction(Action act, Unifier u) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double computation = performArithmeticComputation(act.getFunctor(), x.solve(), y.solve());
    u.unifies(result, new NumberTermImpl(computation));
}

private double performArithmeticComputation(String functor, double x, double y) {
    switch (functor) {
        case "sum":
            return x + y;
        case "minus":
            return x - y;
        case "div":
            return x / y;
        case "times":
            return x * y;
        default:
            throw new IllegalArgumentException("Unsupported arithmetic operation: " + functor);
    }
}

private void handleAppendAction(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void handleToStringAction(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void handlePrintAction(Action act) {
    StringBuilder s = new StringBuilder();
    for (Term t : act.getTerms()) {
        s.append(getTermString(t));
    }
    System.out.println(s);
    act.setLogLevel(AJPFLogger.FINER);
}

private String getTermString(Term t) {
    if (t instanceof VarTerm && t.isGround()) {
        Term tg = ((VarTerm) t).getValue();
        return tg instanceof StringTerm ? ((StringTerm) tg).getString() : tg.toString();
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

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logInfoAction(agName, act);
    }

    logSevereOrWarningAction(agName, act);
}

private void logInfoAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);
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
    }
}

private void logSevereOrWarningAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void handleMonitoring(String agName, Action act) {
    Monitorable monMe = (Monitorable) this;

    if (act instanceof SendAction) {
        handleSendActionMonitoring(agName, (SendAction) act, monMe);
    } else {
        handleEventMonitoring(agName, act, monMe);
    }
}

private void handleSendActionMonitoring(String agName, SendAction act, Monitorable monMe) {
    Message m = act.getMessage(agName);
    String msgCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(msgCheck)) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(String agName, Action act, Monitorable monMe) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}