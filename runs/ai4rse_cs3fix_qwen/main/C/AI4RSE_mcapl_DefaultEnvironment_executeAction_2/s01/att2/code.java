public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        lastAgent = agName;
        lastAction = act;
    }
    
    Unifier u = new Unifier();
    
    handleActionExecution(agName, act, u);
    logActionExecution(agName, act);
    checkProtocolViolations(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void handleActionExecution(String agName, Action act, Unifier u) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        executeBasicAction(act, u);
    }
}

private void executeBasicAction(Action act, Unifier u) {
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
            performStringAppend(act, u);
            break;
        case "toString":
            performToString(act, u);
            break;
        case "print":
            performPrint(act);
            break;
        case "printstate":
        case "printagentstate":
            performPrintState(agName);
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

private void performStringAppend(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    String result = x.getString() + y.getString();
    u.unifies(resultVar, new StringTermImpl(result));
}

private void performToString(Action act, Unifier u) {
    Term term = act.getTerm(0);
    VarTerm resultVar = (VarTerm) act.getTerm(1);
    
    u.unifies(resultVar, new StringTermImpl(term.toString()));
}

private void performPrint(Action act) {
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
        sb.append(resolveTermToString(t));
    }
    System.out.println(sb.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String resolveTermToString(Term t) {
    if (t instanceof VarTerm) {
        if (t.isGround()) {
            Term tg = ((VarTerm) t).getValue();
            if (tg instanceof StringTerm) {
                return ((StringTerm) tg).getString();
            } else {
                return tg.toString();
            }
        } else {
            return t.toString();
        }
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private void performPrintState(String agName) {
    System.out.println(agentmap.get(agName).toString());
    lastAction.setLogLevel(AJPFLogger.FINER);
}

private void logActionExecution(String agName, Action act) {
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
            case AJPFLogger.SEVERE:
                AJPFLogger.severe(logname, message);
                break;
            case AJPFLogger.WARNING:
                AJPFLogger.warning(logname, message);
                break;
        }
    }
}

private void checkProtocolViolations(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendActionMonitoring((SendAction) act, agName, monMe);
    } else {
        handleEventMonitoring(agName, act, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(String agName, Action act, Monitorable monMe) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}