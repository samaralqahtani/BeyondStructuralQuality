private void translateInformation(Element root) throws FormatException {
    NodeList informations = root.getElementsByTagName("Information");
    if (informations == null || informations.getLength() == 0) {
        return;
    }

    Element information = (Element) informations.item(0);
    processImageInformation(information);
    processUserInformation(information);
    processEnvironmentInformation(information);
    processInstrumentInformation(information);
    processDocumentInformation(information);
}

private void processImageInformation(Element information) throws FormatException {
    Element image = getFirstNode(information, "Image");
    if (image == null) {
        return;
    }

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

    Element dimensions = getFirstNode(image, "Dimensions");
    if (dimensions != null) {
        processTimeDimensions(dimensions);
        processSpatialDimensions(dimensions);
        processChannelInformation(dimensions, image);
    }
}

private void processTimeDimensions(Element dimensions) {
    Element tNode = getFirstNode(dimensions, "T");
    if (tNode != null) {
        Element positions = getFirstNode(tNode, "Positions");
        if (positions != null) {
            Element interval = getFirstNode(positions, "Interval");
            if (interval != null) {
                Element incrementNode = getFirstNode(interval, "Increment");
                if (incrementNode != null) {
                    String increment = incrementNode.getTextContent();
                    timeIncrement = new Time(DataTools.parseDouble(increment), UNITS.SECOND);
                }
            }
        }
    }
}

private void processSpatialDimensions(Element dimensions) {
    Element sNode = getFirstNode(dimensions, "S");
    if (sNode != null) {
        NodeList scenes = sNode.getElementsByTagName("Scene");
        int nextPosition = 0;

        boolean isPlate = platePositions.size() > 0;
        if (isPlate) {
            platePositions.clear();
            fieldNames.clear();
            imageNames.clear();
        }

        for (int i = 0; i < scenes.getLength(); i++) {
            Element scene = (Element) scenes.item(i);
            processScenePositions(scene, nextPosition);
            
            if (isPlate) {
                processPlateScene(scene);
            }
        }
    }
}

private void processScenePositions(Element scene, int nextPosition) {
    NodeList positions = scene.getElementsByTagName("Position");
    for (int p = 0; p < positions.getLength(); p++) {
        Element position = (Element) positions.item(p);
        String x = position.getAttribute("X");
        String y = position.getAttribute("Y");
        String z = position.getAttribute("Z");
        if (nextPosition < positionsX.length && positionsX[nextPosition] == null) {
            positionsX[nextPosition] = new Length(DataTools.parseDouble(x), UNITS.MICROMETER);
            positionsY[nextPosition] = new Length(DataTools.parseDouble(y), UNITS.MICROMETER);
            positionsZ[nextPosition] = new Length(DataTools.parseDouble(z), UNITS.MICROMETER);
        }
    }
    
    if (positions.getLength() == 0 && (mosaics <= 1 || (prestitched != null && prestitched))) {
        positions = scene.getElementsByTagName("CenterPosition");
        if (positions.getLength() > 0 && nextPosition < positionsX.length) {
            Element position = (Element) positions.item(0);
            String[] pos = position.getTextContent().split(",");
            positionsX[nextPosition] = new Length(DataTools.parseDouble(pos[0]), UNITS.MICROMETER);
            positionsY[nextPosition] = new Length(DataTools.parseDouble(pos[1]), UNITS.MICROMETER);
        }
    }
}

private void processPlateScene(Element scene) {
    String sceneName = scene.getAttribute("Name");
    NodeList shapes = scene.getElementsByTagName("Shape");
    for (int shapeIndex = 0; shapeIndex < shapes.getLength(); shapeIndex++) {
        Element shape = (Element) shapes.item(shapeIndex);
        String id = shape.getAttribute("Id");
        if (!platePositions.contains(id)) {
            platePositions.add(id);
        }
        String name = shape.getAttribute("Name");
        imageNames.add(name);
        fieldNames.add(sceneName);
    }
}

