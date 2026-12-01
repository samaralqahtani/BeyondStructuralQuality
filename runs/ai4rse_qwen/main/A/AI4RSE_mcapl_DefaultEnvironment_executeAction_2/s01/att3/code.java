public Unifier executeAction(String agName, Action act) throws AILexception {
    decidetostop(agName, act);
    
    if (!"print".equals(act.getFunctor())) {
        lastAgent = agName;
        lastAction = act;
    }
    
    Unifier u = new Unifier();

    // Handle action execution
    executeBasicActions(agName, act, u);
    
    // Handle logging
    handleLogging(agName, act);
    
    // Handle monitoring
    handleMonitoring(agName, act);

    return u;
}

private void executeBasicActions(String agName, Action act, Unifier u) throws AILexception {
    if (act instanceof SendAction) {
        executeSendAction(agName, (SendAction) act);
    } else if (isArithmeticOperation(act)) {
        executeArithmeticOperation(act, u);
    } else {
        executeOtherOperations(act, u);
    }
}

private boolean isArithmeticOperation(Action act) {
    String functor = act.getFunctor();
    return "sum".equals(functor) || "minus".equals(functor) || 
           "div".equals(functor) || "times".equals(functor);
}

private void executeArithmeticOperation(Action act, Unifier u) {
    NumberTerm x = (NumberTerm) act.getTerm(0);
    NumberTerm y = (NumberTerm) act.getTerm(1);
    VarTerm resultVar = (VarTerm) act.getTerm(2);
    
    double result = calculateArithmeticResult(act, x, y);
    u.unifies(resultVar, new NumberTermImpl(result));
}

private double calculateArithmeticResult(Action act, NumberTerm x, NumberTerm y) {
    switch (act.getFunctor()) {
        case "sum":    return x.solve() + y.solve();
        case "minus":  return x.solve() - y.solve();
        case "div":    return x.solve() / y.solve();
        case "times":  return x.solve() * y.solve();
        default:       return 0;
    }
}

private void executeOtherOperations(Action act, Unifier u) {
    String functor = act.getFunctor();
    
    if ("append".equals(functor)) {
        executeAppendOperation(act, u);
    } else if ("toString".equals(functor)) {
        executeToStringOperation(act, u);
    } else if ("print".equals(functor)) {
        executePrintOperation(act);
    } else if ("printstate".equals(functor) || "printagentstate".equals(functor)) {
        System.out.println(agentmap.get(agName).toString());
        act.setLogLevel(AJPFLogger.FINER);
    }
}

private void executeAppendOperation(Action act, Unifier u) {
    StringTerm x = (StringTerm) act.getTerm(0);
    StringTerm y = (StringTerm) act.getTerm(1);
    String append = x.getString() + y.getString();
    VarTerm result = (VarTerm) act.getTerm(2);
    u.unifies(result, new StringTermImpl(append));
}

private void executeToStringOperation(Action act, Unifier u) {
    Term x = act.getTerm(0);
    String s = x.toString();
    VarTerm result = (VarTerm) act.getTerm(1);
    u.unifies(result, new StringTermImpl(s));
}

private void executePrintOperation(Action act) {
    StringBuilder sb = new StringBuilder();
    
    for (Term t : act.getTerms()) {
        sb.append(formatTermForPrinting(t));
    }
    
    System.out.println(sb.toString());
    act.setLogLevel(AJPFLogger.FINER);
}

private String formatTermForPrinting(Term t) {
    if (t instanceof VarTerm) {
        return formatVarTerm((VarTerm) t);
    } else if (t instanceof StringTerm) {
        return ((StringTerm) t).getString();
    } else {
        return t.toString();
    }
}

private String formatVarTerm(VarTerm varTerm) {
    if (varTerm.isGround()) {
        Term tg = varTerm.getValue();
        if (tg instanceof StringTerm) {
            return ((StringTerm) tg).getString();
        } else {
            return tg.toString();
        }
    } else {
        return varTerm.toString();
    }
}

private void handleLogging(String agName, Action act) {
    if (AJPFLogger.ltInfo(logname)) {
        logActionByLevel(agName, act);
    }
}

private void logActionByLevel(String agName, Action act) {
    String message = agName + " done " + printAction(act);
    int logLevel = act.getLogLevel();
    
    if (logLevel == AJPFLogger.SEVERE) {
        AJPFLogger.severe(logname, message);
    } else if (logLevel == AJPFLogger.WARNING) {
        AJPFLogger.warning(logname, message);
    } else if (logLevel == AJPFLogger.INFO) {
        AJPFLogger.info(logname, message);
    } else if (logLevel == AJPFLogger.FINE) {
        AJPFLogger.fine(logname, message);
    } else if (logLevel == AJPFLogger.FINER) {
        AJPFLogger.finer(logname, message);
    } else if (logLevel == AJPFLogger.FINEST) {
        AJPFLogger.finest(logname, message);
    }
}

private void handleMonitoring(String agName, Action act) {
    if (!(this instanceof Monitorable) || !consistent) {
        return;
    }
    
    Monitorable monMe = (Monitorable) this;
    
    if (act instanceof SendAction) {
        handleSendActionMonitoring((SendAction) act, agName, monMe);
    } else {
        handleGenericActionMonitoring(agName, act, monMe);
    }
}

private void handleSendActionMonitoring(SendAction sendAction, String agName, Monitorable monMe) {
    Message m = sendAction.getMessage(agName);
    String checkString = "msg(" + m.getIlForce() + ", " + agName + ", " + 
                        m.getReceiver() + ", " + m.getPropCont() + ")";
    
    if (!monitor.check(checkString)) {
        monMe.manageProtocolViolation();
    }
}

private void handleGenericActionMonitoring(String agName, Action act, Monitorable monMe) {
    String eventString = "event(" + agName + ", " + act.toString() + ")";
    
    if (!eventString.equals(lastEvent)) {
        lastEvent = eventString;
        if (!monitor.check(eventString)) {
            consistent = false;
            monMe.manageProtocolViolation();
        }
    }
}