public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    executeCoreAction(agName, act, u);
    handleLogging(act, agName);
    performMonitoringIfNeeded(act, agName);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void executeCoreAction(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        executeMathOrStringAction(act, u);
    }
}

private void executeMathOrStringAction(Action act, Unifier u) {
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
            performStringAppendOperation(act, u);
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

private void performStringAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String concatenated = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(concatenated));
}

private void performToStringOperation(Action act, Unifier u) {
    Term term = act.getTerm(0);
    String stringRepresentation = term.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(stringRepresentation));
}

private void performPrintOperation(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        output.append(resolveTermValue(t));
    }
    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String resolveTermValue(Term t) {
    if (t instanceof VarTerm) {
        return resolveVariableTerm((VarTerm) t);
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private String resolveVariableTerm(VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term groundValue = varTerm.getValue();
        if (groundValue instanceof StringTerm) {
            return ((StringTerm) groundValue).getString();
        } else {
            return groundValue.toString();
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
        logWithAppropriateLevel(act, agName);
    }
}

private void logWithAppropriateLevel(Action act, String agName) {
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
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, message);
            break;
    }
}

private void performMonitoringIfNeeded(Action act, String agName) {
    if (this instanceof Monitorable && consistent) {
        performMonitoringCheck(act, agName);
    }
}

private void performMonitoringCheck(Action act, String agName) {
    Monitorable monitorable = (Monitorable) this;
    
    if (act instanceof SendAction) {
        checkSendMessage(monitorable, (SendAction) act, agName);
    } else {
        checkEventAction(monitorable, act, agName);
    }
}

private void checkSendMessage(Monitorable monitorable, SendAction sendAction, String agName) {
    Message message = sendAction.getMessage(agName);
    String monitorExpression = "msg(" + message.getIlForce() + ", " + agName + ", " 
                             + message.getReceiver() + ", " + message.getPropCont() + ")";
    
    if (!monitor.check(monitorExpression)) {
        monitorable.manageProtocolViolation();
    }
}

private void checkEventAction(Monitorable monitorable, Action act, String agName) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}