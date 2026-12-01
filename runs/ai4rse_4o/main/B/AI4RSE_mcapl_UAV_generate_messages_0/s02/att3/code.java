public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();
    processPendingMessages(messages);
    handleVehicleStatus(messages);
    detectAndAvoidSensor(messages);
    processRequests(messages);
    processATC(messages);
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
    processSimpleRequest(messages, requesting_flight_phase, "veh", "status", vehicleStatus, () -> requesting_flight_phase = false);
    processSimpleRequest(messages, requesting_fuel, "fuel", "level", "200", () -> requesting_fuel = false);
    processSimpleRequest(messages, requesting_position, "position", "52", "0", "1", () -> requesting_position = false);
    processRouteRequest(messages, requesting_taxi_route, "taxi", "0", "5", "1", "90", () -> requesting_taxi_route = false);
    processRouteRequest(messages, requesting_route, "cruise", "0", "200", "100", "80", () -> requesting_route = false);
    processSimpleRequest(messages, requesting_emergency_avoid, "enacting", "emergencyAvoid", () -> requesting_emergency_avoid = false);
    processEnactRoute(messages);
    processRouteRequest(messages, requesting_approach, "appr", "0", "240", "100", "80", () -> requesting_approach = false);
    processEnactApproach(messages);
}

private void processSimpleRequest(Set<Message> messages, boolean condition, String predicate, String... terms) {
    processSimpleRequest(messages, condition, predicate, () -> {}, terms);
}

private void processSimpleRequest(Set<Message> messages, boolean condition, String predicate, Runnable postAction, String... terms) {
    if (condition) {
        boolean message = true; // Placeholder for random_bool_generator.nextBoolean();
        if (message) {
            AJPFLogger.info(logname, predicate + " Returned");
            addMessage(messages, predicate, terms);
            postAction.run();
        }
    }
}

private void processRouteRequest(Set<Message> messages, boolean condition, String routeType, String... terms) {
    if (condition) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            addMessage(messages, "route", routeType, terms);
        }
    }
}

private void processEnactRoute(Set<Message> messages) {
    if (!requesting_enact_route.getFunctor().equals("none")) {
        boolean message = true; // Placeholder for random_bool_generator.nextBoolean();
        if (message) {
            addMessage(messages, "enactRoute", requesting_enact_route.getTerm(0).toString(), requesting_enact_route.getTerm(1).toString());
            requesting_enact_route = none_pred;
        }
    }
}

private void processEnactApproach(Set<Message> messages) {
    if (!requesting_enact_approach.getFunctor().equals("none")) {
        boolean message = true; // Placeholder for random_bool_generator.nextBoolean();
        if (message) {
            addMessage(messages, "enactAppr", requesting_enact_approach.getTerm(0).toString());
            requesting_enact_approach = none_pred;
        }
    }
}

private void processATC(Set<Message> messages) {
    if (!atc.isEmpty()) {
        boolean answer = random_bool_generator.nextBoolean();
        if (answer) {
            AJPFLogger.info(logname, "ATC Replies");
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

private void handleATCDenial(Predicate predFromLine) {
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
        if (isFlightPhaseValid(phase)) {
            boolean message = random_bool_generator.nextBoolean();
            if (message) {
                updateVehicleStatus(phase);
                addMessage(messages, "veh", "status", vehicleStatus);
                updating_flight_phase = none_pred;
            }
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

private void addMessage(Set<Message> messages, String predicate, String... terms) {
    Predicate s = new Predicate(predicate);
    for (String term : terms) {
        s.addTerm(new Literal(term));
    }
    messages.add(new Message(1, "env", "exec", s));
}