private void processChannelInformation(Element dimensions, Element image) {
    NodeList channelNodes = getGrandchildren(dimensions, "Channel");
    if (channelNodes == null) {
        channelNodes = image.getElementsByTagName("Channel");
    }

    if (channelNodes != null) {
        for (int i = 0; i < channelNodes.getLength(); i++) {
            Element channel = (Element) channelNodes.item(i);
            ensureChannelExists(i);
            populateChannelData(channel, i);
        }
    }
}

private void ensureChannelExists(int index) {
    while (channels.size() <= index) {
        channels.add(new Channel());
    }
}

private void populateChannelData(Element channel, int index) {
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

    Element detectorSettings = getFirstNode(channel, "DetectorSettings");
    if (detectorSettings != null) {
        processDetectorSettings(detectorSettings, channel, index);
    }

    Element filterSet = getFirstNode(channel, "FilterSetRef");
    if (filterSet != null) {
        currentChannel.filterSetRef = filterSet.getAttribute("Id");
    }

    Element lightSource = getFirstNode(channel, "LightSource");
    if (lightSource != null) {
        currentChannel.lightSourceRef = lightSource.getAttribute("Id");
    }
}

private void processDetectorSettings(Element detectorSettings, Element channel, int index) {
    String binning = getFirstNodeValue(detectorSettings, "Binning");
    if (binning != null) {
        binning = binning.replaceAll(",", "x");
        binnings.add(binning);
    }

    Element scanInfo = getFirstNode(channel, "LaserScanInfo");
    if (scanInfo != null) {
        zoom = getFirstNodeValue(scanInfo, "ZoomX");
    }

    Element detector = getFirstNode(detectorSettings, "Detector");
    if (detector != null) {
        String detectorID = detector.getAttribute("Id");
        if (detectorID.indexOf(' ') != -1) {
            detectorID = detectorID.replaceAll("\\s", "");
        }
        if (!detectorID.startsWith("Detector:")) {
            detectorID = "Detector:" + detectorID;
        }
        detectorRefs.add(detectorID);
    }
}

private void processUserInformation(Element information) {
    Element user = getFirstNode(information, "User");
    if (user != null) {
        userDisplayName = getFirstNodeValue(user, "DisplayName");
        userFirstName = getFirstNodeValue(user, "FirstName");
        userLastName = getFirstNodeValue(user, "LastName");
        userMiddleName = getFirstNodeValue(user, "MiddleName");
        userEmail = getFirstNodeValue(user, "Email");
        userInstitution = getFirstNodeValue(user, "Institution");
        userName = getFirstNodeValue(user, "UserName");
    }
}

private void processEnvironmentInformation(Element information) {
    Element environment = getFirstNode(information, "Environment");
    if (environment != null) {
        temperature = getFirstNodeValue(environment, "Temperature");
        airPressure = getFirstNodeValue(environment, "AirPressure");
        humidity = getFirstNodeValue(environment, "Humidity");
        co2Percent = getFirstNodeValue(environment, "CO2Percent");
    }
}

private void processInstrumentInformation(Element information) throws FormatException {
    Element instrument = getFirstNode(information, "Instrument");
    if (instrument == null) {
        return;
    }

    NodeList microscopes = getGrandchildren(instrument, "Microscope");
    Element manufacturerNode = null;

    store.setInstrumentID(MetadataTools.createLSID("Instrument", 0), 0);

    if (microscopes != null) {
        Element microscope = (Element) microscopes.item(0);
        manufacturerNode = getFirstNode(microscope, "Manufacturer");
        processMicroscopeData(manufacturerNode, microscope);
    }

    processLightSources(instrument);
    processDetectors(instrument);
    processObjectives(instrument);
    processFilterSets(instrument);
    processFilters(instrument);
    processDichroics(instrument);
}

private void processMicroscopeData(Element manufacturerNode, Element microscope) {
    store.setMicroscopeManufacturer(getFirstNodeValue(manufacturerNode, "Manufacturer"), 0);
    store.setMicroscopeModel(getFirstNodeValue(manufacturerNode, "Model"), 0);
    store.setMicroscopeSerialNumber(getFirstNodeValue(manufacturerNode, "SerialNumber"), 0);
    store.setMicroscopeLotNumber(getFirstNodeValue(manufacturerNode, "LotNumber"), 0);

    String microscopeType = getFirstNodeValue(microscope, "Type");
    if (microscopeType != null) {
        store.setMicroscopeType(MetadataTools.getMicroscopeType(microscopeType), 0);
    }
}

