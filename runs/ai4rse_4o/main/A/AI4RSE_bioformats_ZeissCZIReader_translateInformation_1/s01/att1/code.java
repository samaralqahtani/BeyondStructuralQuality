private void translateInformation(Element root) throws FormatException {
    NodeList informations = root.getElementsByTagName("Information");
    if (informations == null || informations.getLength() == 0) {
        return;
    }

    Element information = (Element) informations.item(0);
    processImage(getFirstNode(information, "Image"));
    processUser(getFirstNode(information, "User"));
    processEnvironment(getFirstNode(information, "Environment"));
    processInstrument(getFirstNode(information, "Instrument"));
    processDocument(getFirstNode(information, "Document"));
}

private void processImage(Element image) throws FormatException {
    if (image == null) return;

    processImageMetadata(image);
    processDimensions(getFirstNode(image, "Dimensions"));
    processChannels(image);
}

private void processImageMetadata(Element image) {
    String bitCount = getFirstNodeValue(image, "ComponentBitCount");
    if (bitCount != null) {
        core.get(0).bitsPerPixel = Integer.parseInt(bitCount);
    }

    acquiredDate = getFirstNodeValue(image, "AcquisitionDateAndTime");

    Element objectiveSettings = getFirstNode(image, "ObjectiveSettings");
    if (objectiveSettings != null) {
        correctionCollar = getFirstNodeValue(objectiveSettings, "CorrectionCollar");
        medium = getFirstNodeValue(objectiveSettings, "Medium");
        refractiveIndex = getFirstNodeValue(objectiveSettings, "RefractiveIndex");
    }

    String sizeV = getFirstNodeValue(image, "SizeV");
    if (sizeV != null && angles == 1) {
        angles = Integer.parseInt(sizeV);
    }
}

private void processDimensions(Element dimensions) throws FormatException {
    if (dimensions == null) return;

    processTimeIncrement(getFirstNode(dimensions, "T"));
    processScenePositions(getFirstNode(dimensions, "S"));
}

private void processTimeIncrement(Element tNode) {
    if (tNode == null) return;

    Element interval = getFirstNode(getFirstNode(tNode, "Positions"), "Interval");
    if (interval != null) {
        Element incrementNode = getFirstNode(interval, "Increment");
        if (incrementNode != null) {
            String increment = incrementNode.getTextContent();
            timeIncrement = new Time(DataTools.parseDouble(increment), UNITS.SECOND);
        }
    }
}

private void processScenePositions(Element sNode) throws FormatException {
    if (sNode == null) return;

    NodeList scenes = sNode.getElementsByTagName("Scene");
    int nextPosition = 0;

    boolean isPlate = !platePositions.isEmpty();
    if (isPlate) {
        platePositions.clear();
        fieldNames.clear();
        imageNames.clear();
    }

    for (int i = 0; i < scenes.getLength(); i++) {
        Element scene = (Element) scenes.item(i);
        nextPosition = processScene(scene, nextPosition, isPlate);
    }
}

private int processScene(Element scene, int nextPosition, boolean isPlate) throws FormatException {
    NodeList positions = scene.getElementsByTagName("Position");
    nextPosition = processPositions(positions, nextPosition);

    if (positions.getLength() == 0 && (mosaics <= 1 || (prestitched != null && prestitched))) {
        nextPosition = processCenterPosition(scene, nextPosition);
    }

    if (isPlate) {
        processPlate(scene);
    }

    return nextPosition;
}

private int processPositions(NodeList positions, int nextPosition) {
    for (int p = 0; p < positions.getLength(); p++) {
        Element position = (Element) positions.item(p);
        if (nextPosition < positionsX.length && positionsX[nextPosition] == null) {
            positionsX[nextPosition] = parseLength(position.getAttribute("X"));
            positionsY[nextPosition] = parseLength(position.getAttribute("Y"));
            positionsZ[nextPosition] = parseLength(position.getAttribute("Z"));
            nextPosition++;
        }
    }
    return nextPosition;
}

private int processCenterPosition(Element scene, int nextPosition) {
    NodeList positions = scene.getElementsByTagName("CenterPosition");
    if (positions.getLength() > 0 && nextPosition < positionsX.length) {
        Element position = (Element) positions.item(0);
        String[] pos = position.getTextContent().split(",");
        positionsX[nextPosition] = parseLength(pos[0]);
        positionsY[nextPosition] = parseLength(pos[1]);
        nextPosition++;
    }
    return nextPosition;
}

