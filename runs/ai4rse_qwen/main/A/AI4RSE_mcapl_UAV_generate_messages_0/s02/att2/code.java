public Set<Message> generate_messages() {
    Set<Message> messages = new HashSet<Message>();
    
    // Process pending messages
    processPendingMessages(messages);
    
    // Handle location updates
    handleLocationUpdates(messages);
    
    // Detect and avoid sensor
    detectAndAvoidSensor(messages);
    
    // Handle various requests
    handleRequests(messages);
    
    // Handle ATC communications
    handleATCCommunications(messages);
    
    // Handle route-related requests
    handleRouteRequests(messages);
    
    // Handle flight phase updates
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
        boolean result = random_bool_generator.nextBoolean();
        
        if (result) {
            AJPFLogger.info(logname, "At Sumburgh or Landed True");
        } else {
            AJPFLogger.info(logname, "At Sumburgh or Landed False");
        }
        
        if (vehicleStatus.equals("cruise") && result && !at_sumburgh) {
            at_sumburgh = true;
            Predicate s = new Predicate("veh");
            s.addTerm(new Literal("location"));
            s.addTerm(new Literal("sumburgh"));
            messages.add(new Message(1, "env", "exec", s));
        } else if (vehicleStatus.equals("approach") && result && !landed) {
            landed = true;
            Predicate s = new Predicate("veh");
            s.addTerm(new Literal("landed"));
            s.addTerm(new Literal("sumburgh"));
            messages.add(new Message(1, "env", "exec", s));
        }
    }
}

private void handleRequests(Set<Message> messages) {
    handleSimpleRequest(messages, requesting_flight_phase, "Flight Phase Returned", 
        () -> {
            Predicate s = new Predicate("veh");
            s.addTerm(new Literal("status"));
            s.addTerm(new Literal(vehicleStatus));
            return s;
        },
        () -> { requesting_flight_phase = false; }
    );
    
    handleSimpleRequest(messages, requesting_fuel, "Fuel Returned",
        () -> {
            Predicate s = new Predicate("fuel");
            s.addTerm(new Literal("level"));
            s.addTerm(new Literal("200"));
            return s;
        },
        () -> { requesting_fuel = false; }
    );
    
    handleSimpleRequest(messages, requesting_position, "Position Returned",
        () -> {
            Predicate s = new Predicate("position");
            s.addTerm(new Literal("52"));
            s.addTerm(new Literal("0"));
            s.addTerm(new Literal("1"));
            return s;
        },
        () -> { requesting_position = false; }
    );
    
    handleSimpleRequest(messages, requesting_taxi_route, "Taxi Route Returned",
        () -> createTaxiRoutePredicate(),
        () -> { requesting_taxi_route = false; }
    );
    
    handleSimpleRequest(messages, requesting_emergency_avoid, "Emergency Avoid Returned",
        () -> {
            Predicate s = new Predicate("enacting");
            s.addTerm(new Literal("emergencyAvoid"));
            return s;
        },
        () -> { requesting_emergency_avoid = false; }
    );
    
    handleSimpleRequest(messages, requesting_approach, "Approach Returned",
        () -> createApproachPredicate(),
        () -> { requesting_approach = false; }
    );
    
    handleEnactRouteRequest(messages);
    handleEnactApproachRequest(messages);
}

private Predicate createTaxiRoutePredicate() {
    Predicate s = new Predicate("route");
    s.addTerm(new Literal("taxi"));
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("5"));
    s.addTerm(new Literal("1"));
    s.addTerm(new Literal("90"));
    return s;
}

private Predicate createApproachPredicate() {
    Predicate s = new Predicate("appr");
    s.addTerm(new Literal("0"));
    s.addTerm(new Literal("240"));
    s.addTerm(new Literal("100"));
    s.addTerm(new Literal("80"));
    return s;
}

