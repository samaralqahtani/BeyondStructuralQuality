private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata m = core.get(0);

    try {
        parseGeneralSection(root, m);
        parseLaserSection(root);
        parseImageInfoSection(root, m);
        parseAcquisitionSection(root);
    } catch (NumberFormatException e) {
        throw new FormatException("Failed to parse numeric value", e);
    }

    cleanupChannels();
}

private void parseGeneralSection(Element root, CoreMetadata m) throws FormatException {
    Element general = getFirstChild(root, "commonimage:general");
    if (general != null) {
        Element creationDate = getFirstChild(general, "base:creationDateTime");
        if (creationDate != null) {
            String date = creationDate.getTextContent();
            acquisitionDate = new Timestamp(date);
        }
    }
}

private void parseLaserSection(Element root) throws FormatException {
    Element lsm = getFirstChild(root, "commonimage:lsm");
    if (lsm != null) {
        NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
        for (int i = 0; i < laserNodes.getLength(); i++) {
            Element laser = (Element) laserNodes.item(i);
            Element idNode = getFirstChild(laser, "commonimage:id");
            Element nameNode = getFirstChild(laser, "commonimage:name");
            Laser l = new Laser();
            if (idNode != null) {
                l.id = idNode.getTextContent();
            }
            if (nameNode != null) {
                l.name = nameNode.getTextContent();
            }
            lasers.add(l);
        }
    }
}

private void parseImageInfoSection(Element root, CoreMetadata m) throws FormatException {
    Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
    if (imageInfo != null) {
        parseImageDimensions(imageInfo, m);
        parseAxes(imageInfo);
        parseChannels(imageInfo);
    }
}

private void parseImageDimensions(Element imageInfo, CoreMetadata m) throws FormatException {
    Element width = getFirstChild(imageInfo, "commonimage:width");
    Element height = getFirstChild(imageInfo, "commonimage:height");

    if (width != null && getSizeX() == 0) {
        m.sizeX = Integer.parseInt(width.getTextContent());
    }
    if (height != null && getSizeY() == 0) {
        m.sizeY = Integer.parseInt(height.getTextContent());
    }
}

private void parseAxes(Element imageInfo) throws FormatException {
    NodeList axisNodes = imageInfo.getElementsByTagName("commonimage:axis");
    if (axisNodes != null) {
        for (int i = 0; i < axisNodes.getLength(); i++) {
            parseAxis((Element) axisNodes.item(i));
        }
    }
}

private void parseChannels(Element imageInfo) throws FormatException {
    NodeList channelNodes = imageInfo.getElementsByTagName("commonphase:channel");
    for (int i = 0; i < channelNodes.getLength(); i++) {
        parseSingleChannel((Element) channelNodes.item(i));
    }
}

private void parseSingleChannel(Element channelNode) throws FormatException {
    Channel c = new Channel();
    c.id = channelNode.getAttribute("id");
    int index = Integer.parseInt(channelNode.getAttribute("order")) - 1;

    parseChannelBasicInfo(channelNode, c);
    parseChannelWavelengths(channelNode, c);
    parseChannelImageDefinition(channelNode, c);
    parseChannelPhysicalSizes(channelNode, c);
    parseChannelElementChannels(channelNode, c, index);
}

private void parseChannelBasicInfo(Element channelNode, Channel c) throws FormatException {
    Element name = getFirstChild(channelNode, "commonphase:name");
    if (name != null) {
        c.name = name.getTextContent();
    }

    Element pinhole = getFirstChild(channelNode, "fvCommonphase:pinholeDiameter");
    if (pinhole != null) {
        Double pinholeSize = DataTools.parseDouble(pinhole.getTextContent());
        if (pinholeSize != null) {
            c.pinhole = new Length(pinholeSize, UNITS.MICROMETER);
        }
    }
}

