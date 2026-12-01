public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, result);
    logCompletedAction(agName, act);
    checkProtocolCompliance(agName, act);

    return result;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    String functor = act.getFunctor();

    switch (functor) {
        case "sum":
        case "minus":
        case "div":
        case "times":
            executeArithmeticAction(functor, act, result);
            break;
        case "append":
            executeAppendAction(act, result);
            break;
        case "toString":
            executeToStringAction(act, result);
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

private void executeArithmeticAction(String operation, Action act, Unifier result) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    double value = calculate(operation, left.solve(), right.solve());
    result.unifies(target, new NumberTermImpl(value));
}

private double calculate(String operation, double left, double right) {
    switch (operation) {
        case "sum":
            return left + right;
        case "minus":
            return left - right;
        case "div":
            return left / right;
        case "times":
            return left * right;
        default:
            throw new IllegalArgumentException("Unsupported arithmetic operation: " + operation);
    }
}

private void executeAppendAction(Action act, Unifier result) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    result.unifies(
        target,
        new StringTermImpl(left.getString() + right.getString())
    );
}

private void executeToStringAction(Action act, Unifier result) {
    Term value = act.getTerm(0);
    VarTerm target = (VarTerm) act.getTerm(1);

    result.unifies(target, new StringTermImpl(value.toString()));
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
        if (variable.isGround()) {
            return printableGroundValue(variable.getValue());
        }
    }

    if (term instanceof StringTerm) {
        return ((StringTerm) term).getString();
    }

    return term.toString();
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
        logInformationalAction(logLevel, message);
    }

    if (logLevel == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (logLevel == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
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

private void checkProtocolCompliance(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMessageProtocol(agName, (SendAction) act, monitorable);
    } else {
        checkEventProtocol(agName, act, monitorable);
    }
}

private void checkMessageProtocol(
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

private void checkEventProtocol(
        String agName,
        Action act,
        Monitorable monitorable) {
    String monitorEvent = "event(" + agName + ", " + act.toString() + ")";

    if (monitorEvent.equals(lastEvent)) {
        return;
    }

    lastEvent = monitorEvent;

    if (!monitor.check(monitorEvent)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}