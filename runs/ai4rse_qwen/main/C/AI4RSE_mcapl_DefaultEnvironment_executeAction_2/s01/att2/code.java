public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    handleActionExecution(agName, act, u);
    handleLogging(act, agName);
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

private void handleActionExecution(String agName, Action act, Unifier u) {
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
    double apply(double x, double y);
}

private void performArithmeticOperation(Action act, Unifier u, ArithmeticOperation operation) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double computedValue = operation.apply(x.solve(), y.solve());
    u.unifies(result, new NumberTermImpl(computedValue));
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
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
        sb.append(resolveTermToString(t));
    }
    System.out.println(sb.toString());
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

private boolean isPrintStateAction(Action act) {
    return act.getFunctor().equals("printstate") || 
           act.getFunctor().equals("printagentstate");
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        logAtAppropriateLevel(act, agName);
    }
    
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void logAtAppropriateLevel(Action act, String agName) {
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

private void handleMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    if (act instanceof SendAction) {
        handleSendActionMonitoring(agName, act, monMe);
    } else {
        handleEventMonitoring(agName, act, monMe);
    }
}

private void handleSendActionMonitoring(String agName, Action act, Monitorable monMe) {
    Message m = ((SendAction) act).getMessage(agName);
    String messageCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(messageCheck)) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(String agName, Action act, Monitorable monMe) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}