private void parseChannelWavelengths(Element channelNode, Channel c) throws FormatException {
    Element startWavelength = getFirstChild(channelNode, "opticalelement:startWavelength");
    Element endWavelength = getFirstChild(channelNode, "opticalelement:endWavelength");
    
    if (startWavelength != null) {
        Double wave = DataTools.parseDouble(startWavelength.getTextContent());
        if (wave != null) {
            c.excitation = FormatTools.getExcitationWavelength(wave);
        }
    }
    if (endWavelength != null) {
        Double wave = DataTools.parseDouble(endWavelength.getTextContent());
        if (wave != null) {
            c.emission = FormatTools.getEmissionWavelength(wave);
        }
    }
}

private void parseChannelImageDefinition(Element channelNode, Channel c) throws FormatException {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        Element depth = getFirstChild(imageDefinition, "commonphase:depth");
        Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
        Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

        boolean rgb = colorType != null && 
            colorType.getTextContent().trim().equalsIgnoreCase("RGB");

        parseImageDepth(depth, rgb);
        parseBitCount(bitCount, rgb);
    }
}

private void parseImageDepth(Element depth, boolean rgb) throws FormatException {
    if (depth != null) {
        CoreMetadata m = core.get(0);
        int bytes = Integer.parseInt(depth.getTextContent());
        if (rgb) {
            bytes /= 3;
        }
        m.pixelType = FormatTools.pixelTypeFromBytes(bytes, false, false);
    }
}

private void parseBitCount(Element bitCount, boolean rgb) throws FormatException {
    if (bitCount != null) {
        CoreMetadata m = core.get(0);
        m.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
        if (rgb) {
            m.bitsPerPixel /= 3;
        }
    }
}

private void parseChannelPhysicalSizes(Element channelNode, Channel c) throws FormatException {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");
    
    if (length != null) {
        parseXDimension(length, pixelUnit);
        parseYDimension(length, pixelUnit);
        parseZDimension(length, pixelUnit);
    }
}

private void parseXDimension(Element length, Element pixelUnit) throws FormatException {
    Element xLength = getFirstChild(length, "commonparam:x");
    Element xUnit = getFirstChild(pixelUnit, "commonphase:x");

    if (xLength != null) {
        Double x = DataTools.parseDouble(xLength.getTextContent());
        String unit = xUnit != null ? xUnit.getTextContent() : null;
        physicalSizeX = FormatTools.getPhysicalSize(x, unit);
    }
}

private void parseYDimension(Element length, Element pixelUnit) throws FormatException {
    Element yLength = getFirstChild(length, "commonparam:y");
    Element yUnit = getFirstChild(pixelUnit, "commonphase:y");

    if (yLength != null) {
        Double y = DataTools.parseDouble(yLength.getTextContent());
        String unit = yUnit != null ? yUnit.getTextContent() : null;
        physicalSizeY = FormatTools.getPhysicalSize(y, unit);
    }
}

private void parseZDimension(Element length, Element pixelUnit) throws FormatException {
    Element zLength = getFirstChild(length, "commonparam:z");
    Element zUnit = getFirstChild(pixelUnit, "commonphase:z");

    if (zLength != null) {
        Double z = DataTools.parseDouble(zLength.getTextContent());
        String unit = zUnit != null ? zUnit.getTextContent() : null;
        physicalSizeZ = FormatTools.getPhysicalSize(z, unit);
    }
}

private void parseChannelElementChannels(Element channelNode, Channel c, int index) throws FormatException {
    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    if (elementChannels.getLength() > 0) {
        parseElementChannels(elementChannels, c, index);
    } else {
        insertChannel(index, c);
    }
}

private void parseElementChannels(NodeList elementChannels, Channel c, int index) throws FormatException {
    for (int ec = 0; ec < elementChannels.getLength(); ec++) {
        Element component = (Element) elementChannels.item(ec);
        Channel componentChannel = new Channel(c);

        componentChannel.id = component.getAttribute("id");
        int componentIndex = Integer.parseInt(component.getAttribute("order")) - 1;

        Element componentName = getFirstChild(component, "commonphase:name");
        if (componentName != null) {
            componentChannel.name += " - " + componentName.getTextContent();
        }

        int totalIndex = index * 3 + componentIndex;
        insertChannel(totalIndex, componentChannel);
    }
}

