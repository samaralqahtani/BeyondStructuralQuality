public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<>();
    processPendingMessages(messages);
    handleVehicleStatus(messages);
    detectAndAvoidSensor(messages);
    handleRequests(messages);
    handleATCCommunication(messages);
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

private void handleVehicleStatus(Set<Message> messages) {
    if ((vehicleStatus.equals("cruise") && !at_sumburgh) || (vehicleStatus.equals("approach") && !landed)) {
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

private void handleRequests(Set<Message> messages) {
    if (requesting_flight_phase) {
        addMessage(messages, "veh", "status", vehicleStatus);
        requesting_flight_phase = false;
    }
    if (requesting_fuel) {
        addMessage(messages, "fuel", "level", "200");
        requesting_fuel = false;
    }
    if (requesting_position) {
        addMessage(messages, "position", "52", "0", "1");
        requesting_position = false;
    }
    if (requesting_taxi_route) {
        addRouteMessage(messages, "taxi", "0", "5", "1", "90");
        requesting_taxi_route = false;
    }
    if (requesting_route) {
        addRouteMessage(messages, "cruise", "0", "200", "100", "80");
        requesting_route = false;
    }
    if (requesting_emergency_avoid) {
        addMessage(messages, "enacting", "emergencyAvoid");
        requesting_emergency_avoid = false;
    }
    if (!requesting_enact_route.getFunctor().equals("none")) {
        addMessage(messages, "enactRoute", requesting_enact_route.getTerm(0).toString(), requesting_enact_route.getTerm(1).toString());
        requesting_enact_route = none_pred;
    }
    if (requesting_approach) {
        addRouteMessage(messages, "appr", "0", "240", "100", "80");
        requesting_approach = false;
    }
    if (!requesting_enact_approach.getFunctor().equals("none")) {
        addMessage(messages, "enactAppr", requesting_enact_approach.getTerm(0).toString());
        requesting_enact_approach = none_pred;
    }
}

private void handleATCCommunication(Set<Message> messages) {
    if (!atc.isEmpty()) {
        boolean answer = random_bool_generator.nextBoolean();
        if (answer) {
            boolean choice = random_bool_generator.nextBoolean();
            Predicate predFromLine = new Predicate("atc");
            if (choice) {
                addATCApproval(predFromLine);
            } else {
                addATCDenial(predFromLine);
            }
            messages.add(new Message(1, "env", "exec", predFromLine));
            atc = "";
        }
    }
}

private void addATCApproval(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        Predicate tcg = new Predicate("taxiClearanceGiven");
        tcg.addTerm(new Literal("rwy090"));
        predFromLine.addTerm(tcg);
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceGiven"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceGiven"));
    }
}

private void addATCDenial(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceDenied"));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceDenied"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceDenied"));
    }
}

private void handleFlightPhaseUpdate(Set<Message> messages) {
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
    if (phase.equals("taxying")) {
        setVehicleStatus(!at_sumburgh ? "holding" : "waitingAtRamp");
    } else if (phase.equals("lineup")) {
        setVehicleStatus("linedup");
    } else if (phase.equals("takeOff")) {
        setVehicleStatus("cruise");
    }
}

private void addMessage(Set<Message> messages, String functor, String... terms) {
    Predicate predicate = new Predicate(functor);
    for (String term : terms) {
        predicate.addTerm(new Literal(term));
    }
    messages.add(new Message(1, "env", "exec", predicate));
}

private void addRouteMessage(Set<Message> messages, String type, String routeNum, String time, String fuel, String safety) {
    Predicate predicate = new Predicate("route");
    predicate.addTerm(new Literal(type));
    predicate.addTerm(new Literal(routeNum));
    predicate.addTerm(new Literal(time));
    predicate.addTerm(new Literal(fuel));
    predicate.addTerm(new Literal(safety));
    messages.add(new Message(1, "env", "exec", predicate));
}