private void handleSimpleRequest(Set<Message> messages, boolean condition, String logMessage,
                                java.util.function.Supplier<Predicate> predicateSupplier,
                                Runnable onSuccess) {
    if (condition) {
        boolean message = true; // Simplified from random_bool_generator.nextBoolean()
        if (message) {
            AJPFLogger.info(logname, logMessage);
            Predicate s = predicateSupplier.get();
            messages.add(new Message(1, "env", "exec", s));
            onSuccess.run();
        }
    }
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

private void handleATCCommunications(Set<Message> messages) {
    if (!atc.equals("")) {
        boolean answer = random_bool_generator.nextBoolean();
        if (answer) {
            AJPFLogger.info(logname, "ATC Replies");
            boolean choice = random_bool_generator.nextBoolean();
            
            Predicate predFromLine = new Predicate("atc");
            if (choice) {
                addPositiveATCResponse(predFromLine);
            } else {
                addNegativeATCResponse(predFromLine);
            }
            messages.add(new Message(1, "env", "exec", predFromLine));
            atc = "";
        }
    }
}

private void addPositiveATCResponse(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        Predicate tcg = new Literal("taxiClearanceGiven");
        tcg.addTerm(new Literal("rwy090"));
        predFromLine.addTerm(tcg);
    } else if (atc.equals("requestLineUpClearance")) {
        Predicate lug = new Literal("lineUpClearanceGiven");
        predFromLine.addTerm(lug);
    } else {
        Predicate lug = new Literal("takeOffClearanceGiven");
        predFromLine.addTerm(lug);
    }
}

private void addNegativeATCResponse(Predicate predFromLine) {
    if (atc.equals("requestTaxiClearance")) {
        predFromLine.addTerm(new Literal("taxiClearanceDenied"));
    } else if (atc.equals("requestLineUpClearance")) {
        predFromLine.addTerm(new Literal("lineUpClearanceDenied"));
    } else {
        predFromLine.addTerm(new Literal("takeOffClearanceDenied"));
    }
}

private void handleRouteRequests(Set<Message> messages) {
    if (requesting_route) {
        boolean message = random_bool_generator.nextBoolean();
        if (message) {
            Predicate s = new Predicate("route");
            s.addTerm(new Literal("cruise"));
            s.addTerm(new Literal("0"));
            s.addTerm(new Literal("200"));
            s.addTerm(new Literal("100"));
            s.addTerm(new Literal("80"));
            
            messages.add(new Message(1, "env", "exec", s));
            requesting_route = false;
        }
    }
}

private void handleFlightPhaseUpdates(Set<Message> messages) {
    if (updating_flight_phase != none_pred) {
        String functor = updating_flight_phase.getTerm(0).getFunctor();
        if (isFlightPhaseUpdateable(functor)) {
            handleFlightPhaseUpdate(messages, functor);
        } else {
            updating_flight_phase = none_pred;
        }
    }
}

private boolean isFlightPhaseUpdateable(String functor) {
    return functor.equals("taxying") || functor.equals("lineup") || functor.equals("takeOff");
}

private void handleFlightPhaseUpdate(Set<Message> messages, String phase) {
    boolean message = random_bool_generator.nextBoolean();
    if (message) {
        updateVehicleStatusForPhase(phase);
        
        Predicate s = new Predicate("veh");
        s.addTerm(new Literal("status"));
        s.addTerm(new Literal(vehicleStatus));
        messages.add(new Message(1, "env", "exec", s));
        
        updating_flight_phase = none_pred;
    }
}

private void updateVehicleStatusForPhase(String phase) {
    if (phase.equals("taxying")) {
        if (!at_sumburgh) {
            setVehicleStatus("holding");
        } else {
            setVehicleStatus("waitingAtRamp");
        }
    } else if (phase.equals("lineup")) {
        setVehicleStatus("linedup");
    } else if (phase.equals("takeOff")) {
        setVehicleStatus("cruise");
    }
}