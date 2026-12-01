public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    Unifier u = new Unifier();

    // Handle different action types
    if (act instanceof SendAction) {
        handleSendAction(agName, act, u);
    } else if (act.getFunctor().equals("sum")) {
        handleSumAction(act, u);
    } else if (act.getFunctor().equals("minus")) {
        handleMinusAction(act, u);
    } else if (act.getFunctor().equals("div")) {
        handleDivAction(act, u);
    } else if (act.getFunctor().equals("times")) {
        handleTimesAction(act, u);
    } else if (act.getFunctor().equals("append")) {
        handleAppendAction(act, u);
    } else if (act.getFunctor().equals("toString")) {
        handleToStringAction(act, u);
    } else if (act.getFunctor().equals("print")) {
        handlePrintAction(act);
    } else if (act.getFunctor().equals("printstate") || act.getFunctor().equals("printagentstate")) {
        handlePrintStateAction(agName, act);
    }

    // Handle logging
    handleLogging(act, agName);

    // Handle monitoring
    handleMonitoring(act, agName);

    return u;
}

private void handleSendAction(String agName, Action act, Unifier u) {
    executeSendAction(agName, (SendAction) act);
}

private void handleSumAction(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() + y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void handleMinusAction(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() - y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void handleDivAction(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() / y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void handleTimesAction(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm sum = (VarTerm) act.getTerm(2);
    double d = x.solve() * y.solve();
    NumberTermImpl z = new NumberTermImpl(d);
    u.unifies(sum, z);
}

private void handleAppendAction(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    StringTermImpl z = new StringTermImpl(append);
    u.unifies(result, z);
}

private void handleToStringAction(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void handlePrintAction(Action act) {
    String s = "";
    for (Term t : act.getTerms()) {
        if (t instanceof VarTerm) {
            if (t.isGround()) {
                Term tg = ((VarTerm) t).getValue();
                if (tg instanceof StringTerm) {
                    s += ((StringTerm) tg).getString();
                } else {
                    s += tg.toString();
                }
            } else {
                s += t.toString();
            }
        } else if (t instanceof StringTerm) {
            s += ((StringTerm) t).getString();
        } else {
            s += t.toString();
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

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void handleMonitoring(Action act, String agName) {
    if (this instanceof Monitorable && consistent) {
        Monitorable monMe = (Monitorable) this;

        if (act instanceof SendAction) {
            Message m = ((SendAction) act).getMessage(agName);
            if (!monitor.check("msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")")) {
                monMe.manageProtocolViolation();
            }
        } else {
            String currentEvent = "event(" + agName + ", " + act.toString() + ")";
            if (!currentEvent.equals(lastEvent)) {
                lastEvent = currentEvent;
                if (!monitor.check(currentEvent)) {
                    consistent = false;
                    monMe.manageProtocolViolation();
                }
            }
        }
    }
}