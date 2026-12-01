public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier u = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else {
        handleBasicActions(act, u);
    }

    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        handleMonitoring(agName, act);
    }

    return u;
}

private void updateLastAction(String agName, Action act) {
    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void handleBasicActions(Action act, Unifier u) throws AILexception {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticActions(act, u);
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
            handlePrintStateAction(act);
            break;
        default:
            break;
    }
}

private void handleArithmeticActions(Action act, Unifier u) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double computationResult = 0;

    switch (act.getFunctor()) {
        case "sum":
            computationResult = x.solve() + y.solve();
            break;
        case "minus":
            computationResult = x.solve() - y.solve();
            break;
        case "div":
            computationResult = x.solve() / y.solve();
            break;
        case "times":
            computationResult = x.solve() * y.solve();
            break;
    }

    u.unifies(result, new NumberTermImpl(computationResult));
}

private void handleAppendAction(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    String appendResult = x.getString() + y.getString();
    u.unifies(result, new StringTermImpl(appendResult));
}

private void handleToStringAction(Action act, Unifier u) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(x.toString()));
}

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term t : act.getTerms()) {
        if (t instanceof VarTerm && t.isGround()) {
            Term groundValue = ((VarTerm) t).getValue();
            output.append(groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString());
        } else if (t instanceof StringTerm) {
            output.append(((StringTerm) t).getString());
        } else {
            output.append(t.toString());
        }
    }
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private void handlePrintStateAction(Action act) {
    System.out.println(agentmap.get(lastAgent).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        String logMessage = agName + " done " + printAction(act);
        switch (act.getLogLevel()) {
            case AJPFLogger.INFO:
                AJPFLogger.info(logname, logMessage);
                break;
            case AJPFLogger.FINE:
                AJPFLogger.fine(logname, logMessage);
                break;
            case AJPFLogger.FINER:
                AJPFLogger.finer(logname, logMessage);
                break;
            case AJPFLogger.FINEST:
                AJPFLogger.finest(logname, logMessage);
                break;
        }
    }

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void handleMonitoring(String agName, Action act) throws AILexception {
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