public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!isPrintAction(act)) {
        updateLastAction(agName, act);
    }
    
    Unifier u = new Unifier();
    executeCoreAction(agName, act, u);
    handleLogging(agName, act);
    performMonitoring(agName, act);
    
    return u;
}

private boolean isPrintAction(Action act) {
    return act.getFunctor().equals("print");
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void executeCoreAction(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return;
    }
    
    switch (act.getFunctor()) {
        case "sum":
            performSumOperation(act, u);
            break;
        case "minus":
            performMinusOperation(act, u);
            break;
        case "div":
            performDivOperation(act, u);
            break;
        case "times":
            performTimesOperation(act, u);
            break;
        case "append":
            performAppendOperation(act, u);
            break;
        case "toString":
            performToStringOperation(act, u);
            break;
        case "print":
            performPrintOperation(act);
            break;
        case "printstate":
        case "printagentstate":
            performPrintStateOperation(agName, act);
            break;
    }
}

private void performSumOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() + y.solve();
    u.unifies(sum, new NumberTermImpl(d));
}

private void performMinusOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() - y.solve();
    u.unifies(sum, new NumberTermImpl(d));
}

private void performDivOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() / y.solve();
    u.unifies(sum, new NumberTermImpl(d));
}

private void performTimesOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() * y.solve();
    u.unifies(sum, new NumberTermImpl(d));
}

private void performAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void performToStringOperation(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void performPrintOperation(Action act) {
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

private void performPrintStateOperation(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logAtInfoLevel(agName, act);
    } else {
        logAtSevereOrWarningLevel(agName, act);
    }
}

private void logAtInfoLevel(String agName, Action act) {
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

private void logAtSevereOrWarningLevel(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void performMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monMe = (Monitorable) this;
    if (act instanceof SendAction) {
        monitorSendAction((SendAction) act, agName, monMe);
    } else {
        monitorRegularAction(act, agName, monMe);
    }
}

private void monitorSendAction(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void monitorRegularAction(Action act, String agName, Monitorable monMe) {
    String eventString = "event(" + agName + ", " + act.toString() + ")";
    if (!eventString.equals(lastEvent)) {
        lastEvent = eventString;
        if (!monitor.check(eventString)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}