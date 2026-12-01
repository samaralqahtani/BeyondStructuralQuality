public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    if (!"print".equals(act.getFunctor())) {
        updateLastAction(agName, act);
    }

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return unifier;
    }

    processAction(agName, act, unifier);
    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        processMonitorableAction(agName, act);
    }

    return unifier;
}

private void updateLastAction(String agName, Action act) {
    lastAgent = agName;
    lastAction = act;
}

private void processAction(String agName, Action act, Unifier unifier) throws AILexception {
    switch (act.getFunctor()) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            processArithmeticAction(act, unifier);
            break;

        case "append":
            processAppendAction(act, unifier);
            break;

        case "toString":
            processToStringAction(act, unifier);
            break;

        case "print":
            processPrintAction(act);
            break;

        case "printstate":
        case "printagentstate":
            processPrintStateAction(agName, act);
            break;

        default:
            break;
    }
}

private void processArithmeticAction(Action act, Unifier unifier) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double computedValue = calculateArithmeticValue(act.getFunctor(), x, y);
    unifier.unifies(result, new NumberTermImpl(computedValue));
}

private double calculateArithmeticValue(String functor, NumberTerm x, NumberTerm y) throws AILexception {
    switch (functor) {
        case "sum":
            return x.solve() + y.solve();
        case "minus":
            return x.solve() - y.solve();
        case "div":
            return x.solve() / y.solve();
        case "times":
            return x.solve() * y.solve();
        default:
            throw new AILexception("Unsupported arithmetic operation: " + functor);
    }
}

private void processAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    String appendedString = x.getString() + y.getString();
    unifier.unifies(result, new StringTermImpl(appendedString));
}

private void processToStringAction(Action act, Unifier unifier) {
    Term x = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(x.toString()));
}

private void processPrintAction(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(getTermRepresentation(term));
    }

    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String getTermRepresentation(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        Term groundValue = ((VarTerm) term).getValue();
        return groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString();
    } else if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    } else {
        return term.toString();
    }
}

private void processPrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        String logMessage = agName + " done " + printAction(act);
        logByLevel(act.getLogLevel(), logMessage);
    }

    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, agName + " done " + printAction(act));
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, agName + " done " + printAction(act));
    }
}

private void logByLevel(int logLevel, String message) {
    switch (logLevel) {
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
        default:
            break;
    }
}

private void processMonitorableAction(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        processMonitorableSendAction(agName, (SendAction) act, monitorable);
    } else {
        processMonitorableEventAction(agName, act, monitorable);
    }
}

private void processMonitorableSendAction(String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String monitorCheck = String.format("msg(%s, %s, %s, %s)", message.getIlForce(), agName, message.getReceiver(), message.getPropCont());
    if (!monitor.check(monitorCheck)) {
        monitorable.manageProtocolViolation();
    }
}

private void processMonitorableEventAction(String agName, Action act, Monitorable monitorable) {
    String event = String.format("event(%s, %s)", agName, act.toString());
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}