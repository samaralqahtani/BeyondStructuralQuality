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

private void processMicroscopes(NodeList microscopes) {
    if (microscopes == null || microscopes.getLength() == 0) return;

    Element microscope = (Element) microscopes.item(0);
    store.setInstrumentID(MetadataTools.createLSID("Instrument", 0), 0);
    store.setMicroscopeManufacturer(getFirstNodeValue(microscope, "Manufacturer"), 0);
    store.setMicroscopeModel(getFirstNodeValue(microscope, "Model"), 0);
    store.setMicroscopeSerialNumber(getFirstNodeValue(microscope, "SerialNumber"), 0);
    store.setMicroscopeLotNumber(getFirstNodeValue(microscope, "LotNumber"), 0);
    store.setMicroscopeType(MetadataTools.getMicroscopeType(getFirstNodeValue(microscope, "Type")), 0);
}

private void processLightSources(NodeList lightSources) {
    if (lightSources == null) return;

    for (int i = 0; i < lightSources.getLength(); i++) {
        Element lightSource = (Element) lightSources.item(i);
        String type = determineLightSourceType(lightSource);
        String realID = MetadataTools.createLSID("LightSource", 0, i);
        String power = getFirstNodeValue(lightSource, "Power");

        if ("Laser".equals(type)) {
            processLaser(lightSource, realID, power, i);
        } else if ("Arc".equals(type)) {
            processArc(lightSource, realID, power, i);
        } else if ("LightEmittingDiode".equals(type)) {
            processLED(lightSource, realID, power, i);
        } else if ("Filament".equals(type)) {
            processFilament(lightSource, realID, power, i);
        }
    }
}

private String determineLightSourceType(Element lightSource) {
    Element typeNode = getFirstNode(lightSource, "LightSourceType");
    if (typeNode != null) {
        return typeNode.getTextContent();
    }
    String name = lightSource.getAttribute("Name");
    if (name.startsWith("LED")) {
        return "LightEmittingDiode";
    }
    return "Laser";
}

private void processLaser(Element lightSource, String realID, String power, int index) {
    store.setLaserID(realID, 0, index);
    store.setLaserPower(parsePower(power), 0, index);
    processLightSourceDetails(lightSource, realID, index);
}

private void processArc(Element lightSource, String realID, String power, int index) {
    store.setArcID(realID, 0, index);
    store.setArcPower(parsePower(power), 0, index);
    processLightSourceDetails(lightSource, realID, index);
}

private void processLED(Element lightSource, String realID, String power, int index) {
    store.setLightEmittingDiodeID(realID, 0, index);
    store.setLightEmittingDiodePower(parsePower(power), 0, index);
    processLightSourceDetails(lightSource, realID, index);
}

private void processFilament(Element lightSource, String realID, String power, int index) {
    store.setFilamentID(realID, 0, index);
    store.setFilamentPower(parsePower(power), 0, index);
    processLightSourceDetails(lightSource, realID, index);
}

private void processLightSourceDetails(Element lightSource, String realID, int index) {
    store.setLightSourceManufacturer(getFirstNodeValue(lightSource, "Manufacturer"), 0, index);
    store.setLightSourceModel(getFirstNodeValue(lightSource, "Model"), 0, index);
    store.setLightSourceSerialNumber(getFirstNodeValue(lightSource, "SerialNumber"), 0, index);
    store.setLightSourceLotNumber(getFirstNodeValue(lightSource, "LotNumber"), 0, index);
}

private Power parsePower(String power) {
    return power != null ? new Power(Double.parseDouble(power), UNITS.MILLIWATT) : null;
}

