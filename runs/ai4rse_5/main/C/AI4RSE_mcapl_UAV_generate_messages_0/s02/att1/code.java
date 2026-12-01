public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    sendPendingMessages(messages);
    updateArrivalStatus(messages);
    detectAndAvoidSensor(messages);

    respondToFlightPhaseRequest(messages);
    respondToFuelRequest(messages);
    respondToPositionRequest(messages);
    respondToAtcRequest(messages);
    respondToTaxiRouteRequest(messages);
    respondToRouteRequest(messages);
    respondToEmergencyAvoidRequest(messages);
    respondToEnactRouteRequest(messages);
    respondToApproachRequest(messages);
    respondToEnactApproachRequest(messages);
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

private void updateArrivalStatus(Set<Message> messages) {
    boolean cruisingToSumburgh = "cruise".equals(vehicleStatus) && !at_sumburgh;
    boolean approachingToLand = "approach".equals(vehicleStatus) && !landed;

    if (!cruisingToSumburgh && !approachingToLand) {
        return;
    }

    boolean arrived = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        arrived ? "At Sumburgh or Landed True" : "At Sumburgh or Landed False"
    );

    if (!arrived) {
        return;
    }

    if (cruisingToSumburgh) {
        at_sumburgh = true;
        messages.add(createMessage("veh", "location", "sumburgh"));
    } else {
        landed = true;
        messages.add(createMessage("veh", "landed", "sumburgh"));
    }
}

private void respondToFlightPhaseRequest(Set<Message> messages) {
    if (!requesting_flight_phase) {
        return;
    }

    AJPFLogger.info(logname, "Flight Phase Returned");
    messages.add(createMessage("veh", "status", vehicleStatus));
    requesting_flight_phase = false;
}

private void respondToFuelRequest(Set<Message> messages) {
    if (!requesting_fuel) {
        return;
    }

    AJPFLogger.info(logname, "Fuel Returned");
    messages.add(createMessage("fuel", "level", "200"));
    requesting_fuel = false;
}

private void respondToPositionRequest(Set<Message> messages) {
    if (!requesting_position) {
        return;
    }

    AJPFLogger.info(logname, "Position Returned");
    messages.add(createMessage("position", "52", "0", "1"));
    requesting_position = false;
}

private void respondToAtcRequest(Set<Message> messages) {
    if (atc.isEmpty() || !random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");
    boolean clearanceGranted = random_bool_generator.nextBoolean();
    Predicate response = clearanceGranted
        ? createAtcClearanceGranted(atc)
        : createAtcClearanceDenied(atc);

    messages.add(createMessage(response));
    atc = "";
}

private Predicate createAtcClearanceGranted(String request) {
    Predicate response = new Predicate("atc");

    switch (request) {
        case "requestTaxiClearance":
            Predicate taxiClearance = new Literal("taxiClearanceGiven");
            taxiClearance.addTerm(new Literal("rwy090"));
            response.addTerm(taxiClearance);
            break;
        case "requestLineUpClearance":
            response.addTerm(new Literal("lineUpClearanceGiven"));
            break;
        default:
            response.addTerm(new Literal("takeOffClearanceGiven"));
            break;
    }

    return response;
}

private Predicate createAtcClearanceDenied(String request) {
    Predicate response = new Predicate("atc");

    switch (request) {
        case "requestTaxiClearance":
            response.addTerm(new Literal("taxiClearanceDenied"));
            break;
        case "requestLineUpClearance":
            response.addTerm(new Literal("lineUpClearanceDenied"));
            break;
        default:
            response.addTerm(new Literal("takeOffClearanceDenied"));
            break;
    }

    return response;
}

private void respondToTaxiRouteRequest(Set<Message> messages) {
    if (!requesting_taxi_route || !random_bool_generator.nextBoolean()) {
        return;
    }

    messages.add(createMessage("route", "taxi", "0", "5", "1", "90"));
    requesting_taxi_route = false;
}

private void respondToRouteRequest(Set<Message> messages) {
    if (!requesting_route || !random_bool_generator.nextBoolean()) {
        return;
    }

    messages.add(createMessage("route", "cruise", "0", "200", "100", "80"));
    requesting_route = false;
}

private void respondToEmergencyAvoidRequest(Set<Message> messages) {
    if (!requesting_emergency_avoid || !random_bool_generator.nextBoolean()) {
        return;
    }

    messages.add(createMessage("enacting", "emergencyAvoid"));
    requesting_emergency_avoid = false;
}

private void respondToEnactRouteRequest(Set<Message> messages) {
    if ("none".equals(requesting_enact_route.getFunctor())) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));
    messages.add(createMessage(response));

    requesting_enact_route = none_pred;
}

private void respondToApproachRequest(Set<Message> messages) {
    if (!requesting_approach || !random_bool_generator.nextBoolean()) {
        return;
    }

    messages.add(createMessage("appr", "0", "240", "100", "80"));
    requesting_approach = false;
}

private void respondToEnactApproachRequest(Set<Message> messages) {
    if ("none".equals(requesting_enact_approach.getFunctor())) {
        return;
    }

    messages.add(createMessage(
        "enactAppr",
        requesting_enact_approach.getTerm(0).toString()
    ));
    requesting_enact_approach = none_pred;
}

private void updateFlightPhase(Set<Message> messages) {
    if (updating_flight_phase == none_pred) {
        return;
    }

    String phase = updating_flight_phase.getTerm(0).getFunctor();
    if (!isDeparturePhase(phase)) {
        updating_flight_phase = none_pred;
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    applyFlightPhase(phase);
    messages.add(createMessage("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private boolean isDeparturePhase(String phase) {
    return "taxying".equals(phase)
        || "lineup".equals(phase)
        || "takeOff".equals(phase);
}

private void applyFlightPhase(String phase) {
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
        default:
            break;
    }
}

private Message createMessage(String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    return createMessage(predicate);
}

private Message createMessage(Predicate predicate) {
    return new Message(1, "env", "exec", predicate);
}