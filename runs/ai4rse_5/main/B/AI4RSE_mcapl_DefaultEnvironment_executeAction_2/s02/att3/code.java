public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    rememberAction(agName, act);

    Unifier result = new Unifier();
    executeSendActionIfRequired(agName, act);
    executeBuiltInAction(agName, act, result);
    logCompletedAction(agName, act);
    checkProtocolCompliance(agName, act);

    return result;
}

private void rememberAction(String agName, Action act) {
    if ("print".equals(act.getFunctor())) {
        return;
    }

    lastAgent = agName;
    lastAction = act;
}

private void executeSendActionIfRequired(String agName, Action act) {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    switch (act.getFunctor()) {
        case "sum":
            executeArithmetic(act, result, 0);
            break;
        case "minus":
            executeArithmetic(act, result, 1);
            break;
        case "div":
            executeArithmetic(act, result, 2);
            break;
        case "times":
            executeArithmetic(act, result, 3);
            break;
        case "append":
            executeAppend(act, result);
            break;
        case "toString":
            executeToString(act, result);
            break;
        case "print":
            executePrint(act);
            break;
        case "printstate":
        case "printagentstate":
            executePrintState(agName, act);
            break;
        default:
            break;
    }
}

private void executeArithmetic(Action act, Unifier result, int operation) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    double value = calculate(left.solve(), right.solve(), operation);
    result.unifies(target, new NumberTermImpl(value));
}

private double calculate(double left, double right, int operation) {
    switch (operation) {
        case 0:
            return left + right;
        case 1:
            return left - right;
        case 2:
            return left / right;
        case 3:
            return left * right;
        default:
            throw new IllegalArgumentException("Unknown arithmetic operation: " + operation);
    }
}

private void executeAppend(Action act, Unifier result) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    result.unifies(
            target,
            new StringTermImpl(left.getString() + right.getString()));
}

private void executeToString(Action act, Unifier result) {
    Term value = act.getTerm(0);
    VarTerm target = (VarTerm) act.getTerm(1);

    result.unifies(target, new StringTermImpl(value.toString()));
}

private void executePrint(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(toPrintableString(term));
    }

    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String toPrintableString(Term term) {
    Term printable = resolveGroundVariable(term);
    return printable instanceof StringTerm
            ? ((StringTerm) printable).getString()
            : printable.toString();
}

private Term resolveGroundVariable(Term term) {
    if (term instanceof VarTerm && term.isGround()) {
        return ((VarTerm) term).getValue();
    }

    return term;
}

private void executePrintState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    int level = act.getLogLevel();

    if (isInformationalLogLevel(level)) {
        logInformationalAction(level, message);
        return;
    }

    logWarningOrSevereAction(level, message);
}

private boolean isInformationalLogLevel(int level) {
    return level == AJPFLogger.INFO
            || level == AJPFLogger.FINE
            || level == AJPFLogger.FINER
            || level == AJPFLogger.FINEST;
}

private void logInformationalAction(int level, String message) {
    if (!AJPFLogger.ltInfo(logname)) {
        return;
    }

    switch (level) {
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

private void logWarningOrSevereAction(int level, String message) {
    if (level == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (level == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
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
    String event = createMessageEvent(agName, message);

    if (!monitor.check(event)) {
        monitorable.manageProtocolViolation();
    }
}

private String createMessageEvent(String agName, Message message) {
    return "msg("
            + message.getIlForce()
            + ", "
            + agName
            + ", "
            + message.getReceiver()
            + ", "
            + message.getPropCont()
            + ")";
}

private void checkEventProtocol(
        String agName,
        Action act,
        Monitorable monitorable) {
    String event = "event(" + agName + ", " + act + ")";

    if (event.equals(lastEvent)) {
        return;
    }

    lastEvent = event;

    if (!monitor.check(event)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}