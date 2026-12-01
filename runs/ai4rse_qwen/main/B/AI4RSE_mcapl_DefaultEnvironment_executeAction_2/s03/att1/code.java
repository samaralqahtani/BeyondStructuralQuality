public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    Unifier u = new Unifier();

    handleActionExecution(agName, act, u);
    handleLogging(act, agName);
    handleMonitoring(act, agName);

    return u;
}

private void handleActionExecution(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else if (isArithmeticOperation(act)) {
        handleArithmeticOperation(act, u);
    } else if (act.getFunctor().equals("append")) {
        handleAppendOperation(act, u);
    } else if (act.getFunctor().equals("toString")) {
        handleToStringOperation(act, u);
    } else if (act.getFunctor().equals("print")) {
        handlePrintOperation(act);
    } else if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        handlePrintStateOperation(agName);
    }
}

private boolean isArithmeticOperation(Action act) {
    String functor = act.getFunctor();
    return functor.equals("sum") || functor.equals("minus") || 
           functor.equals("div") || functor.equals("times");
}

private void handleArithmeticOperation(Action act, Unifier u) {
    String functor = act.getFunctor();
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result;
    switch (functor) {
        case "sum":
            result = x.solve() + y.solve();
            break;
        case "minus":
            result = x.solve() - y.solve();
            break;
        case "div":
            result = x.solve() / y.solve();
            break;
        case "times":
            result = x.solve() * y.solve();
            break;
        default:
            return;
    }
    
    u.unifies(resultVar, new NumberTermImpl(result));
}

private void handleAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void handleToStringOperation(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void handlePrintOperation(Action act) {
    StringBuilder s = new StringBuilder();
    for (Term t : act.getTerms()) {
        if (t instanceof VarTerm) {
            if (t.isGround()) {
                Term tg = ((VarTerm) t).getValue();
                if (tg instanceof StringTerm) {
                    s.append(((StringTerm) tg).getString());
                } else {
                    s.append(tg.toString());
                }
            } else {
                s.append(t.toString());
            }
        } else if (t instanceof StringTerm) {
            s.append(((StringTerm) t).getString());
        } else {
            s.append(t.toString());
        }
    }
    System.out.println(s.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handlePrintStateOperation(String agName) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(Action act, String agName) {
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

private void handleMonitoring(Action act, String agName) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendActionMonitoring((SendAction) act, agName, monMe);
    } else {
        handleRegularActionMonitoring(act, agName, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String monitorCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(monitorCheck)) {
        monMe.manageProtocolViolation();
    }
}

private void handleRegularActionMonitoring(Action act, String agName, Monitorable monMe) {
    String event = "event(" + agName + ", " + act.toString() + ")";
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}