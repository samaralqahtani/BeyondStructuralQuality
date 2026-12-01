public Set<Message> generateMessages() {
    Set<Message> messages = new HashSet<>();
    processPendingMessages(messages);
    handleVehicleStatus(messages);
    handleRequests(messages);
    AJPFLogger.info(logname, this.toString());
    return messages;
}

private void processPendingMessages(Set<Message> messages) {
    exec_pending_messages.forEach(m -> {
        messages.add(m);
        AJPFLogger.fine(logname, "Sent Message: " + m);
    });
    exec_pending_messages.clear();
}

private void handleVehicleStatus(Set<Message> messages) {
    if (shouldHandleVehicleStatus()) {
        boolean result = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, result ? "At Sumburgh or Landed True" : "At Sumburgh or Landed False");

        if (vehicleStatus.equals("cruise") && result && !at_sumburgh) {
            at_sumburgh = true;
            addMessage(messages, "veh", "location", "sumburgh");
        } else if (vehicleStatus.equals("approach") && result && !landed) {
            landed = true;
            addMessage(messages, "veh", "landed", "sumburgh");
        }
    }
    detectAndAvoidSensor(messages);
}

private boolean shouldHandleVehicleStatus() {
    return (vehicleStatus.equals("cruise") && !at_sumburgh) || (vehicleStatus.equals("approach") && !landed);
}

private void handleRequests(Set<Message> messages) {
    handleSimpleRequests(messages);
    handleATCRequest(messages);
    handleRouteRequests(messages);
    handleFlightPhaseUpdate(messages);
}

private void handleSimpleRequests(Set<Message> messages) {
    processRequest(requesting_flight_phase, () -> {
        addMessage(messages, "veh", "status", vehicleStatus);
        requesting_flight_phase = false;
    });

    processRequest(requesting_fuel, () -> {
        addMessage(messages, "fuel", "level", "200");
        requesting_fuel = false;
    });

    processRequest(requesting_position, () -> {
        addMessage(messages, "position", "52", "0", "1");
        requesting_position = false;
    });

    processRequest(requesting_emergency_avoid, () -> {
        addMessage(messages, "enacting", "emergencyAvoid");
        requesting_emergency_avoid = false;
    });

    processRequest(!requesting_enact_route.getFunctor().equals("none"), () -> {
        addMessage(messages, "enactRoute", requesting_enact_route.getTerm(0).toString(), requesting_enact_route.getTerm(1).toString());
        requesting_enact_route = none_pred;
    });

    processRequest(requesting_approach, () -> {
        addMessage(messages, "appr", "0", "240", "100", "80");
        requesting_approach = false;
    });

    processRequest(!requesting_enact_approach.getFunctor().equals("none"), () -> {
        addMessage(messages, "enactAppr", requesting_enact_approach.getTerm(0).toString());
        requesting_enact_approach = none_pred;
    });
}

private void handleATCRequest(Set<Message> messages) {
    if (!atc.isEmpty()) {
        boolean answer = random_bool_generator.nextBoolean();
        if (answer) {
            boolean choice = random_bool_generator.nextBoolean();
            Predicate predFromLine = new Predicate("atc");
            if (choice) {
                handleATCApproval(predFromLine);
            } else {
                handleATCDenial(predFromLine);
            }
            messages.add(new Message(1, "env", "exec", predFromLine));
            atc = "";
        }
    }
}

private void handleATCApproval(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceGiven").addTerm(new Literal("rwy090")));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceGiven"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceGiven"));
    }
}

private void handleATCDenial(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceDenied"));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceDenied"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceDenied"));
    }
}

private void handleRouteRequests(Set<Message> messages) {
    processRequest(requesting_taxi_route, () -> {
        addMessage(messages, "route", "taxi", "0", "5", "1", "90");
        requesting_taxi_route = false;
    });

    processRequest(requesting_route, () -> {
        addMessage(messages, "route", "cruise", "0", "200", "100", "80");
        requesting_route = false;
    });
}

private void handleFlightPhaseUpdate(Set<Message> messages) {
    if (updating_flight_phase != none_pred) {
        String phase = updating_flight_phase.getTerm(0).getFunctor();
        if (isFlightPhaseValid(phase)) {
            updateVehicleStatus(phase);
            addMessage(messages, "veh", "status", vehicleStatus);
            updating_flight_phase = none_pred;
        } else {
            updating_flight_phase = none_pred;
        }
    }
}

private boolean isFlightPhaseValid(String phase) {
    return phase.equals("taxying") || phase.equals("lineup") || phase.equals("takeOff");
}

private void updateVehicleStatus(String phase) {
    if (phase.equals("taxying")) {
        setVehicleStatus(!at_sumburgh ? "holding" : "waitingAtRamp");
    } else if (phase.equals("lineup")) {
        setVehicleStatus("linedup");
    } else if (phase.equals("takeOff")) {
        setVehicleStatus("cruise");
    }
}

private void addMessage(Set<Message> messages, String predicate, String... terms) {
    Predicate s = new Predicate(predicate);
    for (String term : terms) {
        s.addTerm(new Literal(term));
    }
    messages.add(new Message(1, "env", "exec", s));
}

private void processRequest(boolean condition, Runnable action) {
    if (condition && random_bool_generator.nextBoolean()) {
        action.run();
    }
}