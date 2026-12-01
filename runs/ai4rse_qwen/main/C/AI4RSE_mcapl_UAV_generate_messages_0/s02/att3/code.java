public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<Message>();
    
    // Process pending messages
    processPendingMessages(messages);
    
    // Handle location updates
    handleLocationUpdates(messages);
    
    // Sensor detection
    detectAndAvoidSensor(messages);
    
    // Handle various requests
    handleFlightPhaseRequest(messages);
    handleFuelRequest(messages);
    handlePositionRequest(messages);
    handleATCCommunication(messages);
    handleTaxiRouteRequest(messages);
    handleRouteRequest(messages);
    handleEmergencyAvoidRequest(messages);
    handleEnactRouteRequest(messages);
    handleApproachRequest(messages);
    handleEnactApproachRequest(messages);
    handleFlightPhaseUpdate(messages);
    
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
        boolean result = random_bool_generator.nextBoolean();
        logLocationDecision(result);
        
        if (vehicleStatus.equals("cruise") && result && !at_sumburgh) {
            updateLocationToSumburgh(messages);
        } else if (vehicleStatus.equals("approach") && result && !landed) {
            updateLandedStatus(messages);
        }
    }
}

private void logLocationDecision(boolean result) {
    if (result) {
        AJPFLogger.info(logname, "At Sumburgh or Landed True");
    } else {
        AJPFLogger.info(logname, "At Sumburgh or Landed False");
    }
}

private void updateLocationToSumburgh(Set<Message> messages) {
    at_sumburgh = true;
    Predicate s = new Predicate("veh");
    s.addTerm(new Literal("location"));
    s.addTerm(new Literal("sumburgh"));
    messages.add(new Message(1, "env", "exec", s));
}

private void updateLandedStatus(Set<Message> messages) {
    landed = true;
    Predicate s = new Predicate("veh");
    s.addTerm(new Literal("landed"));
    s.addTerm(new Literal("sumburgh"));
    messages.add(new Message(1, "env", "exec", s));
}

private void handleFlightPhaseRequest(Set<Message> messages) {
    if (requesting_flight_phase) {
        boolean message = true;
        if (message) {
            AJPFLogger.info(logname, "Flight Phase Returned");
            Predicate s = new Predicate("veh");
            s.addTerm(new Literal("status"));
            s.addTerm(new Literal(vehicleStatus));
            messages.add(new Message(1, "env", "exec", s));
            requesting_flight_phase = false;
        }
    }
}

private void handleFuelRequest(Set<Message> messages) {
    if (requesting_fuel) {
        boolean message = true;
        if (message) {
            AJPFLogger.info(logname, "Fuel Returned");
            Predicate s = new Predicate("fuel");
            s.addTerm(new Literal("level"));
            s.addTerm(new Literal("200"));
            messages.add(new Message(1, "env", "exec", s));
            requesting_fuel = false;
        }
    }
}

private void handlePositionRequest(Set<Message> messages) {
    if (requesting_position) {
        boolean message = true;
        if (message) {
            AJPFLogger.info(logname, "Position Returned");
            Predicate s = new Predicate("position");
            s.addTerm(new Literal("52"));
            s.addTerm(new Literal("0"));
            s.addTerm(new Literal("1"));
            messages.add(new Message(1, "env", "exec", s));
            requesting_position = false;
        }
    }
}

private void handleATCCommunication(Set<Message> messages) {
    if (!atc.equals("")) {
        boolean answer = random_bool_generator.nextBoolean();
        if (answer) {
            AJPFLogger.info(logname, "ATC Replies");
            handleATCResponse(messages);
        }
    }
}

private void handleATCResponse(Set<Message> messages) {
    boolean choice = random_bool_generator.nextBoolean();
    if (choice) {
        handleATCApproval(messages);
    } else {
        handleATCDenial(messages);
    }
    atc = "";
}

private void handleATCApproval(Set<Message> messages) {
    Predicate predFromLine = new Predicate("atc");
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
    messages.add(new Message(1, "env", "exec", predFromLine));
}

