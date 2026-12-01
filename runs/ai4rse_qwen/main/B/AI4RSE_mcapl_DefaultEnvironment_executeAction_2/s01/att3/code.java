public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    processAction(agName, act, u);
    logActionExecution(agName, act);
    checkProtocolCompliance(agName, act);
    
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
        handleBuiltInActions(act, u);
    }
}

private void handleBuiltInActions(Action act, Unifier u) {
    switch (act.getFunctor()) {
        case "sum":
            performCalculation(act, u, (x, y) -> x + y);
            break;
        case "minus":
            performCalculation(act, u, (x, y) -> x - y);
            break;
        case "div":
            performCalculation(act, u, (x, y) -> x / y);
            break;
        case "times":
            performCalculation(act, u, (x, y) -> x * y);
            break;
        case "append":
            handleStringAppend(act, u);
            break;
        case "toString":
            handleToString(act, u);
            break;
        case "print":
            handlePrint(act);
            break;
        case "printstate":
        case "printagentstate":
            handlePrintState(act);
            break;
    }
}

@FunctionalInterface
private interface Calculator {
    double calculate(double x, double y);
}

private void performCalculation(Action act, Unifier u, Calculator calc) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double value = calc.calculate(x.solve(), y.solve());
    u.unifies(result, new NumberTermImpl(value));
}

private void handleStringAppend(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String combined = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(combined));
}

private void handleToString(Action act, Unifier u) {
    Term term = act.getTerm(0);
    String stringRepresentation = term.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(stringRepresentation));
}

private void handlePrint(Action act) {
    System.out.println(buildPrintOutput(act));
    act.setLogLevel(AJPFLogger.FINER);
}

private String buildPrintOutput(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term term : act.getTerms()) {
        output.append(resolveTermValue(term));
    }
    return output.toString();
}

private String resolveTermValue(Term term) {
    if (term instanceof VarTerm) {
        return resolveVariableTerm((VarTerm) term);
    } else if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    } else {
        return term.toString();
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

private void handlePrintState(Action act) {
    System.out.println(agentmap.get(lastAgent).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logActionExecution(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        String logMessage = agName + " done " + printAction(act);
        performLogging(act, logMessage);
    }
}

private void performLogging(Action act, String message) {
    int logLevel = act.getLogLevel();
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

private void checkProtocolCompliance(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monitorable = (Monitorable) this;
    if (act instanceof SendAction) {
        validateSendMessage(agName, (SendAction) act, monitorable);
    } else {
        validateEvent(agName, act, monitorable);
    }
}

private void validateSendMessage(String agName, SendAction sendAction, Monitorable monitorable) {
    Message message = sendAction.getMessage(agName);
    String checkPattern = "msg(" + message.getIlForce() + ", " + agName + 
                         ", " + message.getReceiver() + ", " + message.getPropCont() + ")";
    if (!monitor.check(checkPattern)) {
        monitorable.manageProtocolViolation();
    }
}

private void validateEvent(String agName, Action act, Monitorable monitorable) {
    String eventSignature = "event(" + agName + ", " + act.toString() + ")";
    if (!eventSignature.equals(lastEvent)) {
        lastEvent = eventSignature;
        if (!monitor.check(eventSignature)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}