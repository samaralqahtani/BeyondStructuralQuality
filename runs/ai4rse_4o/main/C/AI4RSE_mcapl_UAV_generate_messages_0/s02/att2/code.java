public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();
    processPendingMessages(messages);
    handleVehicleStatus(messages);
    detectAndAvoidSensor(messages);
    handleRequests(messages);
    handleATC(messages);
    handleFlightPhaseUpdate(messages);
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

private void handleRequests(Set<Message> messages) {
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

    processRequest(requesting_taxi_route, () -> {
        addRouteMessage(messages, "taxi", "0", "5", "1", "90");
        requesting_taxi_route = false;
    });

    processRequest(requesting_route, () -> {
        addRouteMessage(messages, "cruise", "0", "200", "100", "80");
        requesting_route = false;
    });

    processRequest(requesting_emergency_avoid, () -> {
        addMessage(messages, "enacting", "emergencyAvoid");
        requesting_emergency_avoid = false;
    });

    if (!requesting_enact_route.getFunctor().equals("none")) {
        addEnactRouteMessage(messages, requesting_enact_route);
        requesting_enact_route = none_pred;
    }

    processRequest(requesting_approach, () -> {
        addRouteMessage(messages, "appr", "0", "240", "100", "80");
        requesting_approach = false;
    });

    if (!requesting_enact_approach.getFunctor().equals("none")) {
        addMessage(messages, "enactAppr", requesting_enact_approach.getTerm(0).toString());
        requesting_enact_approach = none_pred;
    }
}

private void processRequest(boolean condition, Runnable action) {
    if (condition) {
        action.run();
    }
}

private void handleATC(Set<Message> messages) {
    if (!atc.isEmpty() && random_bool_generator.nextBoolean()) {
        AJPFLogger.info(logname, "ATC Replies");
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

private void handleFlightPhaseUpdate(Set<Message> messages) {
    if (updating_flight_phase != none_pred) {
        String phase = updating_flight_phase.getTerm(0).getFunctor();
        if (isFlightPhase(phase) && random_bool_generator.nextBoolean()) {
            updateVehicleStatus(phase);
            addMessage(messages, "veh", "status", vehicleStatus);
        }
        updating_flight_phase = none_pred;
    }
}

private void addMessage(Set<Message> messages, String predicate, String... terms) {
    Predicate s = new Predicate(predicate);
    for (String term : terms) {
        s.addTerm(new Literal(term));
    }
    messages.add(new Message(1, "env", "exec", s));
}

private void addRouteMessage(Set<Message> messages, String type, String routeNum, String time, String fuel, String safety) {
    Predicate s = new Predicate("route");
    s.addTerm(new Literal(type));
    s.addTerm(new Literal(routeNum));
    s.addTerm(new Literal(time));
    s.addTerm(new Literal(fuel));
    s.addTerm(new Literal(safety));
    messages.add(new Message(1, "env", "exec", s));
}

private void addEnactRouteMessage(Set<Message> messages, Predicate enactRoute) {
    Predicate s = new Predicate("enactRoute");
    s.addTerm(enactRoute.getTerm(0));
    s.addTerm(enactRoute.getTerm(1));
    messages.add(new Message(1, "env", "exec", s));
}

private void addATCApproval(Predicate predFromLine) {
    switch (atc) {
        case "requestTaxiClearance":
            Predicate tcg = new Literal("taxiClearanceGiven");
            tcg.addTerm(new Literal("rwy090"));
            predFromLine.addTerm(tcg);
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

private boolean isFlightPhase(String phase) {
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