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

private void handleActionExecution(String agName, Action act, Unifier u) throws AILexception {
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
        handlePrintStateAction(agName);
    }
}

private boolean isArithmeticAction(Action act) {
    String functor = act.getFunctor();
    return functor.equals("sum") || functor.equals("minus") || 
           functor.equals("div") || functor.equals("times");
}

private void handleArithmeticAction(Action act, Unifier u) {
    String functor = act.getFunctor();
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = calculateArithmeticResult(functor, x, y);
    u.unifies(resultVar, new NumberTermImpl(result));
}

private double calculateArithmeticResult(String functor, NumberTerm x, NumberTerm y) {
    switch (functor) {
        case "sum":
            return x.solve() + y.solve();
        case "minus":
            return x.solve() - y.solve();
        case "div":
            return x.solve() / y.solve();
        case "times":
            return x.solve() * y.solve();
        default:
            return 0.0;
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

private boolean isPrintStateAction(Action act) {
    String functor = act.getFunctor();
    return functor.equals("printstate") || functor.equals("printagentstate");
}

private void handlePrintStateAction(String agName) {
    System.out.println(agentmap.get(agName).toString());
}

private void handleLogging(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        logAtInfoLevel(act, agName);
    }
    
    logAtWarningOrSevereLevel(act, agName);
}

private void logAtInfoLevel(Action act, String agName) {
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
    }
}

private void logAtWarningOrSevereLevel(Action act, String agName) {
    String message = agName + " done " + printAction(act);
    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, message);
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, message);
            break;
    }
}

private void handleMonitoring(String agName, Action act) {
    if (this instanceof Monitorable && consistent) {
        Monitorable monMe = (Monitorable) this;
        
        if (act instanceof SendAction) {
            handleSendActionMonitoring(agName, (SendAction) act, monMe);
        } else {
            handleEventMonitoring(agName, act, monMe);
        }
    }
}

private void handleSendActionMonitoring(String agName, SendAction sendAction, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + 
                         m.getReceiver() + ", " + m.getPropCont() + ")";
    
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