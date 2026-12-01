public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    
    if (!isPrintAction(act)) {
        updateLastActionTracking(agName, act);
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

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastActionTracking(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void handleSendAction(Action act, String agName) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
}

private void handleArithmeticActions(Action act, Unifier u) {
    String functor = act.getFunctor();
    
    switch (functor) {
        case "sum":
            performArithmeticOperation(act, (x, y) -> x + y, u);
            break;
        case "minus":
            performArithmeticOperation(act, (x, y) -> x - y, u);
            break;
        case "div":
            performArithmeticOperation(act, (x, y) -> x / y, u);
            break;
        case "times":
            performArithmeticOperation(act, (x, y) -> x * y, u);
            break;
    }
}

private void performArithmeticOperation(Action act, ArithmeticOperation operation, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = operation.apply(x.solve(), y.solve());
    NumberTermImpl resultTerm = new NumberTermImpl(result);
    
    u.unifies(resultVar, resultTerm);
}

private void handleStringActions(Action act, Unifier u) {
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
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    StringTermImpl resultTerm = new StringTermImpl(append);
    u.unifies(resultVar, resultTerm);
}

private void handleToStringAction(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm resultVar = (VarTerm) act.getTerm(1);
    u.unifies(resultVar, new StringTermImpl(s));
}

private void handlePrintActions(Action act, String agName) {
    if (act.getFunctor().equals("print")) {
        handlePrintAction(act);
    } else if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        handlePrintStateAction(agName, act);
    }
}

private void handlePrintAction(Action act) {
    String s = buildPrintString(act);
    System.out.println(s);
    act.setLogLevel(AJPFLogger.FINER);
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String buildPrintString(Action act) {
    StringBuilder sb = new StringBuilder();
    
    for (Term t: act.getTerms()) {
        appendTermToStringBuilder(sb, t);
    }
    
    return sb.toString();
}

private void appendTermToStringBuilder(StringBuilder sb, Term t) {
    if (t instanceof VarTerm) {
        appendVarTermToStringBuilder(sb, (VarTerm) t);
    } else if (t instanceof StringTerm) {
        sb.append(((StringTerm) t).getString());
    } else {
        sb.append(t.toString());
    }
}

private void appendVarTermToStringBuilder(StringBuilder sb, VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term tg = varTerm.getValue();
        if (tg instanceof StringTerm) {
            sb.append(((StringTerm) tg).getString());
        } else {
            sb.append(tg.toString());
        }
    } else {
        sb.append(varTerm.toString());
    }
}

private void handleLoggingActions(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        logBasedOnLevel(act, agName);
    }
    
    logSevereOrWarningMessages(act, agName);
}

private void logBasedOnLevel(Action act, String agName) {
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

private void logSevereOrWarningMessages(Action act, String agName) {
    String message = agName + " done " + printAction(act);
    
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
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
        handleEventMonitoring(act, agName, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(Action act, String agName, Monitorable monMe) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}

@FunctionalInterface
private interface ArithmeticOperation {
    double apply(double x, double y);
}