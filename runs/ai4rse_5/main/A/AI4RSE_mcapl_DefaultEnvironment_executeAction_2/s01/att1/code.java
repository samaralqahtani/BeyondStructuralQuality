public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    rememberAction(agName, act);

    Unifier unifier = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBasicAction(agName, act, unifier);
    logCompletedAction(agName, act);
    checkProtocolCompliance(agName, act);

    return unifier;
}

private void rememberAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBasicAction(String agName, Action act, Unifier unifier) {
    String functor = act.getFunctor();

    switch (functor) {
        case "sum":
            executeArithmeticAction(act, unifier, ArithmeticOperation.ADD);
            break;
        case "minus":
            executeArithmeticAction(act, unifier, ArithmeticOperation.SUBTRACT);
            break;
        case "div":
            executeArithmeticAction(act, unifier, ArithmeticOperation.DIVIDE);
            break;
        case "times":
            executeArithmeticAction(act, unifier, ArithmeticOperation.MULTIPLY);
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

private void executeArithmeticAction(
        Action act,
        Unifier unifier,
        ArithmeticOperation operation) {

    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    double value = operation.apply(left.solve(), right.solve());
    unifier.unifies(result, new NumberTermImpl(value));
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
    if (term instanceof VarTerm) {
        VarTerm variable = (VarTerm) term;
        return variable.isGround()
                ? toPrintableString(variable.getValue())
                : variable.toString();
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
        logAtDetailedLevel(logLevel, message);
    }

    logAtWarningLevel(logLevel, message);
}

private void logAtDetailedLevel(int logLevel, String message) {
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
    String monitoredMessage = "msg("
            + message.getIlForce() + ", "
            + agName + ", "
            + message.getReceiver() + ", "
            + message.getPropCont() + ")";

    if (!monitor.check(monitoredMessage)) {
        monitorable.manageProtocolViolation();
    }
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

private enum ArithmeticOperation {
    ADD {
        @Override
        double apply(double left, double right) {
            return left + right;
        }
    },
    SUBTRACT {
        @Override
        double apply(double left, double right) {
            return left - right;
        }
    },
    DIVIDE {
        @Override
        double apply(double left, double right) {
            return left / right;
        }
    },
    MULTIPLY {
        @Override
        double apply(double left, double right) {
            return left * right;
        }
    };

    abstract double apply(double left, double right);
}