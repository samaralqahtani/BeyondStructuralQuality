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
    } else if (isArithmeticOperation(act)) {
        handleArithmeticOperation(act, u);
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
    handleLogging(agName, act);

    // Handle monitoring
    handleMonitoring(agName, act);

    return u;
}

private void handleSendAction(String agName, Action act, Unifier u) {
    executeSendAction(agName, (SendAction) act);
}

private boolean isArithmeticOperation(Action act) {
    String functor = act.getFunctor();
    return functor.equals("sum") || functor.equals("minus") || 
           functor.equals("div") || functor.equals("times");
}

private void handleArithmeticOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result;
    switch (act.getFunctor()) {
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
    
    NumberTermImpl z = new NumberTermImpl(result);
    u.unifies(resultVar, z);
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
            case AJPFLogger.SEVERE:
                AJPFLogger.severe(logname, message);
                break;
            case AJPFLogger.WARNING:
                AJPFLogger.warning(logname, message);
                break;
        }
    } else {
        if (act.getLogLevel() == AJPFLogger.SEVERE) {
            AJPFLogger.severe(logname, agName + " done " + printAction(act));
        } else if (act.getLogLevel() == AJPFLogger.WARNING) {
            AJPFLogger.warning(logname, agName + " done " + printAction(act));
        }
    }
}

private void handleMonitoring(String agName, Action act) {
    if (this instanceof Monitorable && consistent) {
        Monitorable monMe = (Monitorable) this;

        if (act instanceof SendAction) {
            Message m = ((SendAction) act).getMessage(agName);
            if (!monitor.check("msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")")) {
                monMe.manageProtocolViolation();
            }
        } else {
            String eventStr = "event(" + agName + ", " + act.toString() + ")";
            if (!eventStr.equals(lastEvent)) {
                lastEvent = eventStr;
                if (!monitor.check(eventStr)) {
                    consistent = false;
                    monMe.manageProtocolViolation();
                }
            }
        }
    }
}