private void parseAcquisitionSection(Element root) throws FormatException {
    Element acquisition = getFirstChild(root, "commonimage:acquisition");
    if (acquisition == null) {
        acquisition = getFirstChild(root, "lsmimage:acquisition");
    }
    
    if (acquisition != null) {
        parseMicroscopeConfiguration(acquisition);
        parseImagingParameters(acquisition);
        parseConfigurationAndScanners(acquisition);
        parseImagingLasers(acquisition);
        parseChannelLinkages(acquisition);
    }
}

private void parseMicroscopeConfiguration(Element acquisition) throws FormatException {
    Element microscopeConfiguration = getFirstChild(acquisition, "commonimage:microscopeConfiguration");
    if (microscopeConfiguration != null) {
        NodeList objectiveLenses = microscopeConfiguration.getElementsByTagName("commonimage:objectiveLens");
        if (objectiveLenses != null) {
            for (int i = 0; i < objectiveLenses.getLength(); i++) {
                parseObjectiveLens((Element) objectiveLenses.item(i));
            }
        }
    }
}

private void parseObjectiveLens(Element lens) throws FormatException {
    Objective objective = new Objective();

    Element lensName = getFirstChild(lens, "opticalelement:displayName");
    Element magnification = getFirstChild(lens, "opticalelement:magnification");
    Element na = getFirstChild(lens, "opticalelement:naValue");
    Element wd = getFirstChild(lens, "opticalelement:wdValue");
    Element refraction = getFirstChild(lens, "opticalelement:refraction");
    Element immersion = getFirstChild(lens, "opticalelement:immersion");

    if (lensName != null) {
        objective.name = lensName.getTextContent();
    }
    if (magnification != null) {
        objective.magnification = DataTools.parseDouble(magnification.getTextContent());
    }
    if (na != null) {
        objective.na = DataTools.parseDouble(na.getTextContent());
    }
    if (wd != null) {
        objective.wd = DataTools.parseDouble(wd.getTextContent());
    }
    if (refraction != null) {
        objective.ri = DataTools.parseDouble(refraction.getTextContent());
    }
    if (immersion != null) {
        objective.immersion = MetadataTools.getImmersion(immersion.getTextContent());
    }

    objectives.add(objective);
}

private void parseImagingParameters(Element acquisition) throws FormatException {
    Element imagingParam = getFirstChild(acquisition, "commonimage:imagingParam");
    if (imagingParam == null) {
        imagingParam = getFirstChild(acquisition, "lsmimage:imagingParam");
    }

    if (imagingParam != null) {
        parseImagingAxes(imagingParam);
        parsePMTs(imagingParam);
        parseMainLasers(imagingParam);
        parsePixelResolution(imagingParam);
        parseFrameIntervals(imagingParam);
    }
}

private void parseImagingAxes(Element imagingParam) throws FormatException {
    NodeList axes = imagingParam.getElementsByTagName("commonparam:axis");
    if (axes != null) {
        for (int i = 0; i < axes.getLength(); i++) {
            Element dimensionAxis = (Element) axes.item(i);
            if (dimensionAxis.hasAttribute("enable") &&
                dimensionAxis.getAttribute("enable").equals("true") &&
                (!dimensionAxis.hasAttribute("paramEnable") ||
                dimensionAxis.getAttribute("paramEnable").equals("true"))) {
                parseAxis(dimensionAxis);
            }
        }
    }
}

private void parsePMTs(Element imagingParam) throws FormatException {
    NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
    if (pmts != null) {
        for (int i = 0; i < pmts.getLength(); i++) {
            parseSinglePMT((Element) pmts.item(i));
        }
    }
}

