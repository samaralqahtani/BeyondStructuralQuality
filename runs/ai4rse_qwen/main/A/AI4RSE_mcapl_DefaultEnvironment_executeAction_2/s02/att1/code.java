public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    
    Unifier u = new Unifier();
    
    // Handle specific action types
    handleSendAction(act, agName);
    handleArithmeticActions(act, u);
    handleStringActions(act, u);
    handlePrintActions(act, agName);
    handleLoggingActions(act, agName);
    handleMonitoringActions(act, agName);
    
    return u;
}

private void handleSendAction(Action act, String agName) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
}

private void handleArithmeticActions(Action act, Unifier u) {
    String functor = act.getFunctor();
    if (isArithmeticOperation(functor)) {
        performArithmeticOperation(act, u, functor);
    }
}

private boolean isArithmeticOperation(String functor) {
    return functor.equals("sum") || functor.equals("minus") || 
           functor.equals("div") || functor.equals("times");
}

private void performArithmeticOperation(Action act, Unifier u, String operation) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result;
    switch (operation) {
        case "sum":
            result = x.solve() + y.solve();
            break;
        case "minus":
            result = x.solve() - y.solve();
            break;
        case "div":
            result = x.solve() / y.solve();
            break;
        case "times":
            result = x.solve() * y.solve();
            break;
        default:
            return;
    }
    
    u.unifies(resultVar, new NumberTermImpl(result));
}

private void handleStringActions(Action act, Unifier u) {
    if (act.getFunctor().equals("append")) {
        StringTerm x = (StringTerm) act.getTerm(0);
        StringTerm y = (StringTerm) act.getTerm(1);
        String append = x.getString() + y.getString();
        VarTerm result = (VarTerm) act.getTerm(2);
        u.unifies(result, new StringTermImpl(append));
    }
    
    if (act.getFunctor().equals("toString")) {
        Term x = act.getTerm(0);
        String s = x.toString();
        VarTerm result = (VarTerm) act.getTerm(1);
        u.unifies(result, new StringTermImpl(s));
    }
}

private void handlePrintActions(Action act, String agName) {
    if (act.getFunctor().equals("print")) {
        handlePrintAction(act);
    }
    
    if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        System.out.println(agentmap.get(agName).toString());
        act.setLogLevel(AJPFLogger.FINER);
    }
}

private void handlePrintAction(Action act) {
    String s = "";
    for (Term t: act.getTerms()) {
        s += getTermStringValue(t);
    }
    System.out.println(s);
    act.setLogLevel(AJPFLogger.FINER);
}

private String getTermStringValue(Term t) {
    if (t instanceof VarTerm) {
        if (t.isGround()) {
            Term tg = ((VarTerm) t).getValue();
            if (tg instanceof StringTerm) {
                return ((StringTerm) tg).getString();
            } else {
                return tg.toString();
            }
        } else {
            return t.toString();
        }
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private void handleLoggingActions(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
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
    
    String message = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, message);
            break;
    }
}

private void handleMonitoringActions(Action act, String agName) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendActionMonitoring((SendAction) act, agName, monMe);
    } else {
        handleGenericActionMonitoring(act, agName, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String monitorCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(monitorCheck)) {
        monMe.manageProtocolViolation();
    }
}

private void handleGenericActionMonitoring(Action act, String agName, Monitorable monMe) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}