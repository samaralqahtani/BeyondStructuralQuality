public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    Unifier u = new Unifier();

    handleSpecialActions(agName, act, u);
    handleLogging(act, agName);
    handleMonitoring(act, agName);

    return u;
}

private void handleSpecialActions(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else if (isArithmeticOperation(act)) {
        handleArithmeticOperations(act, u);
    } else if (act.getFunctor().equals("append")) {
        handleAppendAction(act, u);
    } else if (act.getFunctor().equals("toString")) {
        handleToStringAction(act, u);
    } else if (act.getFunctor().equals("print")) {
        handlePrintAction(act);
    } else if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        handlePrintStateAction(agName, act);
    }
}

private boolean isArithmeticOperation(Action act) {
    return act.getFunctor().equals("sum") || 
           act.getFunctor().equals("minus") || 
           act.getFunctor().equals("div") || 
           act.getFunctor().equals("times");
}

private void handleArithmeticOperations(Action act, Unifier u) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = switch (act.getFunctor()) {
        case "sum" -> x.solve() + y.solve();
        case "minus" -> x.solve() - y.solve();
        case "div" -> x.solve() / y.solve();
        case "times" -> x.solve() * y.solve();
        default -> 0;
    };
    
    u.unifies(resultVar, new NumberTermImpl(result));
}

private void handleAppendAction(Action act, Unifier u) throws AILexception {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void handleToStringAction(Action act, Unifier u) throws AILexception {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void handlePrintAction(Action act) {
    StringBuilder s = new StringBuilder();
    for (Term t : act.getTerms()) {
        if (t instanceof VarTerm varTerm) {
            if (varTerm.isGround()) {
                Term tg = varTerm.getValue();
                if (tg instanceof StringTerm stringTerm) {
                    s.append(stringTerm.getString());
                } else {
                    s.append(tg.toString());
                }
            } else {
                s.append(t.toString());
            }
        } else if (t instanceof StringTerm stringTerm) {
            s.append(stringTerm.getString());
        } else {
            s.append(t.toString());
        }
    }
    System.out.println(s);
    act.setLogLevel(AJPFLogger.FINER);
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        String message = agName + " done " + printAction(act);
        switch (act.getLogLevel()) {
            case AJPFLogger.INFO -> AJPFLogger.info(logname, message);
            case AJPFLogger.FINE -> AJPFLogger.fine(logname, message);
            case AJPFLogger.FINER -> AJPFLogger.finer(logname, message);
            case AJPFLogger.FINEST -> AJPFLogger.finest(logname, message);
            case AJPFLogger.SEVERE -> AJPFLogger.severe(logname, message);
            case AJPFLogger.WARNING -> AJPFLogger.warning(logname, message);
        }
    }
}

private void handleMonitoring(Action act, String agName) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction sendAction) {
        handleSendActionMonitoring(sendAction, agName, monMe);
    } else {
        handleEventMonitoring(act, agName, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(checkString)) {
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