private void parseSinglePMT(Element pmt) throws FormatException {
    Detector detector = new Detector();
    detector.id = pmt.getAttribute("detectorId");
    detector.channelId = pmt.getAttribute("channelId");

    Element voltage = getFirstChild(pmt, "lsmparam:voltage");
    Element offset = getFirstChild(pmt, "lsmparam:offset");
    Element gain = getFirstChild(pmt, "lsmparam:gain");

    if (voltage != null) {
        detector.voltage = DataTools.parseDouble(voltage.getTextContent());
    }
    if (offset != null) {
        detector.offset = DataTools.parseDouble(offset.getTextContent());
    }
    if (gain != null) {
        detector.gain = DataTools.parseDouble(gain.getTextContent());
    }

    detectors.add(detector);
}

private void parseMainLasers(Element imagingParam) throws FormatException {
    NodeList mainLasers = imagingParam.getElementsByTagName("lsmparam:mainLaser");
    if (mainLasers != null) {
        for (int i = 0; i < mainLasers.getLength(); i++) {
            parseMainLaser((Element) mainLasers.item(i));
        }
    }
}

private void parseMainLaser(Element mainLaser) throws FormatException {
    String id = mainLaser.getAttribute("laserDataId");
    Laser currentLaser = findLaserById(id);
    if (currentLaser == null) {
        return;
    }

    currentLaser.dataId = id;

    Element power = getFirstChild(mainLaser, "commonparam:power");
    Element transmissivity = getFirstChild(mainLaser, "commonparam:transmissivity");

    if (power != null) {
        currentLaser.power = DataTools.parseDouble(power.getTextContent());
    }
    if (transmissivity != null) {
        currentLaser.transmissivity = DataTools.parseDouble(transmissivity.getTextContent());
    }
}

private Laser findLaserById(String id) {
    for (Laser laser : lasers) {
        if (id.startsWith(laser.id)) {
            return laser;
        }
    }
    return null;
}

private void parsePixelResolution(Element imagingParam) throws FormatException {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        parseResolutionDimensions(resolution);
    }
}

private void parseResolutionDimensions(Element resolution) throws FormatException {
    Element x = getFirstChild(resolution, "commonparam:x");
    Element y = getFirstChild(resolution, "commonparam:y");
    Element z = getFirstChild(resolution, "commonparam:z");

    if (x != null && physicalSizeX == null) {
        Double xValue = DataTools.parseDouble(x.getTextContent());
        physicalSizeX = FormatTools.getPhysicalSize(xValue, null);
    }
    if (y != null && physicalSizeY == null) {
        Double yValue = DataTools.parseDouble(y.getTextContent());
        physicalSizeY = FormatTools.getPhysicalSize(yValue, null);
    }
    if (z != null && physicalSizeZ == null) {
        Double zValue = DataTools.parseDouble(z.getTextContent());
        physicalSizeZ = FormatTools.getPhysicalSize(zValue, null);
    }
}

private void parseFrameIntervals(Element imagingParam) throws FormatException {
    Element frameInterval = getFirstChild(imagingParam, "fvCommonparam:specifiedFrameInterval");
    if (frameInterval != null) {
        Element frameCount = getFirstChild(frameInterval, "commonparam:frameCount");
        Element interval = getFirstChild(frameInterval, "commonparam:interval");
        if (frameCount != null && interval != null) {
            timestampAdjustments.put(
                Integer.parseInt(frameCount.getTextContent()), 
                DataTools.parseDouble(interval.getTextContent())
            );
        }
    }
}

private void parseConfigurationAndScanners(Element acquisition) throws FormatException {
    Element configuration = getFirstChild(acquisition, "commonimage:configuration");
    NodeList scanners = acquisition.getElementsByTagName("lsmimage:scannerSettings");
    
    if (configuration != null && scanners != null) {
        Element usedScanner = getFirstChild(configuration, "lsmimage:scannerType");
        if (usedScanner != null) {
            parseScannerSettings(scanners, usedScanner.getTextContent());
        }
    }
}

