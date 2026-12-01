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
    } else if (act.getFunctor().equals("sum")) {
        performSumOperation(act, u);
    } else if (act.getFunctor().equals("minus")) {
        performMinusOperation(act, u);
    } else if (act.getFunctor().equals("div")) {
        performDivOperation(act, u);
    } else if (act.getFunctor().equals("times")) {
        performTimesOperation(act, u);
    } else if (act.getFunctor().equals("append")) {
        performAppendOperation(act, u);
    } else if (act.getFunctor().equals("toString")) {
        performToStringOperation(act, u);
    } else if (act.getFunctor().equals("print")) {
        performPrintOperation(act);
    } else if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        performPrintStateOperation(agName);
    }
}

private void performSumOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() + y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void performMinusOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() - y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void performDivOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() / y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void performTimesOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() * y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void performAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    StringTermImpl z = new StringTermImpl(append);
    u.unifies(result, z);
}

private void performToStringOperation(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void performPrintOperation(Action act) {
    String s = buildPrintString(act);
    System.out.println(s);
    act.setLogLevel(AJPFLogger.FINER);
}

private String buildPrintString(Action act) {
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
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

private void performPrintStateOperation(String agName) {
    System.out.println(agentmap.get(agName).toString());
    lastAction.setLogLevel(AJPFLogger.FINER);
}

private void handleLogging(Action act, String agName) {
    if (AJPFLogger.ltInfo(logname)) {
        switch (act.getLogLevel()) {
            case AJPFLogger.INFO:
                AJPFLogger.info(logname, agName + " done " + printAction(act));
                break;
            case AJPFLogger.FINE:
                AJPFLogger.fine(logname, agName + " done " + printAction(act));
                break;
            case AJPFLogger.FINER:
                AJPFLogger.finer(logname, agName + " done " + printAction(act));
                break;
            case AJPFLogger.FINEST:
                AJPFLogger.finest(logname, agName + " done " + printAction(act));
                break;
        }
    }

    switch (act.getLogLevel()) {
        case AJPFLogger.SEVERE:
            AJPFLogger.severe(logname, agName + " done " + printAction(act));
            break;
        case AJPFLogger.WARNING:
            AJPFLogger.warning(logname, agName + " done " + printAction(act));
            break;
    }
}

private void handleMonitoring(Action act, String agName) {
    if (this instanceof Monitorable && consistent) {
        Monitorable monMe = (Monitorable) this;

        if (act instanceof SendAction) {
            handleMessageMonitoring((SendAction) act, agName, monMe);
        } else {
            handleEventMonitoring(act, agName, monMe);
        }
    }
}

private void handleMessageMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    if (!monitor.check("msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")")) {
        monMe.manageProtocolViolation();
    }
}

private void handleEventMonitoring(Action act, String agName, Monitorable monMe) {
    String eventStr = "event(" + agName + ", " + act.toString() + ")";
    if (!eventStr.equals(lastEvent)) {
        lastEvent = eventStr;
        if (!monitor.check(eventStr)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}