public Set<Message> generate_messages() {
    Set<Message> messages = drainPendingMessages();

    processVehicleProgress(messages);
    detectAndAvoidSensor(messages);

    requesting_flight_phase = respond(
        requesting_flight_phase,
        false,
        "Flight Phase Returned",
        createPredicate("veh", "status", vehicleStatus),
        messages
    );
    requesting_fuel = respond(
        requesting_fuel,
        false,
        "Fuel Returned",
        createPredicate("fuel", "level", "200"),
        messages
    );
    requesting_position = respond(
        requesting_position,
        false,
        "Position Returned",
        createPredicate("position", "52", "0", "1"),
        messages
    );

    processAtcRequest(messages);

    requesting_taxi_route = respond(
        requesting_taxi_route,
        true,
        null,
        createPredicate("route", "taxi", "0", "5", "1", "90"),
        messages
    );
    requesting_route = respond(
        requesting_route,
        true,
        null,
        createPredicate("route", "cruise", "0", "200", "100", "80"),
        messages
    );
    requesting_emergency_avoid = respond(
        requesting_emergency_avoid,
        true,
        null,
        createPredicate("enacting", "emergencyAvoid"),
        messages
    );

    processEnactRouteRequest(messages);

    requesting_approach = respond(
        requesting_approach,
        true,
        null,
        createPredicate("appr", "0", "240", "100", "80"),
        messages
    );

    processEnactApproachRequest(messages);
    processFlightPhaseUpdate(messages);

    AJPFLogger.info(logname, toString());
    return messages;
}

private Set<Message> drainPendingMessages() {
    Set<Message> messages = new HashSet<Message>(exec_pending_messages);

    for (Message message : exec_pending_messages) {
        AJPFLogger.fine(logname, "Sent Message: " + message);
    }

    exec_pending_messages.clear();
    return messages;
}

private void processVehicleProgress(Set<Message> messages) {
    int progressType = java.util.Arrays.asList("cruise", "approach")
        .indexOf(vehicleStatus);

    if (progressType < 0 || isProgressComplete(progressType)) {
        return;
    }

    boolean completed = random_bool_generator.nextBoolean();
    AJPFLogger.info(
        logname,
        "At Sumburgh or Landed " + (completed ? "True" : "False")
    );

    if (!completed) {
        return;
    }

    String event = completeVehicleProgress(progressType);
    addMessage(messages, createPredicate("veh", event, "sumburgh"));
}

private boolean isProgressComplete(int progressType) {
    return progressType == 0 ? at_sumburgh : landed;
}

private String completeVehicleProgress(int progressType) {
    if (progressType == 0) {
        at_sumburgh = true;
        return "location";
    }

    landed = true;
    return "landed";
}

private boolean respond(
    boolean pending,
    boolean randomResponse,
    String logMessage,
    Predicate response,
    Set<Message> messages
) {
    if (!pending) {
        return false;
    }

    if (randomResponse && !random_bool_generator.nextBoolean()) {
        return true;
    }

    if (logMessage != null) {
        AJPFLogger.info(logname, logMessage);
    }

    addMessage(messages, response);
    return false;
}

private void processAtcRequest(Set<Message> messages) {
    if (atc.isEmpty()) {
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    AJPFLogger.info(logname, "ATC Replies");

    boolean clearanceGiven = random_bool_generator.nextBoolean();
    Predicate response = new Predicate("atc");
    response.addTerm(createAtcClearance(atc, clearanceGiven));

    addMessage(messages, response);
    atc = "";
}

private Predicate createAtcClearance(
    String request,
    boolean clearanceGiven
) {
    int requestType = java.util.Arrays.asList(
        "",
        "requestTaxiClearance",
        "requestLineUpClearance"
    ).indexOf(request);

    Predicate taxiGiven = new Literal("taxiClearanceGiven");
    taxiGiven.addTerm(new Literal("rwy090"));

    Predicate[][] clearances = {
        {
            new Literal("takeOffClearanceDenied"),
            new Literal("takeOffClearanceGiven")
        },
        {
            new Literal("taxiClearanceDenied"),
            taxiGiven
        },
        {
            new Literal("lineUpClearanceDenied"),
            new Literal("lineUpClearanceGiven")
        }
    };

    return clearances[Math.max(0, requestType)][clearanceGiven ? 1 : 0];
}

private void processEnactRouteRequest(Set<Message> messages) {
    if (isNone(requesting_enact_route)) {
        return;
    }

    Predicate response = new Predicate("enactRoute");
    response.addTerm(requesting_enact_route.getTerm(0));
    response.addTerm(requesting_enact_route.getTerm(1));

    addMessage(messages, response);
    requesting_enact_route = none_pred;
}

private void processEnactApproachRequest(Set<Message> messages) {
    if (isNone(requesting_enact_approach)) {
        return;
    }

    Predicate response = createPredicate(
        "enactAppr",
        requesting_enact_approach.getTerm(0).toString()
    );

    addMessage(messages, response);
    requesting_enact_approach = none_pred;
}

private void processFlightPhaseUpdate(Set<Message> messages) {
    if (isNone(updating_flight_phase)) {
        return;
    }

    String phase = updating_flight_phase.getTerm(0).getFunctor();
    int phaseType = java.util.Arrays.asList(
        "taxying",
        "lineup",
        "takeOff"
    ).indexOf(phase);

    if (phaseType < 0) {
        updating_flight_phase = none_pred;
        return;
    }

    if (!random_bool_generator.nextBoolean()) {
        return;
    }

    String[] statuses = {
        at_sumburgh ? "waitingAtRamp" : "holding",
        "linedup",
        "cruise"
    };

    setVehicleStatus(statuses[phaseType]);
    addMessage(
        messages,
        createPredicate("veh", "status", vehicleStatus)
    );
    updating_flight_phase = none_pred;
}

private boolean isNone(Predicate predicate) {
    return "none".equals(predicate.getFunctor());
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