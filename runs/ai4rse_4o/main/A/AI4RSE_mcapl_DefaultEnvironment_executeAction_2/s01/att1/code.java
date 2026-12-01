public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }

    Unifier u = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return u;
    }

    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticAction(act, u);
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

        default:
            break;
    }

    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        handleMonitoring(agName, act);
    }

    return u;
}

private void handleArithmeticAction(Action act, Unifier u) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double computation = 0;

    switch (act.getFunctor()) {
        case "sum":
            computation = x.solve() + y.solve();
            break;
        case "minus":
            computation = x.solve() - y.solve();
            break;
        case "div":
            computation = x.solve() / y.solve();
            break;
        case "times":
            computation = x.solve() * y.solve();
            break;
    }

    u.unifies(result, new NumberTermImpl(computation));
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
        if (t instanceof VarTerm && t.isGround()) {
            Term tg = ((VarTerm) t).getValue();
            s.append(tg instanceof StringTerm ? ((StringTerm) tg).getString() : tg.toString());
        } else if (t instanceof StringTerm) {
            s.append(((StringTerm) t).getString());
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

private void logAction(String agName, Action act) {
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

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void handleMonitoring(String agName, Action act) {
    Monitorable monMe = (Monitorable) this;

    if (act instanceof SendAction) {
        Message m = ((SendAction) act).getMessage(agName);
        if (!monitor.check("msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")")) {
            monMe.manageProtocolViolation();
        }
    } else {
        String event = "event(" + agName + ", " + act.toString() + ")";
        if (!event.equals(lastEvent)) {
            lastEvent = event;
            if (!monitor.check(event)) {
                consistent = false;
                monMe.manageProtocolViolation();
            }
        }
    }
}