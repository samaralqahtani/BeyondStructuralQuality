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
        handleMonitoring(agName, act);
    }

    return unifier;
}

private void handleArithmeticAction(Action act, Unifier unifier) throws AILexception {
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

    NumberTermImpl resultTerm = new NumberTermImpl(computationResult);
    unifier.unifies(result, resultTerm);
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendedString = x.getString() + y.getString();
    StringTermImpl resultTerm = new StringTermImpl(appendedString);

    unifier.unifies(result, resultTerm);
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term term = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    StringTermImpl resultTerm = new StringTermImpl(term.toString());
    unifier.unifies(result, resultTerm);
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
        }
    }

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void handleMonitoring(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        Message message = ((SendAction) act).getMessage(agName);
        String monitorCheck = String.format("msg(%s, %s, %s, %s)", message.getIlForce(), agName, message.getReceiver(), message.getPropCont());
        if (!monitor.check(monitorCheck)) {
            monitorable.manageProtocolViolation();
        }
    } else {
        String event = String.format("event(%s, %s)", agName, act.toString());
        if (!event.equals(lastEvent)) {
            lastEvent = event;
            if (!monitor.check(event)) {
                consistent = false;
                monitorable.manageProtocolViolation();
            }
        }
    }
}