private void processPlate(Element scene) {
    String sceneName = scene.getAttribute("Name");
    NodeList shapes = scene.getElementsByTagName("Shape");
    for (int shapeIndex = 0; shapeIndex < shapes.getLength(); shapeIndex++) {
        Element shape = (Element) shapes.item(shapeIndex);
        String id = shape.getAttribute("Id");
        if (!platePositions.contains(id)) {
            platePositions.add(id);
        }
        imageNames.add(shape.getAttribute("Name"));
        fieldNames.add(sceneName);
    }
}

private void processChannels(Element image) {
    NodeList channelNodes = getGrandchildren(getFirstNode(image, "Dimensions"), "Channel");
    if (channelNodes == null) {
        channelNodes = image.getElementsByTagName("Channel");
    }

    if (channelNodes != null) {
        for (int i = 0; i < channelNodes.getLength(); i++) {
            processChannel((Element) channelNodes.item(i), i);
        }
    }
}

private void processChannel(Element channel, int index) {
    while (channels.size() <= index) {
        channels.add(new Channel());
    }

    Channel currentChannel = channels.get(index);
    currentChannel.emission = getFirstNodeValue(channel, "EmissionWavelength");
    currentChannel.excitation = getFirstNodeValue(channel, "ExcitationWavelength");
    currentChannel.pinhole = getFirstNodeValue(channel, "PinholeSize");
    currentChannel.name = channel.getAttribute("Name");
    currentChannel.intensity = getFirstNodeValue(channel, "Intensity");

    String illumination = getFirstNodeValue(channel, "IlluminationType");
    if (illumination != null) {
        currentChannel.illumination = MetadataTools.getIlluminationType(illumination);
    }

    String acquisition = getFirstNodeValue(channel, "AcquisitionMode");
    if (acquisition != null) {
        currentChannel.acquisitionMode = MetadataTools.getAcquisitionMode(acquisition);
    }

    processDetectorSettings(getFirstNode(channel, "DetectorSettings"), index);
}

private void processDetectorSettings(Element detectorSettings, int index) {
    if (detectorSettings == null) return;

    String binning = getFirstNodeValue(detectorSettings, "Binning");
    if (binning != null) {
        binnings.add(binning.replaceAll(",", "x"));
    }

    Element detector = getFirstNode(detectorSettings, "Detector");
    if (detector != null) {
        String detectorID = detector.getAttribute("Id").replaceAll("\\s", "");
        if (!detectorID.startsWith("Detector:")) {
            detectorID = "Detector:" + detectorID;
        }
        detectorRefs.add(detectorID);
    }
}

private void processUser(Element user) {
    if (user == null) return;

    userDisplayName = getFirstNodeValue(user, "DisplayName");
    userFirstName = getFirstNodeValue(user, "FirstName");
    userLastName = getFirstNodeValue(user, "LastName");
    userMiddleName = getFirstNodeValue(user, "MiddleName");
    userEmail = getFirstNodeValue(user, "Email");
    userInstitution = getFirstNodeValue(user, "Institution");
    userName = getFirstNodeValue(user, "UserName");
}

private void processEnvironment(Element environment) {
    if (environment == null) return;

    temperature = getFirstNodeValue(environment, "Temperature");
    airPressure = getFirstNodeValue(environment, "AirPressure");
    humidity = getFirstNodeValue(environment, "Humidity");
    co2Percent = getFirstNodeValue(environment, "CO2Percent");
}

private void processInstrument(Element instrument) {
    if (instrument == null) return;

    parseMicroscope(instrument);
    parseLightSources(instrument);
    parseDetectors(instrument);
    parseObjectives(getGrandchildren(instrument, "Objective"));
    parseFilters(instrument);
}

private void processDocument(Element document) {
    if (document == null) return;

    description = getFirstNodeValue(document, "Description");
    if (userName == null) {
        userName = getFirstNodeValue(document, "UserName");
    }
    imageName = getFirstNodeValue(document, "Name");
}

private Length parseLength(String value) {
    return new Length(DataTools.parseDouble(value), UNITS.MICROMETER);
}