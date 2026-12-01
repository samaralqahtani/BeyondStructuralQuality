public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        lastAgent = agName;
        lastAction = act;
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

private void processAction(String agName, Action act, Unifier u) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else if (isArithmeticOperation(act)) {
        handleArithmeticOperation(act, u);
    } else {
        handleOtherOperations(act, u);
    }
}

private boolean isArithmeticOperation(Action act) {
    String functor = act.getFunctor();
    return "sum".equals(functor) || "minus".equals(functor) || 
           "div".equals(functor) || "times".equals(functor);
}

private void handleArithmeticOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = calculateResult(act, x, y);
    u.unifies(resultVar, new NumberTermImpl(result));
}

private double calculateResult(Action act, NumberTerm x, NumberTerm y) {
    switch (act.getFunctor()) {
        case "sum": return x.solve() + y.solve();
        case "minus": return x.solve() - y.solve();
        case "div": return x.solve() / y.solve();
        case "times": return x.solve() * y.solve();
        default: return 0;
    }
}

private void handleOtherOperations(Action act, Unifier u) {
    switch (act.getFunctor()) {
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