private void processDetectors(NodeList detectors) {
    if (detectors == null) return;

    HashSet<String> uniqueDetectors = new HashSet<>();
    for (int i = 0; i < detectors.getLength(); i++) {
        Element detector = (Element) detectors.item(i);
        String detectorID = normalizeDetectorID(detector.getAttribute("Id"));
        if (uniqueDetectors.contains(detectorID)) continue;

        uniqueDetectors.add(detectorID);
        int detectorIndex = uniqueDetectors.size() - 1;

        store.setDetectorID(detectorID, 0, detectorIndex);
        store.setDetectorManufacturer(getFirstNodeValue(detector, "Manufacturer"), 0, detectorIndex);
        store.setDetectorModel(getFirstNodeValue(detector, "Model"), 0, detectorIndex);
        store.setDetectorSerialNumber(getFirstNodeValue(detector, "SerialNumber"), 0, detectorIndex);
        store.setDetectorLotNumber(getFirstNodeValue(detector, "LotNumber"), 0, detectorIndex);
        store.setDetectorGain(parseDouble(getFirstNodeValue(detector, "Gain")), 0, detectorIndex);
        store.setDetectorOffset(parseDouble(getFirstNodeValue(detector, "Offset")), 0, detectorIndex);
        store.setDetectorZoom(parseDouble(getFirstNodeValue(detector, "Zoom")), 0, detectorIndex);
        store.setDetectorAmplificationGain(parseDouble(getFirstNodeValue(detector, "AmplificationGain")), 0, detectorIndex);
        store.setDetectorType(MetadataTools.getDetectorType(getFirstNodeValue(detector, "Type")), 0, detectorIndex);
    }
}

private void processFilterSets(NodeList filterSets) {
    if (filterSets == null) return;

    for (int i = 0; i < filterSets.getLength(); i++) {
        Element filterSet = (Element) filterSets.item(i);
        String filterSetID = filterSet.getAttribute("Id");
        store.setFilterSetID(filterSetID, 0, i);
        store.setFilterSetManufacturer(getFirstNodeValue(filterSet, "Manufacturer"), 0, i);
        store.setFilterSetModel(getFirstNodeValue(filterSet, "Model"), 0, i);
        store.setFilterSetSerialNumber(getFirstNodeValue(filterSet, "SerialNumber"), 0, i);
        store.setFilterSetLotNumber(getFirstNodeValue(filterSet, "LotNumber"), 0, i);
        store.setFilterSetDichroicRef(getFirstNodeValue(filterSet, "DichroicRef"), 0, i);
    }
}

private void processFilters(NodeList filters) {
    if (filters == null) return;

    for (int i = 0; i < filters.getLength(); i++) {
        Element filter = (Element) filters.item(i);
        String filterID = filter.getAttribute("Id");
        store.setFilterID(filterID, 0, i);
        store.setFilterManufacturer(getFirstNodeValue(filter, "Manufacturer"), 0, i);
        store.setFilterModel(getFirstNodeValue(filter, "Model"), 0, i);
        store.setFilterSerialNumber(getFirstNodeValue(filter, "SerialNumber"), 0, i);
        store.setFilterLotNumber(getFirstNodeValue(filter, "LotNumber"), 0, i);
        store.setFilterType(MetadataTools.getFilterType(getFirstNodeValue(filter, "Type")), 0, i);
    }
}

private void processDichroics(NodeList dichroics) {
    if (dichroics == null) return;

    for (int i = 0; i < dichroics.getLength(); i++) {
        Element dichroic = (Element) dichroics.item(i);
        String dichroicID = dichroic.getAttribute("Id");
        store.setDichroicID("Dichroic:" + dichroicID, 0, i);
        store.setDichroicManufacturer(getFirstNodeValue(dichroic, "Manufacturer"), 0, i);
        store.setDichroicModel(getFirstNodeValue(dichroic, "Model"), 0, i);
        store.setDichroicSerialNumber(getFirstNodeValue(dichroic, "SerialNumber"), 0, i);
        store.setDichroicLotNumber(getFirstNodeValue(dichroic, "LotNumber"), 0, i);
    }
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

private Double parseDouble(String value) {
    return value != null ? Double.parseDouble(value) : null;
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