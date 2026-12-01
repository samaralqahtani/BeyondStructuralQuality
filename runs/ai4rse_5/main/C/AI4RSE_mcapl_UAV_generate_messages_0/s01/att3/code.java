public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    drainPendingMessages(messages);
    reportArrivalOrLanding(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = completeGuaranteedRequest(
            requesting_flight_phase,
            messages,
            "Flight Phase Returned",
            createPredicate("veh", "status", vehicleStatus));

    requesting_fuel = completeGuaranteedRequest(
            requesting_fuel,
            messages,
            "Fuel Returned",
            createPredicate("fuel", "level", "200"));

    requesting_position = completeGuaranteedRequest(
            requesting_position,
            messages,
            "Position Returned",
            createPredicate("position", "52", "0", "1"));

    processAtcRequest(messages);

    requesting_taxi_route = completeRandomRequest(
            requesting_taxi_route,
            messages,
            createPredicate("route", "taxi", "0", "5", "1", "90"));

    requesting_route = completeRandomRequest(
            requesting_route,
            messages,
            createPredicate("route", "cruise", "0", "200", "100", "80"));

    requesting_emergency_avoid = completeRandomRequest(
            requesting_emergency_avoid,
            messages,
            createPredicate("enacting", "emergencyAvoid"));

    processRouteEnactment(messages);

    requesting_approach = completeRandomRequest(
            requesting_approach,
            messages,
            createPredicate("appr", "0", "240", "100", "80"));

    processApproachEnactment(messages);
    processFlightPhaseUpdate(messages);

    AJPFLogger.info(logname, toString());
    return messages;
}

private void drainPendingMessages(Set<Message> messages) {
    for (Message message : exec_pending_messages) {
        messages.add(message);
        AJPFLogger.fine(logname, "Sent Message: " + message);
    }
    exec_pending_messages.clear();
}

private void reportArrivalOrLanding(Set<Message> messages) {
    String event = pendingArrivalEvent();
    if (event == null) {
        return;
    }

    boolean completed = random_bool_generator.nextBoolean();
    AJPFLogger.info(
            logname,
            "At Sumburgh or Landed " + (completed ? "True" : "False"));

    if (!completed) {
        return;
    }

    if ("location".equals(event)) {
        at_sumburgh = true;
    } else {
        landed = true;
    }

    addMessage(messages, createPredicate("veh", event, "sumburgh"));
}

private String pendingArrivalEvent() {
    if ("cruise".equals(vehicleStatus) && !at_sumburgh) {
        return "location";
    }
    if ("approach".equals(vehicleStatus) && !landed) {
        return "landed";
    }
    return null;
}

private boolean completeGuaranteedRequest(
        boolean requested,
        Set<Message> messages,
        String logMessage,
        Predicate response) {
    if (!requested) {
        return false;
    }

    AJPFLogger.info(logname, logMessage);
    addMessage(messages, response);
    return false;
}

private boolean completeRandomRequest(
        boolean requested,
        Set<Message> messages,
        Predicate response) {
    if (!requested) {
        return false;
    }

    if (!random_bool_generator.nextBoolean()) {
        return true;
    }

    addMessage(messages, response);
    return false;
}

private void processAtcRequest(Set<Message> messages) {
    if (atc == null || atc.isEmpty()) {
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean granted = random_bool_generator.nextBoolean();
    Predicate response = new Predicate("atc");
    response.addTerm(createAtcDecision(atc, granted));

    addMessage(messages, response);
    atc = "";
}

private Predicate createAtcDecision(String request, boolean granted) {
    if ("requestTaxiClearance".equals(request)) {
        return createTaxiClearanceDecision(granted);
    }

    String clearance = "requestLineUpClearance".equals(request)
            ? "lineUpClearance"
            : "takeOffClearance";

    return new Literal(clearance + (granted ? "Given" : "Denied"));
}

private Predicate createTaxiClearanceDecision(boolean granted) {
    Predicate decision = new Literal(
            granted ? "taxiClearanceGiven" : "taxiClearanceDenied");

    if (granted) {
        decision.addTerm(new Literal("rwy090"));
    }

    return decision;
}

private void processRouteEnactment(Set<Message> messages) {
    if (!isPending(requesting_enact_route)) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));

    addMessage(messages, response);
    requesting_enact_route = none_pred;
}

private void processApproachEnactment(Set<Message> messages) {
    if (!isPending(requesting_enact_approach)) {
        return;
    }

    Predicate response = new Predicate("enactAppr");
    response.addTerm(new Literal(
            requesting_enact_approach.getTerm(0).toString()));

    addMessage(messages, response);
    requesting_enact_approach = none_pred;
}

private void processFlightPhaseUpdate(Set<Message> messages) {
    if (!isPending(updating_flight_phase)) {
        return;
    }

    String phase = updating_flight_phase.getTerm(0).getFunctor();
    String nextStatus = statusForPhase(phase);

    if (nextStatus == null) {
        updating_flight_phase = none_pred;
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    setVehicleStatus(nextStatus);
    addMessage(
            messages,
            createPredicate("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
}

private String statusForPhase(String phase) {
    switch (phase) {
        case "taxying":
            return at_sumburgh ? "waitingAtRamp" : "holding";
        case "lineup":
            return "linedup";
        case "takeOff":
            return "cruise";
        default:
            return null;
    }
}

private boolean isPending(Predicate request) {
    return request != null && !"none".equals(request.getFunctor());
}

private Predicate createPredicate(String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    return predicate;
}

private void addMessage(Set<Message> messages, Predicate content) {
    messages.add(new Message(1, "env", "exec", content));
}