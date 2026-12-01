private void translateInformation(Element root) throws FormatException {
    NodeList informations = root.getElementsByTagName("Information");
    if (informations == null || informations.getLength() == 0) {
        return;
    }

    Element information = (Element) informations.item(0);
    processImageInformation(getFirstNode(information, "Image"));
    processUserInformation(getFirstNode(information, "User"));
    processEnvironmentInformation(getFirstNode(information, "Environment"));
    processInstrumentInformation(getFirstNode(information, "Instrument"));
    processDocumentInformation(getFirstNode(information, "Document"));
}

private void processImageInformation(Element image) throws FormatException {
    if (image == null) return;

    core.get(0).bitsPerPixel = parseInteger(getFirstNodeValue(image, "ComponentBitCount"));
    acquiredDate = getFirstNodeValue(image, "AcquisitionDateAndTime");

    processObjectiveSettings(getFirstNode(image, "ObjectiveSettings"));
    processImageDimensions(getFirstNode(image, "Dimensions"));
    processChannels(image);
}

private void processObjectiveSettings(Element objectiveSettings) {
    if (objectiveSettings == null) return;

    correctionCollar = getFirstNodeValue(objectiveSettings, "CorrectionCollar");
    medium = getFirstNodeValue(objectiveSettings, "Medium");
    refractiveIndex = getFirstNodeValue(objectiveSettings, "RefractiveIndex");
}

private void processImageDimensions(Element dimensions) throws FormatException {
    if (dimensions == null) return;

    processTimeIncrement(getFirstNode(dimensions, "T"));
    processScenePositions(getFirstNode(dimensions, "S"));
}

private void processTimeIncrement(Element tNode) {
    if (tNode == null) return;

    Element interval = getFirstNode(getFirstNode(tNode, "Positions"), "Interval");
    if (interval != null) {
        String increment = getFirstNodeValue(interval, "Increment");
        if (increment != null) {
            timeIncrement = new Time(DataTools.parseDouble(increment), UNITS.SECOND);
        }
    }
}

private void processScenePositions(Element sNode) {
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

private int processScene(Element scene, int nextPosition, boolean isPlate) {
    NodeList positions = scene.getElementsByTagName("Position");
    nextPosition = processPositions(positions, nextPosition);

    if (positions.getLength() == 0 && shouldProcessCenterPosition()) {
        nextPosition = processCenterPosition(scene, nextPosition);
    }

    if (isPlate) {
        processPlateInformation(scene);
    }

    return nextPosition;
}

private boolean shouldProcessCenterPosition() {
    return mosaics <= 1 || (prestitched != null && prestitched);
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

private void processPlateInformation(Element scene) {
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

private void processChannels(Element image) throws FormatException {
    NodeList channelNodes = getGrandchildren(image, "Channel");
    if (channelNodes == null) {
        channelNodes = image.getElementsByTagName("Channel");
    }

    if (channelNodes != null) {
        for (int i = 0; i < channelNodes.getLength(); i++) {
            processChannel((Element) channelNodes.item(i), i);
        }
    }
}

private void processChannel(Element channel, int index) throws FormatException {
    ensureChannelExists(index);

    Channel currentChannel = channels.get(index);
    currentChannel.emission = getFirstNodeValue(channel, "EmissionWavelength");
    currentChannel.excitation = getFirstNodeValue(channel, "ExcitationWavelength");
    currentChannel.pinhole = getFirstNodeValue(channel, "PinholeSize");
    currentChannel.name = channel.getAttribute("Name");
    currentChannel.intensity = getFirstNodeValue(channel, "Intensity");

    currentChannel.illumination = parseIlluminationType(getFirstNodeValue(channel, "IlluminationType"));
    currentChannel.acquisitionMode = parseAcquisitionMode(getFirstNodeValue(channel, "AcquisitionMode"));

    processDetectorSettings(getFirstNode(channel, "DetectorSettings"), index);
    processFilterSet(getFirstNode(channel, "FilterSetRef"), currentChannel);
    processLightSource(getFirstNode(channel, "LightSource"), currentChannel);
}

private void ensureChannelExists(int index) {
    while (channels.size() <= index) {
        channels.add(new Channel());
    }
}

private void processDetectorSettings(Element detectorSettings, int index) {
    if (detectorSettings == null) return;

    String binning = getFirstNodeValue(detectorSettings, "Binning");
    if (binning != null) {
        binnings.add(binning.replaceAll(",", "x"));
    }

    Element detector = getFirstNode(detectorSettings, "Detector");
    if (detector != null) {
        String detectorID = normalizeDetectorID(detector.getAttribute("Id"));
        detectorRefs.add(detectorID);
    }
}

private void processFilterSet(Element filterSet, Channel channel) {
    if (filterSet != null) {
        channel.filterSetRef = filterSet.getAttribute("Id");
    }
}

private void processLightSource(Element lightSource, Channel channel) {
    if (lightSource != null) {
        channel.lightSourceRef = lightSource.getAttribute("Id");
    }
}

private void processUserInformation(Element user) {
    if (user == null) return;

    userDisplayName = getFirstNodeValue(user, "DisplayName");
    userFirstName = getFirstNodeValue(user, "FirstName");
    userLastName = getFirstNodeValue(user, "LastName");
    userMiddleName = getFirstNodeValue(user, "MiddleName");
    userEmail = getFirstNodeValue(user, "Email");
    userInstitution = getFirstNodeValue(user, "Institution");
    userName = getFirstNodeValue(user, "UserName");
}

private void processEnvironmentInformation(Element environment) {
    if (environment == null) return;

    temperature = getFirstNodeValue(environment, "Temperature");
    airPressure = getFirstNodeValue(environment, "AirPressure");
    humidity = getFirstNodeValue(environment, "Humidity");
    co2Percent = getFirstNodeValue(environment, "CO2Percent");
}

private void processInstrumentInformation(Element instrument) throws FormatException {
    if (instrument == null) return;

    processMicroscopes(getGrandchildren(instrument, "Microscope"));
    processLightSources(getGrandchildren(instrument, "LightSource"));
    processDetectors(getGrandchildren(instrument, "Detector"));
    parseObjectives(getGrandchildren(instrument, "Objective"));
    processFilterSets(getGrandchildren(instrument, "FilterSet"));
    processFilters(getGrandchildren(instrument, "Filter"));
    processDichroics(getGrandchildren(instrument, "Dichroic"));
}

private void processDocumentInformation(Element document) {
    if (document == null) return;

    description = getFirstNodeValue(document, "Description");
    if (userName == null) {
        userName = getFirstNodeValue(document, "UserName");
    }
    imageName = getFirstNodeValue(document, "Name");
}

private Integer parseInteger(String value) {
    return value != null ? Integer.parseInt(value) : null;
}

private Length parseLength(String value) {
    return value != null ? new Length(DataTools.parseDouble(value), UNITS.MICROMETER) : null;
}

private IlluminationType parseIlluminationType(String value) {
    return value != null ? MetadataTools.getIlluminationType(value) : null;
}

private AcquisitionMode parseAcquisitionMode(String value) {
    return value != null ? MetadataTools.getAcquisitionMode(value) : null;
}

private String normalizeDetectorID(String detectorID) {
    if (detectorID == null) return null;
    detectorID = detectorID.replaceAll("\\s", "");
    return detectorID.startsWith("Detector:") ? detectorID : "Detector:" + detectorID;
}