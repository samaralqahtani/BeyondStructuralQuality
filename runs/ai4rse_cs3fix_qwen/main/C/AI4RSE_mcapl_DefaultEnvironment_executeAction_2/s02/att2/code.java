public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    executeActionByType(agName, act, u);
    logActionExecution(agName, act);
    checkProtocolViolations(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void executeActionByType(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        handleBuiltInAction(act, u);
    }
}

private void handleBuiltInAction(Action act, Unifier u) {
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
            handlePrintStateAction(agNameFromContext(), act);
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

private void handleAppendAction(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String concatenated = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    
    u.unifies(result, new StringTermImpl(concatenated));
}

private void handleToStringAction(Action act, Unifier u) {
    Term term = act.getTerm(0);
    String stringRepresentation = term.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    
    u.unifies(result, new StringTermImpl(stringRepresentation));
}

private void handlePrintAction(Action act) {
    String output = buildPrintString(act);
    System.out.println(output);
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

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String agNameFromContext() {
    // This would need proper context handling in real implementation
    return ""; 
}

private void logActionExecution(String agName, Action act) {
    if (!AJPFLogger.ltInfo(logname)) {
        return;
    }
    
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

private void checkProtocolViolations(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monitorable = (Monitorable) this;
    if (act instanceof SendAction) {
        checkSendMessageViolation(agName, (SendAction) act, monitorable);
    } else {
        checkEventViolation(agName, act, monitorable);
    }
}

private void checkSendMessageViolation(String agName, SendAction sendAction, Monitorable monitorable) {
    Message message = sendAction.getMessage(agName);
    String msgCheck = "msg(" + message.getIlForce() + ", " + agName + ", " 
                     + message.getReceiver() + ", " + message.getPropCont() + ")";
    
    if (!monitor.check(msgCheck)) {
        monitorable.manageProtocolViolation();
    }
}

private void checkEventViolation(String agName, Action act, Monitorable monitorable) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}