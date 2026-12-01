public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    processAction(agName, act, u);
    handleLogging(agName, act);
    handleMonitoring(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void processAction(String agName, Action act, Unifier u) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        handleNonSendAction(act, u);
    }
}

private void handleNonSendAction(Action act, Unifier u) {
    switch (act.getFunctor()) {
        case "sum":
            handleArithmeticOperation(act, u, (x, y) -> x + y);
            break;
        case "minus":
            handleArithmeticOperation(act, u, (x, y) -> x - y);
            break;
        case "div":
            handleArithmeticOperation(act, u, (x, y) -> x / y);
            break;
        case "times":
            handleArithmeticOperation(act, u, (x, y) -> x * y);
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
            handlePrintStateAction(act);
            break;
    }
}

@FunctionalInterface
private interface ArithmeticOperation {
    double apply(double x, double y);
}

private void handleArithmeticOperation(Action act, Unifier u, ArithmeticOperation operation) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = operation.apply(x.solve(), y.solve());
    u.unifies(resultVar, new NumberTermImpl(result));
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
        return resolveVarTerm((VarTerm) t);
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private String resolveVarTerm(VarTerm varTerm) {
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

private void handlePrintStateAction(Action act) {
    System.out.println(agentmap.get(lastAgent).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(String agName, Action act) {
    if (shouldLog(act)) {
        String message = agName + " done " + printAction(act);
        performLogging(act.getLogLevel(), message);
    }
}

private boolean shouldLog(Action act) {
    return AJPFLogger.ltInfo(logname) || 
           act.getLogLevel() == AJPFLogger.SEVERE || 
           act.getLogLevel() == AJPFLogger.WARNING;
}

private void performLogging(int logLevel, String message) {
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
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, message);
            break;
    }
}

private void handleMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    if (act instanceof SendAction) {
        handleSendActionMonitoring(agName, (SendAction) act, monMe);
    } else {
        handleEventMonitoring(agName, act, monMe);
    }
}

private void handleSendActionMonitoring(String agName, SendAction sendAction, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(String agName, Action act, Monitorable monMe) {
    String eventStr = "event(" + agName + ", " + act.toString() + ")";
    if (!eventStr.equals(lastEvent)) {
        lastEvent = eventStr;
        if (!monitor.check(eventStr)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}