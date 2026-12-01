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

private void processImage(Element image) {
    if (image == null) return;

    setImageMetadata(image);
    processObjectiveSettings(getFirstNode(image, "ObjectiveSettings"));
    processDimensions(getFirstNode(image, "Dimensions"));
    processChannels(image);
}

private void setImageMetadata(Element image) {
    String bitCount = getFirstNodeValue(image, "ComponentBitCount");
    if (bitCount != null) {
        core.get(0).bitsPerPixel = Integer.parseInt(bitCount);
    }
    acquiredDate = getFirstNodeValue(image, "AcquisitionDateAndTime");
}

private void processObjectiveSettings(Element objectiveSettings) {
    if (objectiveSettings == null) return;

    correctionCollar = getFirstNodeValue(objectiveSettings, "CorrectionCollar");
    medium = getFirstNodeValue(objectiveSettings, "Medium");
    refractiveIndex = getFirstNodeValue(objectiveSettings, "RefractiveIndex");
}

private void processDimensions(Element dimensions) {
    if (dimensions == null) return;

    processTimeIncrement(getFirstNode(dimensions, "T"));
    processScenes(getFirstNode(dimensions, "S"));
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

private void processScenes(Element sNode) {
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
        nextPosition = processScenePositions(scene, nextPosition);
        if (isPlate) {
            processPlateData(scene);
        }
    }
}

private int processScenePositions(Element scene, int nextPosition) {
    NodeList positions = scene.getElementsByTagName("Position");
    for (int p = 0; p < positions.getLength(); p++) {
        Element position = (Element) positions.item(p);
        nextPosition = setPositionData(position, nextPosition);
    }
    if (positions.getLength() == 0 && (mosaics <= 1 || (prestitched != null && prestitched))) {
        positions = scene.getElementsByTagName("CenterPosition");
        if (positions.getLength() > 0 && nextPosition < positionsX.length) {
            Element position = (Element) positions.item(0);
            String[] pos = position.getTextContent().split(",");
            positionsX[nextPosition] = new Length(DataTools.parseDouble(pos[0]), UNITS.MICROMETER);
            positionsY[nextPosition] = new Length(DataTools.parseDouble(pos[1]), UNITS.MICROMETER);
            nextPosition++;
        }
    }
    return nextPosition;
}

private int setPositionData(Element position, int nextPosition) {
    if (nextPosition < positionsX.length && positionsX[nextPosition] == null) {
        positionsX[nextPosition] = new Length(DataTools.parseDouble(position.getAttribute("X")), UNITS.MICROMETER);
        positionsY[nextPosition] = new Length(DataTools.parseDouble(position.getAttribute("Y")), UNITS.MICROMETER);
        positionsZ[nextPosition] = new Length(DataTools.parseDouble(position.getAttribute("Z")), UNITS.MICROMETER);
        nextPosition++;
    }
    return nextPosition;
}

private void processPlateData(Element scene) {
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
    processFilterSet(getFirstNode(channel, "FilterSetRef"), currentChannel);
    processLightSource(getFirstNode(channel, "LightSource"), currentChannel);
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

    processMicroscope(getGrandchildren(instrument, "Microscope"));
    processLightSources(getGrandchildren(instrument, "LightSource"));
    processDetectors(getGrandchildren(instrument, "Detector"));
    parseObjectives(getGrandchildren(instrument, "Objective"));
    processFilters(getGrandchildren(instrument, "Filter"));
    processDichroics(getGrandchildren(instrument, "Dichroic"));
}

private void processDocument(Element document) {
    if (document == null) return;

    description = getFirstNodeValue(document, "Description");
    if (userName == null) {
        userName = getFirstNodeValue(document, "UserName");
    }
    imageName = getFirstNodeValue(document, "Name");
}