private void processLightSources(Element instrument) throws FormatException {
    NodeList lightSources = getGrandchildren(instrument, "LightSource");
    if (lightSources != null) {
        for (int i = 0; i < lightSources.getLength(); i++) {
            Element lightSource = (Element) lightSources.item(i);
            processLightSource(lightSource, i);
        }
    }
}

private void processLightSource(Element lightSource, int index) throws FormatException {
    Element manufacturerNode = getFirstNode(lightSource, "Manufacturer");

    String manufacturer = getFirstNodeValue(manufacturerNode, "Manufacturer");
    String model = getFirstNodeValue(manufacturerNode, "Model");
    String serialNumber = getFirstNodeValue(manufacturerNode, "SerialNumber");
    String lotNumber = getFirstNodeValue(manufacturerNode, "LotNumber");

    String type = extractLightSourceType(lightSource);
    String name = lightSource.getAttribute("Name");

    // this should at least set a light source with an ID and Model
    // even if no other information is present
    // this matters for being able to link to a Channel
    if (type == null && model == null) {
        model = name;
        if (model.startsWith("LED")) {
            type = "LightEmittingDiode";
        } else {
            type = "Laser";
            LOGGER.warn("Unknown light source name '{}'; assuming Laser", model);
        }
    }

    String lightSourceID = lightSource.getAttribute("Id");
    String realID = MetadataTools.createLSID("LightSource", 0, index);
    if (lightSourceID != null) {
        lightSourceIDs.put(lightSourceID, realID);
    }

    String power = getFirstNodeValue(lightSource, "Power");
    setLightSourceProperties(type, realID, power, lotNumber, manufacturer, model, serialNumber, index);
}

private String extractLightSourceType(Element lightSource) {
    Element typeNode = getFirstNode(lightSource, "LightSourceType");
    if (typeNode != null) {
        if (typeNode.hasChildNodes()) {
            NodeList typeChildren = typeNode.getChildNodes();
            for (int tc = 0; tc < typeChildren.getLength(); tc++) {
                Node n = typeChildren.item(tc);
                if (n.getNodeType() != Node.TEXT_NODE) {
                    return n.getNodeName();
                }
            }
        } else {
            return typeNode.getTextContent();
        }
    }
    return null;
}

private void setLightSourceProperties(String type, String realID, String power, 
                                     String lotNumber, String manufacturer, String model, 
                                     String serialNumber, int index) throws FormatException {
    if ("Laser".equals(type)) {
        store.setLaserID(realID, 0, index);
        if (power != null) {
            store.setLaserPower(new Power(Double.parseDouble(power), UNITS.MILLIWATT), 0, index);
        }
        store.setLaserLotNumber(lotNumber, 0, index);
        store.setLaserManufacturer(manufacturer, 0, index);
        store.setLaserModel(model, 0, index);
        store.setLaserSerialNumber(serialNumber, 0, index);
    } else if ("Arc".equals(type)) {
        store.setArcID(realID, 0, index);
        if (power != null) {
            store.setArcPower(new Power(Double.parseDouble(power), UNITS.MILLIWATT), 0, index);
        }
        store.setArcLotNumber(lotNumber, 0, index);
        store.setArcManufacturer(manufacturer, 0, index);
        store.setArcModel(model, 0, index);
        store.setArcSerialNumber(serialNumber, 0, index);
    } else if ("LightEmittingDiode".equals(type)) {
        store.setLightEmittingDiodeID(realID, 0, index);
        if (power != null) {
            store.setLightEmittingDiodePower(new Power(Double.parseDouble(power), UNITS.MILLIWATT), 0, index);
        }
        store.setLightEmittingDiodeLotNumber(lotNumber, 0, index);
        store.setLightEmittingDiodeManufacturer(manufacturer, 0, index);
        store.setLightEmittingDiodeModel(model, 0, index);
        store.setLightEmittingDiodeSerialNumber(serialNumber, 0, index);
    } else if ("Filament".equals(type)) {
        store.setFilamentID(realID, 0, index);
        if (power != null) {
            store.setFilamentPower(new Power(Double.parseDouble(power), UNITS.MILLIWATT), 0, index);
        }
        store.setFilamentLotNumber(lotNumber, 0, index);
        store.setFilamentManufacturer(manufacturer, 0, index);
        store.setFilamentModel(model, 0, index);
        store.setFilamentSerialNumber(serialNumber, 0, index);
    } else {
        // if the type is missing or unsupported,
        // don't record that the ID was used
        lightSourceIDs.remove(store.getInstrumentID(0));
    }
}

