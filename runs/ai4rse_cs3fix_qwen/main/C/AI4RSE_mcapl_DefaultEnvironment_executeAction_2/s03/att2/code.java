public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();

    executeActionByType(agName, act, u);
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

private void executeActionByType(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else if (isArithmeticAction(act)) {
        handleArithmeticAction(act, u);
    } else if (act.getFunctor().equals("append")) {
        handleAppendAction(act, u);
    } else if (act.getFunctor().equals("toString")) {
        handleToStringAction(act, u);
    } else if (isPrintAction(act)) {
        handlePrintAction(act);
    } else if (isPrintStateAction(act)) {
        handlePrintStateAction(agName, act);
    }
}

private boolean isArithmeticAction(Action act) {
    return act.getFunctor().equals("sum") || 
           act.getFunctor().equals("minus") || 
           act.getFunctor().equals("div") || 
           act.getFunctor().equals("times");
}

private boolean isPrintStateAction(Action act) {
    return act.getFunctor().equals("printstate") || 
           act.getFunctor().equals("printagentstate");
}

private void handleArithmeticAction(Action act, Unifier u) {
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
    }
}

@FunctionalInterface
private interface ArithmeticOperation {
    double perform(double x, double y);
}

private void performArithmeticOperation(Action act, Unifier u, ArithmeticOperation operation) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = operation.perform(x.solve(), y.solve());
    NumberTermImpl resultTerm = new NumberTermImpl(result);
    
    u.unifies(resultVar, resultTerm);
}

private void handleAppendAction(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    StringTermImpl z = new StringTermImpl(append);
    u.unifies(result, z);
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
        if (t instanceof VarTerm) {
            processVarTerm(sb, (VarTerm) t);
        } else if (t instanceof StringTerm) {
            sb.append(((StringTerm) t).getString());
        } else {
            sb.append(t.toString());
        }
    }
    return sb.toString();
}

private void processVarTerm(StringBuilder sb, VarTerm varTerm) {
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

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logActionExecution(String agName, Action act) {
    if (shouldLogAtInfoLevel(act)) {
        logAtInfoLevel(agName, act);
    } else {
        logAtWarningOrSevereLevel(agName, act);
    }
}

private boolean shouldLogAtInfoLevel(Action act) {
    return AJPFLogger.ltInfo(logname) && 
           (act.getLogLevel() == AJPFLogger.INFO || 
            act.getLogLevel() == AJPFLogger.FINE || 
            act.getLogLevel() == AJPFLogger.FINER || 
            act.getLogLevel() == AJPFLogger.FINEST);
}

private void logAtInfoLevel(String agName, Action act) {
    switch (act.getLogLevel()) {
        case AJPFLogger.INFO:
            AJPFLogger.info(logname, agName + " done " + printAction(act));
            break;
        case AJPFLogger.FINE:
            AJPFLogger.fine(logname, agName + " done " + printAction(act));
            break;
        case AJPFLogger.FINER:
            AJPFLogger.finer(logname, agName + " done " + printAction(act));
            break;
        case AJPFLogger.FINEST:
            AJPFLogger.finest(logname, agName + " done " + printAction(act));
            break;
    }
}

private void logAtWarningOrSevereLevel(String agName, Action act) {
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void checkProtocolCompliance(String agName, Action act) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        checkSendMessageCompliance(agName, (SendAction) act, monMe);
    } else {
        checkEventCompliance(agName, act, monMe);
    }
}

private void checkSendMessageCompliance(String agName, SendAction sendAction, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String messageCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    
    if (!monitor.check(messageCheck)) {
        monMe.manageProtocolViolation();
    }
}

private void checkEventCompliance(String agName, Action act, Monitorable monMe) {
    String eventStr = "event(" + agName + ", " + act.toString() + ")";
    if (!eventStr.equals(lastEvent)) {
        lastEvent = eventStr;
        if (!monitor.check(eventStr)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}