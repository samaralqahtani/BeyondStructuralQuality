public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<Message>();
    
    processPendingMessages(messages);
    handleLocationUpdates(messages);
    detectAndAvoidSensor(messages);
    handleSimpleRequests(messages);
    handleATCCommunications(messages);
    handleRouteRequests(messages);
    handleEnactRequests(messages);
    handleFlightPhaseUpdates(messages);
    
    AJPFLogger.info(logname, this.toString());
    return messages;
}

private void processPendingMessages(Set<Message> messages) {
    for (Message m : exec_pending_messages) {
        messages.add(m);
        AJPFLogger.fine(logname, "Sent Message: " + m);
    }
    exec_pending_messages.clear();
}

private void handleLocationUpdates(Set<Message> messages) {
    if ((vehicleStatus.equals("cruise") && !at_sumburgh) || (vehicleStatus.equals("approach") && !landed)) {
        handleRandomLocationUpdate(messages);
    }
}

private void handleRandomLocationUpdate(Set<Message> messages) {
    boolean result = random_bool_generator.nextBoolean();
    logLocationResult(result);
    
    if (shouldUpdateLocation(result)) {
        updateLocation(messages, result);
    }
}

private void logLocationResult(boolean result) {
    if (result) {
        AJPFLogger.info(logname, "At Sumburgh or Landed True");
    } else {
        AJPFLogger.info(logname, "At Sumburgh or Landed False");
    }
}

private boolean shouldUpdateLocation(boolean result) {
    return (vehicleStatus.equals("cruise") && result && !at_sumburgh) ||
           (vehicleStatus.equals("approach") && result && !landed);
}

private void updateLocation(Set<Message> messages, boolean result) {
    if (vehicleStatus.equals("cruise") && result && !at_sumburgh) {
        at_sumburgh = true;
        messages.add(createLocationMessage("location", "sumburgh"));
    } else if (vehicleStatus.equals("approach") && result && !landed) {
        landed = true;
        messages.add(createLocationMessage("landed", "sumburgh"));
    }
}

private Message createLocationMessage(String term1, String term2) {
    Predicate s = new Predicate("veh");
    s.addTerm(new Literal(term1));
    s.addTerm(new Literal(term2));
    return new Message(1, "env", "exec", s);
}

private void handleSimpleRequests(Set<Message> messages) {
    handleFlightPhaseRequest(messages);
    handleFuelRequest(messages);
    handlePositionRequest(messages);
    handleTaxiRouteRequest(messages);
    handleEmergencyAvoidRequest(messages);
    handleApproachRequest(messages);
}

private void handleFlightPhaseRequest(Set<Message> messages) {
    if (requesting_flight_phase) {
        AJPFLogger.info(logname, "Flight Phase Returned");
        messages.add(createStatusMessage());
        requesting_flight_phase = false;
    }
}

private Message createStatusMessage() {
    Predicate s = new Predicate("veh");
    s.addTerm(new Literal("status"));
    s.addTerm(new Literal(vehicleStatus));
    return new Message(1, "env", "exec", s);
}

private void handleFuelRequest(Set<Message> messages) {
    if (requesting_fuel) {
        AJPFLogger.info(logname, "Fuel Returned");
        messages.add(createFuelMessage());
        requesting_fuel = false;
    }
}

private Message createFuelMessage() {
    Predicate s = new Predicate("fuel");
    s.addTerm(new Literal("level"));
    s.addTerm(new Literal("200"));
    return new Message(1, "env", "exec", s);
}

private void handlePositionRequest(Set<Message> messages) {
    if (requesting_position) {
        AJPFLogger.info(logname, "Position Returned");
        messages.add(createPositionMessage());
        requesting_position = false;
    }
}

private Message createPositionMessage() {
    Predicate s = new Predicate("position");
    s.addTerm(new Literal("52"));
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("1"));
    return new Message(1, "env", "exec", s);
}

private void handleTaxiRouteRequest(Set<Message> messages) {
    if (requesting_taxi_route) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            messages.add(createTaxiRouteMessage());
            requesting_taxi_route = false;
        }
    }
}

private Message createTaxiRouteMessage() {
    Predicate s = new Predicate("route");
    s.addTerm(new Literal("taxi"));
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("5"));
    s.addTerm(new Literal("1"));
    s.addTerm(new Literal("90"));
    return new Message(1, "env", "exec", s);
}

private void handleEmergencyAvoidRequest(Set<Message> messages) {
    if (requesting_emergency_avoid) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            messages.add(createEmergencyAvoidMessage());
            requesting_emergency_avoid = false;
        }
    }
}

