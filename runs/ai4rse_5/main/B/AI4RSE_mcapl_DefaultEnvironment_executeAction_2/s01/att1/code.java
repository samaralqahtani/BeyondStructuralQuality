public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, unifier);
    logCompletedAction(agName, act);
    checkMonitor(agName, act);

    return unifier;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier unifier) {
    switch (act.getFunctor()) {
        case "sum":
            executeArithmeticAction(act, unifier, '+');
            break;
        case "minus":
            executeArithmeticAction(act, unifier, '-');
            break;
        case "div":
            executeArithmeticAction(act, unifier, '/');
            break;
        case "times":
            executeArithmeticAction(act, unifier, '*');
            break;
        case "append":
            executeAppendAction(act, unifier);
            break;
        case "toString":
            executeToStringAction(act, unifier);
            break;
        case "print":
            executePrintAction(act);
            break;
        case "printstate":
        case "printagentstate":
            executePrintStateAction(agName, act);
            break;
        default:
            break;
    }
}

private void executeArithmeticAction(Action act, Unifier unifier, char operator) {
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
            throw new IllegalArgumentException("Unsupported arithmetic operator: " + operator);
    }
}

private void executeAppendAction(Action act, Unifier unifier) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    unifier.unifies(
        result,
        new StringTermImpl(left.getString() + right.getString())
    );
}

private void executeToStringAction(Action act, Unifier unifier) {
    Term value = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(value.toString()));
}

private void executePrintAction(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(printableValue(term));
    }

    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String printableValue(Term term) {
    if (term instanceof VarTerm) {
        VarTerm variable = (VarTerm) term;
        return variable.isGround()
            ? printableGroundValue(variable.getValue())
            : variable.toString();
    }

    return printableGroundValue(term);
}

private String printableGroundValue(Term term) {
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
        logAtInformationalLevel(logLevel, message);
    }

    logAtWarningLevel(logLevel, message);
}

private void logAtInformationalLevel(int logLevel, String message) {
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

private void logAtWarningLevel(int logLevel, String message) {
    if (logLevel == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (logLevel == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void checkMonitor(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMessageMonitor(agName, (SendAction) act, monitorable);
    } else {
        checkEventMonitor(agName, act, monitorable);
    }
}

private void checkMessageMonitor(
        String agName,
        SendAction action,
        Monitorable monitorable) {
    Message message = action.getMessage(agName);
    String monitorEvent = "msg("
        + message.getIlForce() + ", "
        + agName + ", "
        + message.getReceiver() + ", "
        + message.getPropCont() + ")";

    if (!monitor.check(monitorEvent)) {
        monitorable.manageProtocolViolation();
    }
}

private void checkEventMonitor(
        String agName,
        Action act,
        Monitorable monitorable) {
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