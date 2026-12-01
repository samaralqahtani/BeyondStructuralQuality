public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);

    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
        return unifier;
    }

    processAction(agName, act, unifier);
    logAction(agName, act);

    if (this instanceof Monitorable && consistent) {
        monitorAction(agName, act);
    }

    return unifier;
}

private void processAction(String agName, Action act, Unifier unifier) throws AILexception {
    String functor = act.getFunctor();
    switch (functor) {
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
            // No action for unsupported functors
            break;
    }
}

private void handleArithmeticAction(Action act, Unifier unifier) throws AILexception {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);
    double computation = computeArithmetic(act.getFunctor(), x.solve(), y.solve());
    unifier.unifies(result, new NumberTermImpl(computation));
}

private double computeArithmetic(String functor, double x, double y) {
    switch (functor) {
        case "sum":
            return x + y;
        case "minus":
            return x - y;
        case "div":
            return x / y;
        case "times":
            return x * y;
        default:
            throw new IllegalArgumentException("Unsupported arithmetic operation: " + functor);
    }
}

private void handleAppendAction(Action act, Unifier unifier) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String result = x.getString() + y.getString();
    unifier.unifies((VarTerm) act.getTerm(2), new StringTermImpl(result));
}

private void handleToStringAction(Action act, Unifier unifier) {
    Term term = act.getTerm(0);
    String result = term.toString();
    unifier.unifies((VarTerm) act.getTerm(1), new StringTermImpl(result));
}

private void handlePrintAction(Action act) {
    StringBuilder output = new StringBuilder();
    for (Term term : act.getTerms()) {
        output.append(getTermAsString(term));
    }
    System.out.println(output);
    act.setLogLevel(AJPFLogger.FINER);
}

private String getTermAsString(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        Term groundValue = ((VarTerm) term).getValue();
        return groundValue instanceof StringTerm ? ((StringTerm) groundValue).getString() : groundValue.toString();
    } else if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    } else {
        return term.toString();
    }
}

private void handlePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName));
    act.setLogLevel(AJPFLogger.FINER);
}

private void logAction(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logInfo(agName, act);
    }
    logWarningsAndSevere(agName, act);
}

private void logInfo(String agName, Action act) {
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
        default:
            break;
    }
}

private void logWarningsAndSevere(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    if (act.getLogLevel() == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (act.getLogLevel() == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void monitorAction(String agName, Action act) {
    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        monitorSendAction(agName, (SendAction) act, monitorable);
    } else {
        monitorEvent(agName, act, monitorable);
    }
}

private void monitorSendAction(String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String msgCheck = String.format("msg(%s, %s, %s, %s)", message.getIlForce(), agName, message.getReceiver(), message.getPropCont());
    if (!monitor.check(msgCheck)) {
        monitorable.manageProtocolViolation();
    }
}

private void monitorEvent(String agName, Action act, Monitorable monitorable) {
    String event = String.format("event(%s, %s)", agName, act);
    if (!event.equals(lastEvent)) {
        lastEvent = event;
        if (!monitor.check(event)) {
            consistent = false;
            monitorable.manageProtocolViolation();
        }
    }
}