private void processDetectors(Element instrument) {
    NodeList detectors = getGrandchildren(instrument, "Detector");
    if (detectors != null) {
        HashSet<String> uniqueDetectors = new HashSet<String>();
        for (int i = 0; i < detectors.getLength(); i++) {
            Element detector = (Element) detectors.item(i);
            processDetector(detector, uniqueDetectors, i);
        }
    }
}

private void processDetector(Element detector, HashSet<String> uniqueDetectors, int originalIndex) {
    Element manufacturerNode = getFirstNode(detector, "Manufacturer");
    String manufacturer = getFirstNodeValue(manufacturerNode, "Manufacturer");
    String model = getFirstNodeValue(manufacturerNode, "Model");
    String serialNumber = getFirstNodeValue(manufacturerNode, "SerialNumber");
    String lotNumber = getFirstNodeValue(manufacturerNode, "LotNumber");

    String detectorID = detector.getAttribute("Id");
    if (detectorID.indexOf(' ') != -1) {
        detectorID = detectorID.replaceAll("\\s", "");
    }
    if (!detectorID.startsWith("Detector:")) {
        detectorID = "Detector:" + detectorID;
    }
    if (uniqueDetectors.contains(detectorID)) {
        return;
    }
    uniqueDetectors.add(detectorID);
    int detectorIndex = uniqueDetectors.size() - 1;

    detectorIDs.add(detectorID);
    store.setDetectorID(detectorID, 0, detectorIndex);
    store.setDetectorManufacturer(manufacturer, 0, detectorIndex);
    store.setDetectorModel(model, 0, detectorIndex);
    store.setDetectorSerialNumber(serialNumber, 0, detectorIndex);
    store.setDetectorLotNumber(lotNumber, 0, detectorIndex);

    processDetectorProperties(detector, detectorIndex);
}

private void processDetectorProperties(Element detector, int detectorIndex) {
    gain = getFirstNodeValue(detector, "Gain");
    if (gain != null && !gain.isEmpty()) {
        if (detectorIndex == 0 || detectorIndex >= gains.size()) {
            store.setDetectorGain(DataTools.parseDouble(gain), 0, detectorIndex);
        } else {
            store.setDetectorGain(
                DataTools.parseDouble(gains.get(detectorIndex)), 0,
                detectorIndex);
        }
    }

    String offset = getFirstNodeValue(detector, "Offset");
    if (offset != null && !offset.equals("")) {
        store.setDetectorOffset(Double.parseDouble(offset), 0, detectorIndex);
    }

    zoom = getFirstNodeValue(detector, "Zoom");
    if (zoom != null && !zoom.isEmpty()) {
        if (zoom.indexOf(',') != -1) {
            zoom = zoom.substring(0, zoom.indexOf(','));
        }
        store.setDetectorZoom(DataTools.parseDouble(zoom), 0, detectorIndex);
    }

    String ampGain = getFirstNodeValue(detector, "AmplificationGain");
    if (ampGain != null && !ampGain.equals("")) {
        store.setDetectorAmplificationGain(Double.parseDouble(ampGain), 0, detectorIndex);
    }

    String detectorType = getFirstNodeValue(detector, "Type");
    if (detectorType != null && !detectorType.equals("")) {
        store.setDetectorType(MetadataTools.getDetectorType(detectorType), 0, detectorIndex);
    }
}