private void parseScannerSettings(NodeList scanners, String scannerType) throws FormatException {
    for (int i = 0; i < scanners.getLength(); i++) {
        Element scanner = (Element) scanners.item(i);
        if (scannerType.equals(scanner.getAttribute("type"))) {
            parseScannerSpeed(scanner);
        }
    }
}

private void parseScannerSpeed(Element scanner) throws FormatException {
    Element speed = getFirstChild(getFirstChild(scanner, "lsmimage:param"), "lsmparam:speed");
    if (speed != null) {
        speed = getFirstChild(speed, "commonparam:speedInformation");
        Element seriesInterval = getFirstChild(speed, "commonparam:seriesInterval");

        if (seriesInterval != null && tStep == null) {
            tStep = DataTools.parseDouble(seriesInterval.getTextContent());
        }
    }
}

private void parseImagingLasers(Element acquisition) throws FormatException {
    NodeList imagingMainLasers = acquisition.getElementsByTagName("lsmimage:imagingMainLaser");
    if (imagingMainLasers != null) {
        for (int i = 0; i < imagingMainLasers.getLength(); i++) {
            parseImagingMainLaser((Element) imagingMainLasers.item(i));
        }
    }
}

private void parseImagingMainLaser(Element mainLaser) throws FormatException {
    String id = mainLaser.getAttribute("id");
    String enable = mainLaser.getAttribute("enable");

    if ("true".equals(enable)) {
        Element wavelength = getFirstChild(mainLaser, "commonimage:wavelength");
        if (wavelength != null) {
            updateLaserWavelength(id, wavelength.getTextContent());
        }
    }
}

private void updateLaserWavelength(String id, String wavelengthText) throws FormatException {
    Double wavelength = DataTools.parseDouble(wavelengthText);
    if (wavelength != null) {
        for (Laser l : lasers) {
            if (id.equals(l.dataId)) {
                l.wavelength = wavelength;
            }
        }
    }
}

private void parseChannelLinkages(Element acquisition) throws FormatException {
    NodeList channelLinkages = acquisition.getElementsByTagName("commonphase:channel");

    if (pixelBlocks.size() > 0) {
        validateExistingChannels();
        
        boolean appendChannels = channels.size() == 0;
        if (channelLinkages != null && channelLinkages.getLength() > 0) {
            parseChannelElements(channelLinkages, appendChannels);
        } else {
            parseLegacyChannelElements(acquisition, appendChannels);
        }
        
        // Clean up null channels after parsing
        for (int i = 0; i < channels.size(); i++) {
            if (channels.get(i) == null) {
                channels.remove(i);
                i--;
            }
        }
    }
}

private void validateExistingChannels() throws FormatException {
    for (int c = 0; c < channels.size(); c++) {
        String id = channels.get(c).id;
        boolean hasUID = false;
        for (String uid : pixelBlocks.keySet()) {
            if (uid.indexOf(id) >= 0) {
                hasUID = true;
                break;
            }
        }
        if (!hasUID) {
            channels.remove(c);
            c--;
        }
    }
}

private void parseChannelElements(NodeList channelLinkages, boolean appendChannels) throws FormatException {
    for (int i = 0; i < channelLinkages.getLength(); i++) {
        Element channel = (Element) channelLinkages.item(i);
        parseChannel(channel, appendChannels);
    }
}

private void parseLegacyChannelElements(Element acquisition, boolean appendChannels) throws FormatException {
    NodeList channelLinkages = acquisition.getElementsByTagName("lsmimage:channel");
    for (int i = 0; i < channelLinkages.getLength(); i++) {
        Element channel = (Element) channelLinkages.item(i);
        parseChannel(channel, appendChannels);
    }
}

private void cleanupChannels() throws FormatException {
    for (int i = 0; i < channels.size(); i++) {
        if (channels.get(i) == null) {
            channels.remove(i);
            i--;
        }
    }
}