public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    
    // Handle different action types
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
    
    handleBuiltInAction(act, u);
    handlePrintAndStateActions(act, agName);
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

private void handleBuiltInAction(Action act, Unifier u) {
    switch (act.getFunctor()) {
        case "sum":
            handleArithmeticAction(act, u, (x, y) -> x + y);
            break;
        case "minus":
            handleArithmeticAction(act, u, (x, y) -> x - y);
            break;
        case "div":
            handleArithmeticAction(act, u, (x, y) -> x / y);
            break;
        case "times":
            handleArithmeticAction(act, u, (x, y) -> x * y);
            break;
        case "append":
            handleAppendAction(act, u);
            break;
        case "toString":
            handleToStringAction(act, u);
            break;
    }
}

@FunctionalInterface
private interface ArithmeticOperation {
    double apply(double x, double y);
}

private void handleArithmeticAction(Action act, Unifier u, ArithmeticOperation operation) {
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

private void handlePrintAndStateActions(Action act, String agName) {
    if (act.getFunctor().equals("print")) {
        handlePrintAction(act);
    } else if (act.getFunctor().equals("printstate") || 
               act.getFunctor().equals("printagentstate")) {
        handlePrintStateAction(agName);
    }
}

private void handlePrintAction(Action act) {
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
        sb.append(formatTerm(t));
    }
    System.out.println(sb.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String formatTerm(Term t) {
    if (t instanceof VarTerm) {
        return formatVarTerm((VarTerm) t);
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private String formatVarTerm(VarTerm varTerm) {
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

private void handlePrintStateAction(String agName) {
    System.out.println(agentmap.get(agName).toString());
    // Note: Missing act parameter to set log level - assuming this is intentional
}

private void handleLogging(Action act, String agName) {
    String message = agName + " done " + printAction(act);
    
    if (AJPFLogger.ltInfo(logname)) {
        logAtInfoLevel(act, message);
    }
    
    logAtWarningOrSevereLevel(act, message);
}

private void logAtInfoLevel(Action act, String message) {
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

private void logAtWarningOrSevereLevel(Action act, String message) {
    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, message);
            break;
    }
}

private void handleMonitoring(Action act, String agName) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendMonitoring((SendAction) act, agName, monMe);
    } else {
        handleGenericMonitoring(act, agName, monMe);
    }
}

private void handleSendMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + 
                        ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void handleGenericMonitoring(Action act, String agName, Monitorable monMe) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}