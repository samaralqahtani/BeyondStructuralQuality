public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    sendPendingMessages(messages);
    updateLocationOrLanding(messages);
    detectAndAvoidSensor(messages);

    returnFlightPhase(messages);
    returnFuelLevel(messages);
    returnPosition(messages);
    processAtcRequest(messages);
    returnTaxiRoute(messages);
    returnCruiseRoute(messages);
    returnEmergencyAvoidance(messages);
    enactRequestedRoute(messages);
    returnApproach(messages);
    enactRequestedApproach(messages);
    updateFlightPhase(messages);

    AJPFLogger.info(logname, toString());
    return messages;
}

private void sendPendingMessages(Set<Message> messages) {
    for (Message message : exec_pending_messages) {
        messages.add(message);
        AJPFLogger.fine(logname, "Sent Message: " + message);
    }
    exec_pending_messages.clear();
}

private void updateLocationOrLanding(Set<Message> messages) {
    boolean cruisingToSumburgh = "cruise".equals(vehicleStatus) && !at_sumburgh;
    boolean approachingToLand = "approach".equals(vehicleStatus) && !landed;

    if (!cruisingToSumburgh && !approachingToLand) {
        return;
    }

    boolean reachedDestination = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        "At Sumburgh or Landed " + (reachedDestination ? "True" : "False")
    );

    if (!reachedDestination) {
        return;
    }

    if (cruisingToSumburgh) {
        at_sumburgh = true;
        addMessage(messages, predicate("veh", "location", "sumburgh"));
    } else {
        landed = true;
        addMessage(messages, predicate("veh", "landed", "sumburgh"));
    }
}

private void returnFlightPhase(Set<Message> messages) {
    if (!requesting_flight_phase) {
        return;
    }

    AJPFLogger.info(logname, "Flight Phase Returned");
    addMessage(messages, predicate("veh", "status", vehicleStatus));
    requesting_flight_phase = false;
}

private void returnFuelLevel(Set<Message> messages) {
    if (!requesting_fuel) {
        return;
    }

    AJPFLogger.info(logname, "Fuel Returned");
    addMessage(messages, predicate("fuel", "level", "200"));
    requesting_fuel = false;
}

private void returnPosition(Set<Message> messages) {
    if (!requesting_position) {
        return;
    }

    AJPFLogger.info(logname, "Position Returned");
    addMessage(messages, predicate("position", "52", "0", "1"));
    requesting_position = false;
}

private void processAtcRequest(Set<Message> messages) {
    if (atc == null || atc.isEmpty() || !random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean clearanceGranted = random_bool_generator.nextBoolean();
    Predicate response = new Predicate("atc");
    response.addTerm(createAtcResponse(clearanceGranted));

    addMessage(messages, response);
    atc = "";
}

private Predicate createAtcResponse(boolean clearanceGranted) {
    if ("requestTaxiClearance".equals(atc)) {
        Predicate response = new Literal(
            clearanceGranted ? "taxiClearanceGiven" : "taxiClearanceDenied"
        );
        if (clearanceGranted) {
            response.addTerm(new Literal("rwy090"));
        }
        return response;
    }

    if ("requestLineUpClearance".equals(atc)) {
        return new Literal(
            clearanceGranted ? "lineUpClearanceGiven" : "lineUpClearanceDenied"
        );
    }

    return new Literal(
        clearanceGranted ? "takeOffClearanceGiven" : "takeOffClearanceDenied"
    );
}

private void returnTaxiRoute(Set<Message> messages) {
    if (!requesting_taxi_route || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(messages, predicate("route", "taxi", "0", "5", "1", "90"));
    requesting_taxi_route = false;
}

private void returnCruiseRoute(Set<Message> messages) {
    if (!requesting_route || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(messages, predicate("route", "cruise", "0", "200", "100", "80"));
    requesting_route = false;
}

private void returnEmergencyAvoidance(Set<Message> messages) {
    if (!requesting_emergency_avoid || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(messages, predicate("enacting", "emergencyAvoid"));
    requesting_emergency_avoid = false;
}

private void enactRequestedRoute(Set<Message> messages) {
    if (!isPending(requesting_enact_route)) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));

    addMessage(messages, response);
    requesting_enact_route = none_pred;
}

private void returnApproach(Set<Message> messages) {
    if (!requesting_approach || !random_bool_generator.nextBoolean()) {
        return;
    }

    addMessage(messages, predicate("appr", "0", "240", "100", "80"));
    requesting_approach = false;
}

private void enactRequestedApproach(Set<Message> messages) {
    if (!isPending(requesting_enact_approach)) {
        return;
    }

    addMessage(
        messages,
        predicate(
            "enactAppr",
            requesting_enact_approach.getTerm(0).toString()
        )
    );
    requesting_enact_approach = none_pred;
}

private void updateFlightPhase(Set<Message> messages) {
    if (!isPending(updating_flight_phase)) {
        return;
    }

    String requestedPhase = updating_flight_phase.getTerm(0).getFunctor();
    if (!isDeparturePhase(requestedPhase)) {
        updating_flight_phase = none_pred;
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    applyFlightPhase(requestedPhase);
    addMessage(messages, predicate("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private boolean isDeparturePhase(String phase) {
    return "taxying".equals(phase)
        || "lineup".equals(phase)
        || "takeOff".equals(phase);
}

private void applyFlightPhase(String phase) {
    if ("taxying".equals(phase)) {
        setVehicleStatus(at_sumburgh ? "waitingAtRamp" : "holding");
    } else if ("lineup".equals(phase)) {
        setVehicleStatus("linedup");
    } else if ("takeOff".equals(phase)) {
        setVehicleStatus("cruise");
    }
}

private boolean isPending(Predicate request) {
    return request != null && !"none".equals(request.getFunctor());
}

private Predicate predicate(String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    return predicate;
}

private void addMessage(Set<Message> messages, Predicate content) {
    messages.add(new Message(1, "env", "exec", content));
}