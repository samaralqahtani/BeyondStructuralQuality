public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    processAction(agName, act, u);
    handleLogging(act, agName);
    handleMonitoring(act, agName);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void processAction(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        executeBasicAction(act, u);
    }
}

private void executeBasicAction(Action act, Unifier u) {
    switch (act.getFunctor()) {
        case "sum":
            performArithmeticOperation(act, u, Double::sum);
            break;
        case "minus":
            performArithmeticOperation(act, u, (x, y) -> x - y);
            break;
        case "div":
            performArithmeticOperation(act, u, (x, y) -> x / y);
            break;
        case "times":
            performArithmeticOperation(act, u, (x, y) -> x * y);
            break;
        case "append":
            performAppendOperation(act, u);
            break;
        case "toString":
            performToStringOperation(act, u);
            break;
        case "print":
            performPrintOperation(act);
            break;
        case "printstate":
        case "printagentstate":
            performPrintStateOperation(act);
            break;
    }
}

@FunctionalInterface
private interface ArithmeticOperation {
    double apply(double x, double y);
}

private void performArithmeticOperation(Action act, Unifier u, ArithmeticOperation operation) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    
    double value = operation.apply(x.solve(), y.solve());
    u.unifies(result, new NumberTermImpl(value));
}

private void performAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    
    String appended = x.getString() + y.getString();
    u.unifies(result, new StringTermImpl(appended));
}

private void performToStringOperation(Action act, Unifier u) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);
    
    u.unifies(result, new StringTermImpl(x.toString()));
}

private void performPrintOperation(Action act) {
    System.out.println(buildPrintString(act));
    act.setLogLevel(AJPFLogger.FINER);
}

private String buildPrintString(Action act) {
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
        sb.append(resolveTermToString(t));
    }
    return sb.toString();
}

private String resolveTermToString(Term t) {
    if (t instanceof VarTerm) {
        return resolveVarTermToString((VarTerm) t);
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private String resolveVarTermToString(VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term value = varTerm.getValue();
        if (value instanceof StringTerm) {
            return ((StringTerm) value).getString();
        } else {
            return value.toString();
        }
    } else {
        return varTerm.toString();
    }
}

private void performPrintStateOperation(Action act) {
    System.out.println(agentmap.get(lastAgent).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        logBasedOnLevel(act, agName);
    }
    
    logSeverityLevels(act, agName);
}

private void logBasedOnLevel(Action act, String agName) {
    String logMessage = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.INFO:
            AJPFLogger.info(logname, logMessage);
            break;
        case AJPFLogger.FINE:
            AJPFLogger.fine(logname, logMessage);
            break;
        case AJPFLogger.FINER:
            AJPFLogger.finer(logname, logMessage);
            break;
        case AJPFLogger.FINEST:
            AJPFLogger.finest(logname, logMessage);
            break;
    }
}

private void logSeverityLevels(Action act, String agName) {
    String logMessage = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, logMessage);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, logMessage);
            break;
    }
}

private void handleMonitoring(Action act, String agName) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    if (act instanceof SendAction) {
        monitorSendMessage((SendAction) act, agName, monMe);
    } else {
        monitorEvent(act, agName, monMe);
    }
}

private void monitorSendMessage(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + 
                         m.getReceiver() + ", " + m.getPropCont() + ")";
                         
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void monitorEvent(Action act, String agName, Monitorable monMe) {
    String eventStr = "event(" + agName + ", " + act.toString() + ")";
    
    if (!eventStr.equals(lastEvent)) {
        lastEvent = eventStr;
        if (!monitor.check(eventStr)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}