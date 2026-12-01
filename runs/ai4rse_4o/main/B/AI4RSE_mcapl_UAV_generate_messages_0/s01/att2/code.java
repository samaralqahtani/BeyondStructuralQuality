public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();
    processPendingMessages(messages);
    handleVehicleStatus(messages);
    detectAndAvoidSensor(messages);
    processRequests(messages);
    processATCResponse(messages);
    processFlightPhaseUpdate(messages);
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
}

private boolean shouldHandleVehicleStatus() {
    return (vehicleStatus.equals("cruise") && !at_sumburgh) || (vehicleStatus.equals("approach") && !landed);
}

private void processRequests(Set<Message> messages) {
    processSimpleRequest(messages, requesting_flight_phase, () -> {
        addMessage(messages, "veh", "status", vehicleStatus);
        requesting_flight_phase = false;
    });

    processSimpleRequest(messages, requesting_fuel, () -> {
        addMessage(messages, "fuel", "level", "200");
        requesting_fuel = false;
    });

    processSimpleRequest(messages, requesting_position, () -> {
        addMessage(messages, "position", "52", "0", "1");
        requesting_position = false;
    });

    processSimpleRequest(messages, requesting_taxi_route, () -> {
        addRouteMessage(messages, "taxi", "0", "5", "1", "90");
        requesting_taxi_route = false;
    });

    processSimpleRequest(messages, requesting_route, () -> {
        addRouteMessage(messages, "cruise", "0", "200", "100", "80");
        requesting_route = false;
    });

    processSimpleRequest(messages, requesting_emergency_avoid, () -> {
        addMessage(messages, "enacting", "emergencyAvoid");
        requesting_emergency_avoid = false;
    });

    processComplexRequest(messages, requesting_enact_route, "enactRoute", () -> requesting_enact_route = none_pred);

    processSimpleRequest(messages, requesting_approach, () -> {
        addRouteMessage(messages, "appr", "0", "240", "100", "80");
        requesting_approach = false;
    });

    processComplexRequest(messages, requesting_enact_approach, "enactAppr", () -> requesting_enact_approach = none_pred);
}

private void processSimpleRequest(Set<Message> messages, boolean condition, Runnable action) {
    if (condition) {
        action.run();
    }
}

private void processComplexRequest(Set<Message> messages, Predicate request, String functor, Runnable action) {
    if (!request.getFunctor().equals("none")) {
        addMessage(messages, functor, request.getTerm(0).toString(), request.getTerm(1).toString());
        action.run();
    }
}

private void processATCResponse(Set<Message> messages) {
    if (!atc.isEmpty() && random_bool_generator.nextBoolean()) {
        Predicate predFromLine = new Predicate("atc");
        if (random_bool_generator.nextBoolean()) {
            addATCApproval(predFromLine);
        } else {
            addATCDenial(predFromLine);
        }
        messages.add(new Message(1, "env", "exec", predFromLine));
        atc = "";
    }
}

private void addATCApproval(Predicate predFromLine) {
    switch (atc) {
        case "requestTaxiClearance":
            predFromLine.addTerm(new Literal("taxiClearanceGiven").addTerm(new Literal("rwy090")));
            break;
        case "requestLineUpClearance":
            predFromLine.addTerm(new Literal("lineUpClearanceGiven"));
            break;
        default:
            predFromLine.addTerm(new Literal("takeOffClearanceGiven"));
            break;
    }
}

private void addATCDenial(Predicate predFromLine) {
    switch (atc) {
        case "requestTaxiClearance":
            predFromLine.addTerm(new Literal("taxiClearanceDenied"));
            break;
        case "requestLineUpClearance":
            predFromLine.addTerm(new Literal("lineUpClearanceDenied"));
            break;
        default:
            predFromLine.addTerm(new Literal("takeOffClearanceDenied"));
            break;
    }
}

private void processFlightPhaseUpdate(Set<Message> messages) {
    if (updating_flight_phase != none_pred) {
        String phase = updating_flight_phase.getTerm(0).getFunctor();
        if (isFlightPhaseValid(phase) && random_bool_generator.nextBoolean()) {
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
    switch (phase) {
        case "taxying":
            setVehicleStatus(at_sumburgh ? "waitingAtRamp" : "holding");
            break;
        case "lineup":
            setVehicleStatus("linedup");
            break;
        case "takeOff":
            setVehicleStatus("cruise");
            break;
    }
}

private void addMessage(Set<Message> messages, String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    messages.add(new Message(1, "env", "exec", predicate));
}

private void addRouteMessage(Set<Message> messages, String type, String routeNumber, String time, String fuel, String safety) {
    Predicate route = new Predicate("route");
    route.addTerm(new Literal(type));
    route.addTerm(new Literal(routeNumber));
    route.addTerm(new Literal(time));
    route.addTerm(new Literal(fuel));
    route.addTerm(new Literal(safety));
    messages.add(new Message(1, "env", "exec", route));
}