private void processObjectives(Element instrument) throws FormatException {
    NodeList objectives = getGrandchildren(instrument, "Objective");
    parseObjectives(objectives);
}

private void processFilterSets(Element instrument) {
    NodeList filterSets = getGrandchildren(instrument, "FilterSet");
    if (filterSets != null) {
        for (int i = 0; i < filterSets.getLength(); i++) {
            Element filterSet = (Element) filterSets.item(i);
            processFilterSet(filterSet, i);
        }
    }
}

private void processFilterSet(Element filterSet, int index) {
    Element manufacturerNode = getFirstNode(filterSet, "Manufacturer");

    String manufacturer = getFirstNodeValue(manufacturerNode, "Manufacturer");
    String model = getFirstNodeValue(manufacturerNode, "Model");
    String serialNumber = getFirstNodeValue(manufacturerNode, "SerialNumber");
    String lotNumber = getFirstNodeValue(manufacturerNode, "LotNumber");

    String dichroicRef = getFirstNodeValue(filterSet, "DichroicRef");
    NodeList excitations = getGrandchildren(
        filterSet, "ExcitationFilters", "ExcitationFilterRef");
    NodeList emissions = getGrandchildren(filterSet, "EmissionFilters",
        "EmissionFilterRef");

    if (dichroicRef == null || dichroicRef.length() <= 0) {
        Element ref = getFirstNode(filterSet, "DichroicRef");
        if (ref != null) {
            dichroicRef = ref.getAttribute("Id");
        }
    }

    if (excitations == null) {
        excitations = filterSet.getElementsByTagName("ExcitationFilterRef");
    }

    if (emissions == null) {
        emissions = filterSet.getElementsByTagName("EmissionFilterRef");
    }

    if (dichroicRef != null || excitations != null || emissions != null) {
        store.setFilterSetID(filterSet.getAttribute("Id"), 0, index);
        store.setFilterSetManufacturer(manufacturer, 0, index);
        store.setFilterSetModel(model, 0, index);
        store.setFilterSetSerialNumber(serialNumber, 0, index);
        store.setFilterSetLotNumber(lotNumber, 0, index);
    }

    if (dichroicRef != null && dichroicRef.length() > 0) {
        store.setFilterSetDichroicRef(dichroicRef, 0, index);
    }

    processExcitationFilters(excitations, index);
    processEmissionFilters(emissions, index);
}

private void processExcitationFilters(NodeList excitations, int filterSetIndex) {
    if (excitations != null) {
        for (int ex = 0; ex < excitations.getLength(); ex++) {
            Element excitation = (Element) excitations.item(ex);
            String ref = excitation.getTextContent();
            if (ref == null || ref.length() <= 0) {
                ref = excitation.getAttribute("Id");
            }
            if (ref != null && ref.length() > 0) {
                store.setFilterSetExcitationFilterRef(ref, 0, filterSetIndex, ex);
            }
        }
    }
}

private void processEmissionFilters(NodeList emissions, int filterSetIndex) {
    if (emissions != null) {
        for (int em = 0; em < emissions.getLength(); em++) {
            Element emission = (Element) emissions.item(em);
            String ref = emission.getTextContent();
            if (ref == null || ref.length() <= 0) {
                ref = emission.getAttribute("Id");
            }
            if (ref != null && ref.length() > 0) {
                store.setFilterSetEmissionFilterRef(ref, 0, filterSetIndex, em);
            }
        }
    }
}

private void processFilters(Element instrument) {
    NodeList filters = getGrandchildren(instrument, "Filter");
    if (filters != null) {
        for (int i = 0; i < filters.getLength(); i++) {
            Element filter = (Element) filters.item(i);
            processFilter(filter, i);
        }
    }
}

