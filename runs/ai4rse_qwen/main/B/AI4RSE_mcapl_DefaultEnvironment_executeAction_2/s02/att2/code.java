public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    processAction(agName, act, u);
    handleLogging(act, agName);
    performMonitoring(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return "print".equals(act.getFunctor());
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void processAction(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction sendAction) {
        executeSendAction(agName, sendAction);
    } else if (isArithmeticOperation(act)) {
        performArithmeticOperation(act, u);
    } else {
        performOtherOperations(agName, act, u);
    }
}

private boolean isArithmeticOperation(Action act) {
    String functor = act.getFunctor();
    return "sum".equals(functor) || "minus".equals(functor) || 
           "div".equals(functor) || "times".equals(functor);
}

private void performArithmeticOperation(Action act, Unifier u) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = calculateArithmeticResult(act.getFunctor(), x, y);
    u.unifies(resultVar, new NumberTermImpl(result));
}

private double calculateArithmeticResult(String functor, NumberTerm x, NumberTerm y) {
    return switch (functor) {
        case "sum" -> x.solve() + y.solve();
        case "minus" -> x.solve() - y.solve();
        case "div" -> x.solve() / y.solve();
        case "times" -> x.solve() * y.solve();
        default -> 0.0;
    };
}

private void performOtherOperations(String agName, Action act, Unifier u) throws AILexception {
    switch (act.getFunctor()) {
        case "append" -> handleAppendOperation(act, u);
        case "toString" -> handleToStringOperation(act, u);
        case "print" -> handlePrintOperation(act);
        case "printstate", "printagentstate" -> handlePrintStateOperation(agName, act);
    }
}

private void handleAppendOperation(Action act, Unifier u) throws AILexception {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void handleToStringOperation(Action act, Unifier u) throws AILexception {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void handlePrintOperation(Action act) {
    StringBuilder output = buildPrintOutput(act);
    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private StringBuilder buildPrintOutput(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        output.append(extractTermValue(t));
    }
    return output;
}

private String extractTermValue(Term t) {
    if (t instanceof VarTerm varTerm) {
        return extractVarTermValue(varTerm);
    } else if (t instanceof StringTerm stringTerm) {
        return stringTerm.getString();
    } else {
        return t.toString();
    }
}

private String extractVarTermValue(VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term tg = varTerm.getValue();
        if (tg instanceof StringTerm stringTerm) {
            return stringTerm.getString();
        } else {
            return tg.toString();
        }
    } else {
        return varTerm.toString();
    }
}

private void handlePrintStateOperation(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        logActionExecution(act, agName);
    }
}

private void logActionExecution(Action act, String agName) {
    String message = agName + " done " + printAction(act);
    int logLevel = act.getLogLevel();
    
    if (logLevel == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (logLevel == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    } else {
        logAtInfoLevel(act, message);
    }
}

private void logAtInfoLevel(Action act, String message) {
    switch (act.getLogLevel()) {
        case AJPFLogger.INFO -> AJPFLogger.info(logname, message);
        case AJPFLogger.FINE -> AJPFLogger.fine(logname, message);
        case AJPFLogger.FINER -> AJPFLogger.finer(logname, message);
        case AJPFLogger.FINEST -> AJPFLogger.finest(logname, message);
    }
}

private void performMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable monitorable) || !consistent) {
        return;
    }
    
    if (act instanceof SendAction sendAction) {
        monitorSendAction(agName, sendAction, monitorable);
    } else {
        monitorEventAction(agName, act, monitorable);
    }
}

private void monitorSendAction(String agName, SendAction sendAction, Monitorable monitorable) {
    Message m = sendAction.getMessage(agName);
    String checkString = formatMessageCheck(m.getIlForce(), agName, m.getReceiver(), m.getPropCont());
    if (!monitor.check(checkString)) {
        monitorable.manageProtocolViolation();
    }
}

private String formatMessageCheck(String ilForce, String sender, String receiver, Object content) {
    return "msg(" + ilForce + ", " + sender + ", " + receiver + ", " + content + ")";
}

private void monitorEventAction(String agName, Action act, Monitorable monitorable) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}