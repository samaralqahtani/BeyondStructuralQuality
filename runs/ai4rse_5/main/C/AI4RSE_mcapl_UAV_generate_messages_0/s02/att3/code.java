public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();

    drainPendingMessages(messages);
    generateArrivalMessage(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = sendImmediateRequest(
        requesting_flight_phase,
        messages,
        "Flight Phase Returned",
        "veh",
        "status",
        vehicleStatus
    );
    requesting_fuel = sendImmediateRequest(
        requesting_fuel,
        messages,
        "Fuel Returned",
        "fuel",
        "level",
        "200"
    );
    requesting_position = sendImmediateRequest(
        requesting_position,
        messages,
        "Position Returned",
        "position",
        "52",
        "0",
        "1"
    );

    generateAtcMessage(messages);

    requesting_taxi_route = sendRandomRequest(
        requesting_taxi_route,
        messages,
        "route",
        "taxi",
        "0",
        "5",
        "1",
        "90"
    );
    requesting_route = sendRandomRequest(
        requesting_route,
        messages,
        "route",
        "cruise",
        "0",
        "200",
        "100",
        "80"
    );
    requesting_emergency_avoid = sendRandomRequest(
        requesting_emergency_avoid,
        messages,
        "enacting",
        "emergencyAvoid"
    );

    requesting_enact_route = sendPredicateRequest(
        requesting_enact_route,
        messages,
        this::createEnactRouteResponse
    );

    requesting_approach = sendRandomRequest(
        requesting_approach,
        messages,
        "appr",
        "0",
        "240",
        "100",
        "80"
    );

    requesting_enact_approach = sendPredicateRequest(
        requesting_enact_approach,
        messages,
        this::createEnactApproachResponse
    );

    generateFlightPhaseUpdate(messages);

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

private void generateArrivalMessage(Set<Message> messages) {
    String event = java.util.Map.of(
        "cruise", "location",
        "approach", "landed"
    ).get(vehicleStatus);

    java.util.Map<String, Boolean> completedEvents = java.util.Map.of(
        "location", at_sumburgh,
        "landed", landed
    );

    if (event == null || Boolean.TRUE.equals(completedEvents.get(event))) {
        return;
    }

    boolean arrived = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        "At Sumburgh or Landed " + (arrived ? "True" : "False")
    );

    if (!arrived) {
        return;
    }

    java.util.Map<String, Runnable> eventActions = java.util.Map.of(
        "location", () -> at_sumburgh = true,
        "landed", () -> landed = true
    );
    eventActions.get(event).run();
    messages.add(createMessage("veh", event, "sumburgh"));
}

private boolean sendImmediateRequest(
    boolean requested,
    Set<Message> messages,
    String logMessage,
    String functor,
    String... terms
) {
    if (requested) {
        AJPFLogger.info(logname, logMessage);
        messages.add(createMessage(functor, terms));
    }
    return false;
}

private boolean sendRandomRequest(
    boolean requested,
    Set<Message> messages,
    String functor,
    String... terms
) {
    if (requested && random_bool_generator.nextBoolean()) {
        messages.add(createMessage(functor, terms));
        return false;
    }
    return requested;
}

private void generateAtcMessage(Set<Message> messages) {
    if (atc.isEmpty() || !random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean granted = random_bool_generator.nextBoolean();
    String key = atc + ":" + granted;
    String outcome = java.util.Map.of(
        Boolean.TRUE, "Given",
        Boolean.FALSE, "Denied"
    ).get(granted);

    java.util.Map<String, String[]> responses = java.util.Map.of(
        "requestTaxiClearance:true",
        new String[] {"taxiClearanceGiven", "rwy090"},
        "requestTaxiClearance:false",
        new String[] {"taxiClearanceDenied"},
        "requestLineUpClearance:true",
        new String[] {"lineUpClearanceGiven"},
        "requestLineUpClearance:false",
        new String[] {"lineUpClearanceDenied"},
        "requestTakeOffClearance:true",
        new String[] {"takeOffClearanceGiven"},
        "requestTakeOffClearance:false",
        new String[] {"takeOffClearanceDenied"}
    );

    String[] response = responses.getOrDefault(
        key,
        new String[] {"takeOffClearance" + outcome}
    );

    messages.add(createAtcMessage(response));
    atc = "";
}

private Message createAtcMessage(String[] response) {
    Predicate clearance = new Literal(response[0]);
    for (int i = 1; i < response.length; i++) {
        clearance.addTerm(new Literal(response[i]));
    }

    Predicate predicate = new Predicate("atc");
    predicate.addTerm(clearance);
    return createMessage(predicate);
}

private Predicate sendPredicateRequest(
    Predicate request,
    Set<Message> messages,
    java.util.function.Function<Predicate, Predicate> responseFactory
) {
    if ("none".equals(request.getFunctor())) {
        return request;
    }

    messages.add(createMessage(responseFactory.apply(request)));
    return none_pred;
}

private Predicate createEnactRouteResponse(Predicate request) {
    Predicate response = new Predicate("enactRoute");
    response.addTerm(request.getTerm(0));
    response.addTerm(request.getTerm(1));
    return response;
}

private Predicate createEnactApproachResponse(Predicate request) {
    Predicate response = new Predicate("enactAppr");
    response.addTerm(new Literal(request.getTerm(0).toString()));
    return response;
}

private void generateFlightPhaseUpdate(Set<Message> messages) {
    if (updating_flight_phase == none_pred) {
        return;
    }

    String phase = updating_flight_phase.getTerm(0).getFunctor();
    String status = java.util.Map.of(
        "taxying", at_sumburgh ? "waitingAtRamp" : "holding",
        "lineup", "linedup",
        "takeOff", "cruise"
    ).get(phase);

    if (status == null) {
        updating_flight_phase = none_pred;
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    setVehicleStatus(status);
    messages.add(createMessage("veh", "status", vehicleStatus));
    updating_flight_phase = none_pred;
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