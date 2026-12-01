public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        lastAgent = agName;
        lastAction = act;
    }
    
    Unifier u = new Unifier();
    executeActionLogic(agName, act, u);
    logActionExecution(agName, act);
    checkProtocolViolations(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void executeActionLogic(String agName, Action act, Unifier u) throws AILexception {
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
            handlePrintStateAction(agName, act);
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
    String s = buildPrintString(act);
    System.out.println(s);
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

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logActionExecution(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        String message = agName + " done " + printAction(act);
        logAtAppropriateLevel(act, message);
    }
}

private void logAtAppropriateLevel(Action act, String message) {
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
    
    Monitorable monMe = (Monitorable) this;
    if (act instanceof SendAction) {
        checkSendMessageViolation(agName, (SendAction) act, monMe);
    } else {
        checkEventViolation(agName, act, monMe);
    }
}

private void checkSendMessageViolation(String agName, SendAction sendAction, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void checkEventViolation(String agName, Action act, Monitorable monMe) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}