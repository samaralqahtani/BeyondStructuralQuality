public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    rememberLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, unifier);
    logCompletedAction(agName, act);
    monitorAction(agName, act);

    return unifier;
}

private void rememberLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier unifier) {
    String functor = act.getFunctor();

    if ("sum".equals(functor)) {
        executeArithmeticAction(act, unifier, '+');
    } else if ("minus".equals(functor)) {
        executeArithmeticAction(act, unifier, '-');
    } else if ("div".equals(functor)) {
        executeArithmeticAction(act, unifier, '/');
    } else if ("times".equals(functor)) {
        executeArithmeticAction(act, unifier, '*');
    } else if ("append".equals(functor)) {
        executeAppendAction(act, unifier);
    } else if ("toString".equals(functor)) {
        executeToStringAction(act, unifier);
    } else if ("print".equals(functor)) {
        executePrintAction(act);
    } else if ("printstate".equals(functor)
            || "printagentstate".equals(functor)) {
        executePrintStateAction(agName, act);
    }
}

private void executeArithmeticAction(
        Action act, Unifier unifier, char operator) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    double value = calculate(left.solve(), right.solve(), operator);
    unifier.unifies(result, new NumberTermImpl(value));
}

private double calculate(double left, double right, char operator) {
    switch (operator) {
        case '+':
            return left + right;
        case '-':
            return left - right;
        case '/':
            return left / right;
        case '*':
            return left * right;
        default:
            throw new IllegalArgumentException(
                    "Unsupported arithmetic operator: " + operator);
    }
}

private void executeAppendAction(Action act, Unifier unifier) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    unifier.unifies(
            result,
            new StringTermImpl(left.getString() + right.getString()));
}

private void executeToStringAction(Action act, Unifier unifier) {
    Term value = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(value.toString()));
}

private void executePrintAction(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(toPrintableString(term));
    }

    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String toPrintableString(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        return toPrintableString(((VarTerm) term).getValue());
    }

    if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    }

    return term.toString();
}

private void executePrintStateAction(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    int logLevel = act.getLogLevel();

    if (AJPFLogger.ltInfo(logname)) {
        logInformationalAction(logLevel, message);
    }

    logWarningOrSevereAction(logLevel, message);
}

private void logInformationalAction(int logLevel, String message) {
    if (logLevel == AJPFLogger.INFO) {
        AJPFLogger.info(logname, message);
    } else if (logLevel == AJPFLogger.FINE) {
        AJPFLogger.fine(logname, message);
    } else if (logLevel == AJPFLogger.FINER) {
        AJPFLogger.finer(logname, message);
    } else if (logLevel == AJPFLogger.FINEST) {
        AJPFLogger.finest(logname, message);
    }
}

private void logWarningOrSevereAction(int logLevel, String message) {
    if (logLevel == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (logLevel == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void monitorAction(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        monitorSendAction(agName, (SendAction) act, monitorable);
    } else {
        monitorEventAction(agName, act, monitorable);
    }
}

private void monitorSendAction(
        String agName, SendAction act, Monitorable monitorable) {
    Message message = act.getMessage(agName);
    String monitorMessage = "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";

    if (!monitor.check(monitorMessage)) {
        monitorable.manageProtocolViolation();
    }
}

private void monitorEventAction(
        String agName, Action act, Monitorable monitorable) {
    String event = "event(" + agName + ", " + act.toString() + ")";

    if (event.equals(lastEvent)) {
        return;
    }

    lastEvent = event;

    if (!monitor.check(event)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}