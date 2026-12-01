public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    Unifier u = new Unifier();

    handleActionExecution(agName, act, u);
    handleLogging(agName, act);
    handleMonitoring(agName, act);

    return u;
}

private void handleActionExecution(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return;
    }

    switch (act.getFunctor()) {
        case "sum":
            handleArithmeticOperation(act, u, (x, y) -> x + y);
            break;
        case "minus":
            handleArithmeticOperation(act, u, (x, y) -> x - y);
            break;
        case "div":
            handleArithmeticOperation(act, u, (x, y) -> x / y);
            break;
        case "times":
            handleArithmeticOperation(act, u, (x, y) -> x * y);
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

private void handleArithmeticOperation(Action act, Unifier u, ArithmeticOperation operation) {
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

private void handlePrintAction(Action act) {
    StringBuilder s = new StringBuilder();
    for (Term t : act.getTerms()) {
        if (t instanceof VarTerm) {
            handleVarTermPrinting((VarTerm) t, s);
        } else if (t instanceof StringTerm) {
            s.append(((StringTerm) t).getString());
        } else {
            s.append(t.toString());
        }
    }
    System.out.println(s.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleVarTermPrinting(VarTerm varTerm, StringBuilder s) {
    if (varTerm.isGround()) {
        Term tg = varTerm.getValue();
        if (tg instanceof StringTerm) {
            s.append(((StringTerm) tg).getString());
        } else {
            s.append(tg.toString());
        }
    } else {
        s.append(varTerm.toString());
    }
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(String agName, Action act) {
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
    
    // Handle severe and warning logging regardless of ltInfo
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
            handleSendActionMonitoring((SendAction) act, agName, monMe);
        } else {
            handleEventMonitoring(agName, act, monMe);
        }
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String monitorCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(monitorCheck)) {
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