private void processFilter(Element filter, int index) {
    Element manufacturerNode = getFirstNode(filter, "Manufacturer");

    String manufacturer = getFirstNodeValue(manufacturerNode, "Manufacturer");
    String model = getFirstNodeValue(manufacturerNode, "Model");
    String serialNumber = getFirstNodeValue(manufacturerNode, "SerialNumber");
    String lotNumber = getFirstNodeValue(manufacturerNode, "LotNumber");

    store.setFilterID(filter.getAttribute("Id"), 0, index);
    store.setFilterManufacturer(manufacturer, 0, index);
    store.setFilterModel(model, 0, index);
    store.setFilterSerialNumber(serialNumber, 0, index);
    store.setFilterLotNumber(lotNumber, 0, index);

    String filterType = getFirstNodeValue(filter, "Type");
    if (filterType != null) {
        store.setFilterType(MetadataTools.getFilterType(filterType), 0, index);
    }
    store.setFilterFilterWheel(
        getFirstNodeValue(filter, "FilterWheel"), 0, index);

    Element transmittance = getFirstNode(filter, "TransmittanceRange");
    processTransmittanceRange(transmittance, index);
}

private void processTransmittanceRange(Element transmittance, int filterIndex) {
    String cutIn = getFirstNodeValue(transmittance, "CutIn");
    String cutOut = getFirstNodeValue(transmittance, "CutOut");
    Double inWave = cutIn == null ? 0 : Double.parseDouble(cutIn);
    Double outWave = cutOut == null ? 0 : Double.parseDouble(cutOut);

    Length in = FormatTools.getCutIn(inWave);
    Length out = FormatTools.getCutOut(outWave);
    if (in != null) {
        store.setTransmittanceRangeCutIn(in, 0, filterIndex);
    }
    if (out != null) {
        store.setTransmittanceRangeCutOut(out, 0, filterIndex);
    }

    String inTolerance = getFirstNodeValue(transmittance, "CutInTolerance");
    String outTolerance = getFirstNodeValue(transmittance, "CutOutTolerance");

    if (inTolerance != null) {
        Double cutInTolerance = Double.parseDouble(inTolerance);
        store.setTransmittanceRangeCutInTolerance(
            new Length(cutInTolerance, UNITS.NANOMETER), 0, filterIndex);
    }

    if (outTolerance != null) {
        Double cutOutTolerance = Double.parseDouble(outTolerance);
        store.setTransmittanceRangeCutOutTolerance(
            new Length(cutOutTolerance, UNITS.NANOMETER), 0, filterIndex);
    }

    String transmittancePercent = getFirstNodeValue(transmittance, "Transmittance");
    if (transmittancePercent != null) {
        store.setTransmittanceRangeTransmittance(
            PercentFraction.valueOf(transmittancePercent), 0, filterIndex);
    }
}

private void processDichroics(Element instrument) {
    NodeList dichroics = getGrandchildren(instrument, "Dichroic");
    if (dichroics != null) {
        for (int i = 0; i < dichroics.getLength(); i++) {
            Element dichroic = (Element) dichroics.item(i);
            processDichroic(dichroic, i);
        }
    }
}

private void processDichroic(Element dichroic, int index) {
    Element manufacturerNode = getFirstNode(dichroic, "Manufacturer");

    String manufacturer = getFirstNodeValue(manufacturerNode, "Manufacturer");
    String model = getFirstNodeValue(manufacturerNode, "Model");
    String serialNumber = getFirstNodeValue(manufacturerNode, "SerialNumber");
    String lotNumber = getFirstNodeValue(manufacturerNode, "LotNumber");

    String dichroicID = dichroic.getAttribute("Id");

    store.setDichroicID("Dichroic:" + dichroicID, 0, index);
    store.setDichroicManufacturer(manufacturer, 0, index);
    store.setDichroicModel(model, 0, index);
    store.setDichroicSerialNumber(serialNumber, 0, index);
    store.setDichroicLotNumber(lotNumber, 0, index);
}

private void processDocumentInformation(Element information) {
    Element document = getFirstNode(information, "Document");
    if (document != null) {
        description = getFirstNodeValue(document, "Description");

        if (userName == null) {
            userName = getFirstNodeValue(document, "UserName");
        }

        imageName = getFirstNodeValue(document, "Name");
    }
}