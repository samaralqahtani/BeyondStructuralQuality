public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    recordLastAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, result);
    logCompletedAction(agName, act);
    checkMonitor(agName, act);

    return result;
}

private void recordLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    switch (act.getFunctor()) {
        case "sum":
            executeArithmetic(act, result, "sum");
            break;
        case "minus":
            executeArithmetic(act, result, "minus");
            break;
        case "div":
            executeArithmetic(act, result, "div");
            break;
        case "times":
            executeArithmetic(act, result, "times");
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

private void executeArithmetic(
        Action act, Unifier result, String operation) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    double value = calculate(
            left.solve(),
            right.solve(),
            operation);

    result.unifies(target, new NumberTermImpl(value));
}

private double calculate(double left, double right, String operation) {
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
            throw new IllegalArgumentException(
                    "Unsupported arithmetic operation: " + operation);
    }
}

private void executeAppend(Action act, Unifier result) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm target = (VarTerm) act.getTerm(2);

    String value = left.getString() + right.getString();
    result.unifies(target, new StringTermImpl(value));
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
    Term printable = dereferenceGroundVariable(term);

    if (printable instanceof StringTerm) {
        return ((StringTerm) printable).getString();
    }

    return printable.toString();
}

private Term dereferenceGroundVariable(Term term) {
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
    int level = act.getLogLevel();

    if (AJPFLogger.ltInfo(logname)) {
        logVerboseAction(level, agName, act);
    }

    logImportantAction(level, agName, act);
}

private void logVerboseAction(int level, String agName, Action act) {
    String message = completedActionMessage(agName, act);

    if (level == AJPFLogger.INFO) {
        AJPFLogger.info(logname, message);
    } else if (level == AJPFLogger.FINE) {
        AJPFLogger.fine(logname, message);
    } else if (level == AJPFLogger.FINER) {
        AJPFLogger.finer(logname, message);
    } else if (level == AJPFLogger.FINEST) {
        AJPFLogger.finest(logname, message);
    }
}

private void logImportantAction(int level, String agName, Action act) {
    if (level == AJPFLogger.SEVERE) {
        AJPFLogger.severe(
                logname,
                completedActionMessage(agName, act));
    } else if (level == AJPFLogger.WARNING) {
        AJPFLogger.warning(
                logname,
                completedActionMessage(agName, act));
    }
}

private String completedActionMessage(String agName, Action act) {
    return agName + " done " + printAction(act);
}

private void checkMonitor(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }

    Monitorable monitorable = (Monitorable) this;

    if (act instanceof SendAction) {
        checkMessageMonitor(
                agName,
                (SendAction) act,
                monitorable);
    } else {
        checkEventMonitor(agName, act, monitorable);
    }
}

private void checkMessageMonitor(
        String agName,
        SendAction action,
        Monitorable monitorable) {
    Message message = action.getMessage(agName);
    String monitorEvent = createMessageEvent(agName, message);

    if (!monitor.check(monitorEvent)) {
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

private void checkEventMonitor(
        String agName,
        Action act,
        Monitorable monitorable) {
    String monitorEvent = createActionEvent(agName, act);

    if (monitorEvent.equals(lastEvent)) {
        return;
    }

    lastEvent = monitorEvent;

    if (!monitor.check(monitorEvent)) {
        consistent = false;
        monitorable.manageProtocolViolation();
    }
}

private String createActionEvent(String agName, Action act) {
    return "event(" + agName + ", " + act.toString() + ")";
}