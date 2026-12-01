public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    
    Unifier u = new Unifier();

    // Handle specific action types
    handleSendAction(act, agName);
    u = handleArithmeticActions(act, u);
    u = handleStringActions(act, u);
    handlePrintActions(act, agName);
    handleLoggingActions(act, agName);
    handleMonitoringActions(act, agName);

    return u;
}

private void handleSendAction(Action act, String agName) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
}

private Unifier handleArithmeticActions(Action act, Unifier u) {
    String functor = act.getFunctor();
    Unifier result = u;
    
    switch (functor) {
        case "sum":
            result = performArithmeticOperation(act, (x, y) -> x + y, result);
            break;
        case "minus":
            result = performArithmeticOperation(act, (x, y) -> x - y, result);
            break;
        case "div":
            result = performArithmeticOperation(act, (x, y) -> x / y, result);
            break;
        case "times":
            result = performArithmeticOperation(act, (x, y) -> x * y, result);
            break;
    }
    
    return result;
}

private Unifier performArithmeticOperation(Action act, ArithmeticOperation operation, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = operation.apply(x.solve(), y.solve());
    NumberTermImpl resultTerm = new NumberTermImpl(result);
    
    u.unifies(resultVar, resultTerm);
    return u;
}

private Unifier handleStringActions(Action act, Unifier u) {
    Unifier result = u;
    
    if (act.getFunctor().equals("append")) {
        StringTerm x = (StringTerm) act.getTerm(0);
        StringTerm y = (StringTerm) act.getTerm(1);
        String append = x.getString() + y.getString();
        VarTerm resultVar = (VarTerm) act.getTerm(2);
        StringTermImpl resultTerm = new StringTermImpl(append);
        result.unifies(resultVar, resultTerm);
    }
    
    if (act.getFunctor().equals("toString")) {
        Term x = act.getTerm(0);
        String s = x.toString();
        VarTerm resultVar = (VarTerm) act.getTerm(1);
        result.unifies(resultVar, new StringTermImpl(s));
    }
    
    return result;
}

private void handlePrintActions(Action act, String agName) {
    if (act.getFunctor().equals("print")) {
        String s = buildPrintString(act);
        System.out.println(s);
        act.setLogLevel(AJPFLogger.FINER);
    }
    
    if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        System.out.println(agentmap.get(agName).toString());
        act.setLogLevel(AJPFLogger.FINER);
    }
}

private String buildPrintString(Action act) {
    StringBuilder sb = new StringBuilder();
    
    for (Term t: act.getTerms()) {
        if (t instanceof VarTerm) {
            if (t.isGround()) {
                Term tg = ((VarTerm) t).getValue();
                if (tg instanceof StringTerm) {
                    sb.append(((StringTerm) tg).getString());
                } else {
                    sb.append(tg.toString());
                }
            } else {
                sb.append(t.toString());
            }
        } else if (t instanceof StringTerm) {
            sb.append(((StringTerm) t).getString());
        } else {
            sb.append(t.toString());
        }
    }
    
    return sb.toString();
}

private void handleLoggingActions(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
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
    
    String message = agName + " done " + printAction(act);
    
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void handleMonitoringActions(Action act, String agName) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendActionMonitoring((SendAction) act, agName, monMe);
    } else {
        handleEventMonitoring(act, agName, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    if (!monitor.check("msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")")) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(Action act, String agName, Monitorable monMe) {
    String currentEvent = "event(" + agName + ", " + act.toString() + ")";
    if (!currentEvent.equals(lastEvent)) {
        lastEvent = currentEvent;
        if (!monitor.check(currentEvent)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}

@FunctionalInterface
private interface ArithmeticOperation {
    double apply(double x, double y);
}