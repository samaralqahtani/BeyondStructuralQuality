public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    if (!act.getFunctor().equals("print")) {
        lastAgent = agName;
        lastAction = act;
    }

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return unifier;
    }

    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            handleArithmeticAction(act, unifier);
            break;

        case "append":
            handleAppendAction(act, unifier);
            break;

        case "toString":
            handleToStringAction(act, unifier);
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
        handleMonitorableAction(agName, act);
    }

    return unifier;
}

private void handleArithmeticAction(Action act, Unifier unifier) throws AILexception {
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
            throw new AILexception("Unsupported arithmetic operation: " + act.getFunctor());
    }

    unifier.unifies(result, new NumberTermImpl(computedValue));
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendedString = x.getString() + y.getString();
    unifier.unifies(result, new StringTermImpl(appendedString));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(x.toString()));
}

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        if (term instanceof VarTerm && term.isGround()) {
            Term groundValue = ((VarTerm) term).getValue();
            output.append(groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString());
        } else if (term instanceof StringTerm) {
            output.append(((StringTerm) term).getString());
        } else {
            output.append(term.toString());
        }
    }

    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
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
            default:
                break;
        }
    }

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void handleMonitorableAction(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        Message message = ((SendAction) act).getMessage(agName);
        String monitorCheck = "msg(" + message.getIlForce() + ", " + agName + ", " + message.getReceiver() + ", " + message.getPropCont() + ")";
        if (!monitor.check(monitorCheck)) {
            monitorable.manageProtocolViolation();
        }
    } else {
        String event = "event(" + agName + ", " + act.toString() + ")";
        if (!event.equals(lastEvent)) {
            lastEvent = event;
            if (!monitor.check(event)) {
                consistent = false;
                monitorable.manageProtocolViolation();
            }
        }
    }
}