private Message createEmergencyAvoidMessage() {
    Predicate s = new Predicate("enacting");
    s.addTerm(new Literal("emergencyAvoid"));
    return new Message(1, "env", "exec", s);
}

private void handleATCCommunications(Set<Message> messages) {
    if (!atc.equals("")) {
        handleATCResponse(messages);
    }
}

private void handleATCResponse(Set<Message> messages) {
    boolean answer = random_bool_generator.nextBoolean();
    if (answer) {
        AJPFLogger.info(logname, "ATC Replies");
        boolean choice = random_bool_generator.nextBoolean();
        messages.add(choice ? createATCApprovalMessage() : createATCDenialMessage());
        atc = "";
    }
}

private Message createATCApprovalMessage() {
    Predicate predFromLine = new Predicate("atc");
    if (atc.equals("requestTaxiClearance")) {
        Predicate tcg = new Literal("taxiClearanceGiven");
        tcg.addTerm(new Literal("rwy090"));
        predFromLine.addTerm(tcg);
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceGiven"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceGiven"));
    }
    return new Message(1, "env", "exec", predFromLine);
}

private Message createATCDenialMessage() {
    Predicate predFromLine = new Predicate("atc");
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceDenied"));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceDenied"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceDenied"));
    }
    return new Message(1, "env", "exec", predFromLine);
}

private void handleRouteRequests(Set<Message> messages) {
    handleCruiseRouteRequest(messages);
    handleApproachRouteRequest(messages);
}

private void handleCruiseRouteRequest(Set<Message> messages) {
    if (requesting_route) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            messages.add(createCruiseRouteMessage());
            requesting_route = false;
        }
    }
}

private Message createCruiseRouteMessage() {
    Predicate s = new Predicate("route");
    s.addTerm(new Literal("cruise"));
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("200"));
    s.addTerm(new Literal("100"));
    s.addTerm(new Literal("80"));
    return new Message(1, "env", "exec", s);
}

private void handleApproachRouteRequest(Set<Message> messages) {
    if (requesting_approach) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            messages.add(createApproachRouteMessage());
            requesting_approach = false;
        }
    }
}

private Message createApproachRouteMessage() {
    Predicate s = new Predicate("appr");
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("240"));
    s.addTerm(new Literal("100"));
    s.addTerm(new Literal("80"));
    return new Message(1, "env", "exec", s);
}

private void handleEnactRequests(Set<Message> messages) {
    handleEnactRouteRequest(messages);
    handleEnactApproachRequest(messages);
}

private void handleEnactRouteRequest(Set<Message> messages) {
    if (requesting_enact_route.getFunctor() != "none") {
        Term type = requesting_enact_route.getTerm(0);
        Term num = requesting_enact_route.getTerm(1);
        Predicate s = new Predicate("enactRoute");
        s.addTerm(type);
        s.addTerm(num);
        messages.add(new Message(1, "env", "exec", s));
        requesting_enact_route = none_pred;
    }
}

private void handleEnactApproachRequest(Set<Message> messages) {
    if (requesting_enact_approach.getFunctor() != "none") {
        Predicate s = new Predicate("enactAppr");
        s.addTerm(new Literal(requesting_enact_approach.getTerm(0).toString()));
        messages.add(new Message(1, "env", "exec", s));
        requesting_enact_approach = none_pred;
    }
}

private void handleFlightPhaseUpdates(Set<Message> messages) {
    if (updating_flight_phase != none_pred) {
        if (isValidFlightPhaseUpdate()) {
            handleFlightPhaseUpdate(messages);
        } else {
            updating_flight_phase = none_pred;
        }
    }
}

private boolean isValidFlightPhaseUpdate() {
    String functor = updating_flight_phase.getTerm(0).getFunctor();
    return functor.equals("taxying") || functor.equals("lineup") || functor.equals("takeOff");
}

private void handleFlightPhaseUpdate(Set<Message> messages) {
    boolean message = random_bool_generator.nextBoolean();
    if (message) {
        updateVehicleStatusFromPhase();
        messages.add(createStatusMessage());
        updating_flight_phase = none_pred;
    }
}

private void updateVehicleStatusFromPhase() {
    String phase = updating_flight_phase.getTerm(0).getFunctor();
    switch (phase) {
        case "taxying":
            setVehicleStatus(!at_sumburgh ? "holding" : "waitingAtRamp");
            break;
        case "lineup":
            setVehicleStatus("linedup");
            break;
        case "takeOff":
            setVehicleStatus("cruise");
            break;
    }
}