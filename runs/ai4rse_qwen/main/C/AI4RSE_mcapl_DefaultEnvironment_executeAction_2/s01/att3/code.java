public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
    
    Unifier u = new Unifier();
    
    // Handle action execution
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else if (isArithmeticAction(act)) {
        handleArithmeticAction(act, u);
    } else if (act.getFunctor().equals("append")) {
        handleAppendAction(act, u);
    } else if (act.getFunctor().equals("toString")) {
        handleToStringAction(act, u);
    } else if (act.getFunctor().equals("print")) {
        handlePrintAction(act);
    } else if (isPrintStateAction(act)) {
        handlePrintStateAction(agName, act);
    }
    
    // Handle logging
    handleLogging(act, agName);
    
    // Handle monitoring
    handleMonitoring(agName, act);
    
    return u;
}

private boolean isArithmeticAction(Action act) {
    String functor = act.getFunctor();
    return functor.equals("sum") || functor.equals("minus") || 
           functor.equals("div") || functor.equals("times");
}

private void handleArithmeticAction(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    
    double computedValue;
    switch (act.getFunctor()) {
        case "sum":
            computedValue = x.solve() + y.solve();
            break;
        case "minus":
            computedValue = x.solve() - y.solve();
            break;
        case "div":
            computedValue = x.solve() / y.solve();
            break;
        case "times":
            computedValue = x.solve() * y.solve();
            break;
        default:
            return;
    }
    
    u.unifies(result, new NumberTermImpl(computedValue));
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
    StringBuilder sb = new StringBuilder();
    for (Term t : act.getTerms()) {
        if (t instanceof VarTerm) {
            VarTerm vt = (VarTerm) t;
            if (vt.isGround()) {
                Term tg = vt.getValue();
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
    System.out.println(sb.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private boolean isPrintStateAction(Action act) {
    return act.getFunctor().equals("printstate") || 
           act.getFunctor().equals("printagentstate");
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

private void handleMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable && consistent)) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    if (act instanceof SendAction) {
        Message m = ((SendAction) act).getMessage(agName);
        String messageCheck = "msg(" + m.getIlForce() + ", " + agName + ", " + m.getReceiver() + ", " + m.getPropCont() + ")";
        if (!monitor.check(messageCheck)) {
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