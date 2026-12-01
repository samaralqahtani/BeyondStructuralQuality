public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    executeActionLogic(agName, act, u);
    handleLogging(agName, act);
    performMonitoring(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void executeActionLogic(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        processNonSendAction(act, u);
    }
}

private void processNonSendAction(Action act, Unifier u) {
    switch (act.getFunctor()) {
        case "sum":
            performArithmeticOperation(act, u, (x, y) -> x + y);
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
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = operation.apply(x.solve(), y.solve());
    u.unifies(resultVar, new NumberTermImpl(result));
}

private void performAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void performToStringOperation(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void performPrintOperation(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        output.append(resolveTermToString(t));
    }
    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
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

private void handleLogging(String agName, Action act) {
    if (!AJPFLogger.ltInfo(logname)) {
        return;
    }
    
    String message = agName + " done " + printAction(act);
    logMessageByLevel(act.getLogLevel(), message);
}

private void logMessageByLevel(int logLevel, String message) {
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

private void performMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monitorable = (Monitorable) this;
    if (act instanceof SendAction) {
        monitorSendAction((SendAction) act, agName, monitorable);
    } else {
        monitorRegularAction(act, agName, monitorable);
    }
}

private void monitorSendAction(SendAction sendAction, String agName, Monitorable monitorable) {
    Message message = sendAction.getMessage(agName);
    String checkString = formatMessageForMonitoring(message, agName);
    if (!monitor.check(checkString)) {
        monitorable.manageProtocolViolation();
    }
}

private String formatMessageForMonitoring(Message message, String agName) {
    return "msg(" + message.getIlForce() + ", " + agName + ", " + 
           message.getReceiver() + ", " + message.getPropCont() + ")";
}

private void monitorRegularAction(Action act, String agName, Monitorable monitorable) {
    String eventString = "event(" + agName + ", " + act.toString() + ")";
    if (!eventString.equals(lastEvent)) {
        lastEvent = eventString;
        if (!monitor.check(eventString)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}