private void handleATCDenial(Set<Message> messages) {
    Predicate predFromLine = new Predicate("atc");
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
    messages.add(new Message(1, "env", "exec", predFromLine));
}

private void handleTaxiRouteRequest(Set<Message> messages) {
    if (requesting_taxi_route) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            createTaxiRouteMessage(messages);
            requesting_taxi_route = false;
        }
    }
}

private void createTaxiRouteMessage(Set<Message> messages) {
    Predicate s = new Predicate("route");
    s.addTerm(new Literal("taxi"));
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("5"));
    s.addTerm(new Literal("1"));
    s.addTerm(new Literal("90"));
    messages.add(new Message(1, "env", "exec", s));
}

private void handleRouteRequest(Set<Message> messages) {
    if (requesting_route) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            createCruiseRouteMessage(messages);
            requesting_route = false;
        }
    }
}

private void createCruiseRouteMessage(Set<Message> messages) {
    Predicate s = new Predicate("route");
    s.addTerm(new Literal("cruise"));
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("200"));
    s.addTerm(new Literal("100"));
    s.addTerm(new Literal("80"));
    messages.add(new Message(1, "env", "exec", s));
}

private void handleEmergencyAvoidRequest(Set<Message> messages) {
    if (requesting_emergency_avoid) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            createEmergencyAvoidMessage(messages);
            requesting_emergency_avoid = false;
        }
    }
}

private void createEmergencyAvoidMessage(Set<Message> messages) {
    Predicate s = new Predicate("enacting");
    s.addTerm(new Literal("emergencyAvoid"));
    messages.add(new Message(1, "env", "exec", s));
}

private void handleEnactRouteRequest(Set<Message> messages) {
    if (requesting_enact_route.getFunctor() != "none") {
        boolean message = true;
        if (message) {
            Term type = requesting_enact_route.getTerm(0);
            Term num = requesting_enact_route.getTerm(1);
            Predicate s = new Predicate("enactRoute");
            s.addTerm(type);
            s.addTerm(num);
            messages.add(new Message(1, "env", "exec", s));
            requesting_enact_route = none_pred;
        }
    }
}

private void handleApproachRequest(Set<Message> messages) {
    if (requesting_approach) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            createApproachMessage(messages);
            requesting_approach = false;
        }
    }
}

private void createApproachMessage(Set<Message> messages) {
    Predicate s = new Predicate("appr");
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("240"));
    s.addTerm(new Literal("100"));
    s.addTerm(new Literal("80"));
    messages.add(new Message(1, "env", "exec", s));
}

private void handleEnactApproachRequest(Set<Message> messages) {
    if (requesting_enact_approach.getFunctor() != "none") {
        boolean message = true;
        if (message) {
            Predicate s = new Predicate("enactAppr");
            s.addTerm(new Literal(requesting_enact_approach.getTerm(0).toString()));
            messages.add(new Message(1, "env", "exec", s));
            requesting_enact_approach = none_pred;
        }
    }
}

private void handleFlightPhaseUpdate(Set<Message> messages) {
    if (updating_flight_phase != none_pred) {
        String phase = updating_flight_phase.getTerm(0).getFunctor();
        if (isFlightPhaseTransition(phase)) {
            handleFlightPhaseTransition(messages, phase);
        } else {
            updating_flight_phase = none_pred;
        }
    }
}

private boolean isFlightPhaseTransition(String phase) {
    return phase.equals("taxying") || phase.equals("lineup") || phase.equals("takeOff");
}

private void handleFlightPhaseTransition(Set<Message> messages, String phase) {
    boolean message = random_bool_generator.nextBoolean();
    if (message) {
        updateVehicleStatus(phase);
        sendVehicleStatusMessage(messages);
        updating_flight_phase = none_pred;
    }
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

private void sendVehicleStatusMessage(Set<Message> messages) {
    Predicate s = new Predicate("veh");
    s.addTerm(new Literal("status"));
    s.addTerm(new Literal(vehicleStatus));
    messages.add(new Message(1, "env", "exec", s));
}