public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    
    // Handle different action types
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
    
    handleArithmeticAction(act, u);
    handleStringAction(act, u);
    handlePrintAction(act, agName);
    handleLoggingAction(act, agName);
    handleMonitoringAction(act, agName);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void handleArithmeticAction(Action act, Unifier u) {
    String functor = act.getFunctor();
    if (!isArithmeticFunctor(functor)) {
        return;
    }
    
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = calculateArithmeticResult(functor, x, y);
    u.unifies(resultVar, new NumberTermImpl(result));
}

private boolean isArithmeticFunctor(String functor) {
    return functor.equals("sum") || functor.equals("minus") || 
           functor.equals("div") || functor.equals("times");
}

private double calculateArithmeticResult(String functor, NumberTerm x, NumberTerm y) {
    switch (functor) {
        case "sum": return x.solve() + y.solve();
        case "minus": return x.solve() - y.solve();
        case "div": return x.solve() / y.solve();
        case "times": return x.solve() * y.solve();
        default: return 0.0;
    }
}

private void handleStringAction(Action act, Unifier u) {
    if (act.getFunctor().equals("append")) {
        handleAppendAction(act, u);
    } else if (act.getFunctor().equals("toString")) {
        handleToStringAction(act, u);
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

private void handlePrintAction(Action act, String agName) {
    if (act.getFunctor().equals("print")) {
        handlePrint(agName, act);
    } else if (act.getFunctor().equals("printstate") || 
               act.getFunctor().equals("printagentstate")) {
        handlePrintState(agName, act);
    }
}

private void handlePrint(String agName, Action act) {
    String s = buildPrintString(act);
    System.out.println(s);
    act.setLogLevel(AJPFLogger.FINER);
}

private String buildPrintString(Action act) {
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
        sb.append(getTermStringValue(t));
    }
    return sb.toString();
}

private String getTermStringValue(Term t) {
    if (t instanceof VarTerm) {
        return getVarTermValue((VarTerm) t);
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private String getVarTermValue(VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term tg = varTerm.getValue();
        if (tg instanceof StringTerm) {
            return ((StringTerm) tg).getString();
        } else {
            return tg.toString();
        }
    } else {
        return varTerm.toString();
    }
}

private void handlePrintState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLoggingAction(Action act, String agName) {
    String message = agName + " done " + printAction(act);
    
    if (AJPFLogger.ltInfo(logname)) {
        logAtInfoLevel(act, message);
    }
    
    logAtWarningOrSevereLevel(act, message);
}

private void logAtInfoLevel(Action act, String message) {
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

private void logAtWarningOrSevereLevel(Action act, String message) {
    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, message);
            break;
    }
}

private void handleMonitoringAction(Action act, String agName) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendMonitoring((SendAction) act, agName, monMe);
    } else {
        handleGenericMonitoring(act, agName, monMe);
    }
}

private void handleSendMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + 
                        ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void handleGenericMonitoring(Action act, String agName, Monitorable monMe) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}