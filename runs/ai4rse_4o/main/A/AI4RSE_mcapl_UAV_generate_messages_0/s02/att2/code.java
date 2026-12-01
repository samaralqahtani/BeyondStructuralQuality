public Set<Message> generateMessages() {
    Set<Message> messages = new HashSet<>();
    processPendingMessages(messages);
    handleVehicleStatus(messages);
    handleRequests(messages);
    handleATCCommunication(messages);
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

private void handleVehicleStatus(Set<Message> messages) {
    if (shouldHandleVehicleStatus()) {
        boolean result = random_bool_generator.nextBoolean();
        AJPFLogger.info(logname, result ? "At Sumburgh or Landed True" : "At Sumburgh or Landed False");

        if (vehicleStatus.equals("cruise") && result && !at_sumburgh) {
            at_sumburgh = true;
            messages.add(createMessage("veh", "location", "sumburgh"));
        } else if (vehicleStatus.equals("approach") && result && !landed) {
            landed = true;
            messages.add(createMessage("veh", "landed", "sumburgh"));
        }
    }
    detectAndAvoidSensor(messages);
}

private boolean shouldHandleVehicleStatus() {
    return (vehicleStatus.equals("cruise") && !at_sumburgh) || (vehicleStatus.equals("approach") && !landed);
}

private void handleRequests(Set<Message> messages) {
    handleRequest(requesting_flight_phase, () -> {
        AJPFLogger.info(logname, "Flight Phase Returned");
        messages.add(createMessage("veh", "status", vehicleStatus));
        requesting_flight_phase = false;
    });

    handleRequest(requesting_fuel, () -> {
        AJPFLogger.info(logname, "Fuel Returned");
        messages.add(createMessage("fuel", "level", "200"));
        requesting_fuel = false;
    });

    handleRequest(requesting_position, () -> {
        AJPFLogger.info(logname, "Position Returned");
        messages.add(createMessage("position", "52", "0", "1"));
        requesting_position = false;
    });

    handleRequest(requesting_taxi_route, () -> {
        messages.add(createRouteMessage("taxi", "0", "5", "1", "90"));
        requesting_taxi_route = false;
    });

    handleRequest(requesting_route, () -> {
        messages.add(createRouteMessage("cruise", "0", "200", "100", "80"));
        requesting_route = false;
    });

    handleRequest(requesting_emergency_avoid, () -> {
        messages.add(createMessage("enacting", "emergencyAvoid"));
        requesting_emergency_avoid = false;
    });

    handleRequest(!requesting_enact_route.getFunctor().equals("none"), () -> {
        messages.add(createMessage("enactRoute", requesting_enact_route.getTerm(0).toString(), requesting_enact_route.getTerm(1).toString()));
        requesting_enact_route = none_pred;
    });

    handleRequest(requesting_approach, () -> {
        messages.add(createRouteMessage("appr", "0", "240", "100", "80"));
        requesting_approach = false;
    });

    handleRequest(!requesting_enact_approach.getFunctor().equals("none"), () -> {
        messages.add(createMessage("enactAppr", requesting_enact_approach.getTerm(0).toString()));
        requesting_enact_approach = none_pred;
    });

    handleRequest(updating_flight_phase != none_pred, () -> {
        String phase = updating_flight_phase.getTerm(0).getFunctor();
        if (isFlightPhaseValid(phase)) {
            updateVehicleStatus(phase);
            messages.add(createMessage("veh", "status", vehicleStatus));
        }
        updating_flight_phase = none_pred;
    });
}

private void handleRequest(boolean condition, Runnable action) {
    if (condition && random_bool_generator.nextBoolean()) {
        action.run();
    }
}

private void handleATCCommunication(Set<Message> messages) {
    if (!atc.isEmpty() && random_bool_generator.nextBoolean()) {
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

private void handleATCApproval(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceGiven").addTerm(new Literal("rwy090")));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceGiven"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceGiven"));
    }
}

private void handleATCDenial(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceDenied"));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceDenied"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceDenied"));
    }
}

private boolean isFlightPhaseValid(String phase) {
    return phase.equals("taxying") || phase.equals("lineup") || phase.equals("takeOff");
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

private Message createMessage(String predicate, String... terms) {
    Predicate p = new Predicate(predicate);
    for (String term : terms) {
        p.addTerm(new Literal(term));
    }
    return new Message(1, "env", "exec", p);
}

private Message createRouteMessage(String type, String routeNumber, String time, String fuel, String safety) {
    return createMessage("route", type, routeNumber, time, fuel, safety);
}