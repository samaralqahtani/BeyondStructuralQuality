public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    updateLastAction(agName, act);

    Unifier result = new Unifier();

    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    }

    executeBuiltInAction(agName, act, result);
    logCompletedAction(agName, act);
    checkMonitor(agName, act);

    return result;
}

private void updateLastAction(String agName, Action act) {
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
}

private void executeBuiltInAction(String agName, Action act, Unifier result) {
    switch (act.getFunctor()) {
        case "sum":
            unifyArithmeticResult(act, result, ArithmeticOperation.ADD);
            break;
        case "minus":
            unifyArithmeticResult(act, result, ArithmeticOperation.SUBTRACT);
            break;
        case "div":
            unifyArithmeticResult(act, result, ArithmeticOperation.DIVIDE);
            break;
        case "times":
            unifyArithmeticResult(act, result, ArithmeticOperation.MULTIPLY);
            break;
        case "append":
            appendStrings(act, result);
            break;
        case "toString":
            unifyStringRepresentation(act, result);
            break;
        case "print":
            printTerms(act);
            break;
        case "printstate":
        case "printagentstate":
            printAgentState(agName, act);
            break;
        default:
            break;
    }
}

private void unifyArithmeticResult(
        Action act,
        Unifier unifier,
        ArithmeticOperation operation) {
    NumberTerm left = (NumberTerm) act.getTerm(0);
    NumberTerm right = (NumberTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    double value = operation.apply(left.solve(), right.solve());
    unifier.unifies(result, new NumberTermImpl(value));
}

private void appendStrings(Action act, Unifier unifier) {
    StringTerm left = (StringTerm) act.getTerm(0);
    StringTerm right = (StringTerm) act.getTerm(1);
    VarTerm result = (VarTerm) act.getTerm(2);

    unifier.unifies(
            result,
            new StringTermImpl(left.getString() + right.getString()));
}

private void unifyStringRepresentation(Action act, Unifier unifier) {
    Term value = act.getTerm(0);
    VarTerm result = (VarTerm) act.getTerm(1);

    unifier.unifies(result, new StringTermImpl(value.toString()));
}

private void printTerms(Action act) {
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
    return term instanceof StringTerm
            ? ((StringTerm) term).getString()
            : term.toString();
}

private void printAgentState(String agName, Action act) {
    System.out.println(agentmap.get(agName).toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private void logCompletedAction(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    int logLevel = act.getLogLevel();

    if (AJPFLogger.ltInfo(logname)) {
        logBelowInfoLevel(logLevel, message);
    }

    if (logLevel == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (logLevel == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    }
}

private void logBelowInfoLevel(int logLevel, String message) {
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

private void checkMonitor(String agName, Action act) {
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