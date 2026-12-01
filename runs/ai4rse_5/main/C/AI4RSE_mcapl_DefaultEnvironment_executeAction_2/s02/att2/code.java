public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    recordLastAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, result);
    logCompletedAction(agName, act);
    checkProtocol(agName, act);

    return result;
}

private void recordLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    String functor = act.getFunctor();

    switch (functor) {
        case "sum":
            executeArithmeticAction(act, result, '+');
            break;
        case "minus":
            executeArithmeticAction(act, result, '-');
            break;
        case "div":
            executeArithmeticAction(act, result, '/');
            break;
        case "times":
            executeArithmeticAction(act, result, '*');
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

private void executeArithmeticAction(
        Action act, Unifier result, char operator) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    double value = calculate(left.solve(), right.solve(), operator);
    result.unifies(target, new NumberTermImpl(value));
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

private void executeAppendAction(Action act, Unifier result) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    result.unifies(
            target,
            new StringTermImpl(left.getString() + right.getString()));
}

private void executeToStringAction(Action act, Unifier result) {
    Term value = act.getTerm(0);
    VarTerm target = (VarTerm) act.getTerm(1);

    result.unifies(target, new StringTermImpl(value.toString()));
}

private void executePrintAction(Action act) {
    StringBuilder output = new StringBuilder();

    for (Term term : act.getTerms()) {
        output.append(getPrintableValue(term));
    }

    System.out.println(output.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String getPrintableValue(Term term) {
    if (term instanceof VarTerm) {
        VarTerm variable = (VarTerm) term;
        if (!variable.isGround()) {
            return variable.toString();
        }
        return getPrintableGroundValue(variable.getValue());
    }

    return getPrintableGroundValue(term);
}

private String getPrintableGroundValue(Term term) {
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
    int level = act.getLogLevel();

    if (AJPFLogger.ltInfo(logname)) {
        logInformationalAction(level, message);
    }

    logWarningAction(level, message);
}

private void logInformationalAction(int level, String message) {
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

private void logWarningAction(int level, String message) {
    if (level == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (level == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void checkProtocol(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMessageProtocol(agName, (SendAction) act, monitorable);
        return;
    }

    checkEventProtocol(agName, act, monitorable);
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