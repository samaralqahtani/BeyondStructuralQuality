private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata m = core.get(0);

    parseGeneralProperties(root, m);
    parseLaserProperties(root);
    parseImageInfoProperties(root, m);
    parseAcquisitionProperties(root);
    
    // Clean up null channels
    channels.removeIf(Objects::isNull);
}

private void parseGeneralProperties(Element root, CoreMetadata m) throws FormatException {
    Element general = getFirstChild(root, "commonimage:general");
    if (general != null) {
        Element creationDate = getFirstChild(general, "base:creationDateTime");
        if (creationDate != null) {
            String date = creationDate.getTextContent();
            acquisitionDate = new Timestamp(date);
        }
    }
}

private void parseLaserProperties(Element root) {
    Element lsm = getFirstChild(root, "commonimage:lsm");
    if (lsm != null) {
        NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
        for (int i = 0; i < laserNodes.getLength(); i++) {
            Element laser = (Element) laserNodes.item(i);
            parseSingleLaser(laser);
        }
    }
}

private void parseSingleLaser(Element laser) {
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

private void parseImageInfoProperties(Element root, CoreMetadata m) throws FormatException {
    Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
    if (imageInfo != null) {
        parseImageDimensions(imageInfo, m);
        parseAxes(imageInfo);
        parseChannels(imageInfo);
    }
}

private void parseImageDimensions(Element imageInfo, CoreMetadata m) {
    Element width = getFirstChild(imageInfo, "commonimage:width");
    Element height = getFirstChild(imageInfo, "commonimage:height");

    if (width != null && getSizeX() == 0) {
        m.sizeX = Integer.parseInt(width.getTextContent());
    }
    if (height != null && getSizeY() == 0) {
        m.sizeY = Integer.parseInt(height.getTextContent());
    }
}

private void parseAxes(Element imageInfo) {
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
        Channel c = new Channel();
        Element channelNode = (Element) channelNodes.item(i);
        parseSingleChannel(channelNode, c, i);
    }
}

private void parseSingleChannel(Element channelNode, Channel c, int index) throws FormatException {
    c.id = channelNode.getAttribute("id");
    int channelIndex = Integer.parseInt(channelNode.getAttribute("order")) - 1;

    parseChannelBasicInfo(channelNode, c);
    parseChannelWavelengths(channelNode, c);
    parseChannelImageDefinition(channelNode, c);
    parseChannelPhysicalSizes(channelNode, c);
    parseChannelElements(channelNode, c, channelIndex);
}

private void parseChannelBasicInfo(Element channelNode, Channel c) {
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

private void parseChannelWavelengths(Element channelNode, Channel c) {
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

private void parseChannelImageDefinition(Element channelNode, Channel c) {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        Element depth = getFirstChild(imageDefinition, "commonphase:depth");
        Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
        Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

        boolean rgb = colorType != null && 
            colorType.getTextContent().trim().equalsIgnoreCase("RGB");

        parseImageDepth(depth, bitCount, rgb);
    }
}

private void parseImageDepth(Element depth, Element bitCount, boolean rgb) {
    CoreMetadata m = core.get(0);
    
    if (depth != null) {
        int bytes = Integer.parseInt(depth.getTextContent());
        if (rgb) {
            bytes /= 3;
        }
        m.pixelType = FormatTools.pixelTypeFromBytes(bytes, false, false);
    }
    if (bitCount != null) {
        m.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
        if (rgb) {
            m.bitsPerPixel /= 3;
        }
    }
}

private void parseChannelPhysicalSizes(Element channelNode, Channel c) {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");
    
    if (length != null) {
        parseXYZPhysicalSizes(length, pixelUnit);
    }
}

private void parseXYZPhysicalSizes(Element length, Element pixelUnit) {
    parseXPhysicalSize(length, pixelUnit);
    parseYPhysicalSize(length, pixelUnit);
    parseZPhysicalSize(length, pixelUnit);
}

private void parseXPhysicalSize(Element length, Element pixelUnit) {
    Element xLength = getFirstChild(length, "commonparam:x");
    Element xUnit = getFirstChild(pixelUnit, "commonphase:x");

    if (xLength != null) {
        Double x = DataTools.parseDouble(xLength.getTextContent());
        String unit = xUnit != null ? xUnit.getTextContent() : null;
        physicalSizeX = FormatTools.getPhysicalSize(x, unit);
    }
}

private void parseYPhysicalSize(Element length, Element pixelUnit) {
    Element yLength = getFirstChild(length, "commonparam:y");
    Element yUnit = getFirstChild(pixelUnit, "commonphase:y");

    if (yLength != null) {
        Double y = DataTools.parseDouble(yLength.getTextContent());
        String unit = yUnit != null ? yUnit.getTextContent() : null;
        physicalSizeY = FormatTools.getPhysicalSize(y, unit);
    }
}

private void parseZPhysicalSize(Element length, Element pixelUnit) {
    Element zLength = getFirstChild(length, "commonparam:z");
    Element zUnit = getFirstChild(pixelUnit, "commonphase:z");

    if (zLength != null) {
        Double z = DataTools.parseDouble(zLength.getTextContent());
        String unit = zUnit != null ? zUnit.getTextContent() : null;
        physicalSizeZ = FormatTools.getPhysicalSize(z, unit);
    }
}

private void parseChannelElements(Element channelNode, Channel c, int index) {
    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    if (elementChannels.getLength() > 0) {
        parseElementChannels(elementChannels, c, index);
    } else {
        insertChannel(index, c);
    }
}

private void parseElementChannels(NodeList elementChannels, Channel c, int index) {
    for (int ec = 0; ec < elementChannels.getLength(); ec++) {
        Element component = (Element) elementChannels.item(ec);
        Channel componentChannel = new Channel(c);
        parseComponentChannel(component, componentChannel, index, ec);
    }
}

private void parseComponentChannel(Element component, Channel componentChannel, int index, int ec) {
    componentChannel.id = component.getAttribute("id");
    int componentIndex = Integer.parseInt(component.getAttribute("order")) - 1;

    Element componentName = getFirstChild(component, "commonphase:name");
    if (componentName != null) {
        componentChannel.name += " - " + componentName.getTextContent();
    }

    int totalIndex = index * 3 + componentIndex;
    insertChannel(totalIndex, componentChannel);
}

private void parseAcquisitionProperties(Element root) throws FormatException {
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

private void parseMicroscopeConfiguration(Element acquisition) {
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

private void parseObjectiveLens(Element lens) {
    Objective objective = new Objective();
    populateObjectiveDetails(lens, objective);
    objectives.add(objective);
}

private void populateObjectiveDetails(Element lens, Objective objective) {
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
}

private void parseImagingParameters(Element acquisition) {
    Element imagingParam = getFirstChild(acquisition, "commonimage:imagingParam");
    if (imagingParam == null) {
        imagingParam = getFirstChild(acquisition, "lsmimage:imagingParam");
    }

    if (imagingParam != null) {
        parseImagingAxes(imagingParam);
        parsePMTs(imagingParam);
        parseMainLasers(imagingParam);
        parseResolution(imagingParam);
        parseFrameIntervals(imagingParam);
    }
}

private void parseImagingAxes(Element imagingParam) {
    NodeList axes = imagingParam.getElementsByTagName("commonparam:axis");
    if (axes != null) {
        for (int i = 0; i < axes.getLength(); i++) {
            Element dimensionAxis = (Element) axes.item(i);
            if (shouldParseAxis(dimensionAxis)) {
                parseAxis(dimensionAxis);
            }
        }
    }
}

private boolean shouldParseAxis(Element dimensionAxis) {
    return dimensionAxis.hasAttribute("enable") &&
           dimensionAxis.getAttribute("enable").equals("true") &&
           (!dimensionAxis.hasAttribute("paramEnable") ||
            dimensionAxis.getAttribute("paramEnable").equals("true"));
}

private void parsePMTs(Element imagingParam) {
    NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
    if (pmts != null) {
        for (int i = 0; i < pmts.getLength(); i++) {
            parseSinglePMT((Element) pmts.item(i));
        }
    }
}

private void parseSinglePMT(Element pmt) {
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

private void parseMainLasers(Element imagingParam) {
    NodeList mainLasers = imagingParam.getElementsByTagName("lsmparam:mainLaser");
    if (mainLasers != null) {
        for (int i = 0; i < mainLasers.getLength(); i++) {
            parseSingleMainLaser((Element) mainLasers.item(i));
        }
    }
}

private void parseSingleMainLaser(Element mainLaser) {
    String id = mainLaser.getAttribute("laserDataId");
    Laser currentLaser = findLaserById(id);
    
    if (currentLaser == null) {
        return;
    }

    currentLaser.dataId = id;
    parseLaserPowerAndTransmissivity(mainLaser, currentLaser);
}

private Laser findLaserById(String id) {
    return lasers.stream()
                 .filter(laser -> id.startsWith(laser.id))
                 .findFirst()
                 .orElse(null);
}

private void parseLaserPowerAndTransmissivity(Element mainLaser, Laser currentLaser) {
    Element power = getFirstChild(mainLaser, "commonparam:power");
    Element transmissivity = getFirstChild(mainLaser, "commonparam:transmissivity");

    if (power != null) {
        currentLaser.power = DataTools.parseDouble(power.getTextContent());
    }
    if (transmissivity != null) {
        currentLaser.transmissivity = DataTools.parseDouble(transmissivity.getTextContent());
    }
}

private void parseResolution(Element imagingParam) {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        parseResolutionXYZ(resolution);
    }
}

private void parseResolutionXYZ(Element resolution) {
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

private void parseFrameIntervals(Element imagingParam) {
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

private void parseConfigurationAndScanners(Element acquisition) {
    Element configuration = getFirstChild(acquisition, "commonimage:configuration");
    NodeList scanners = acquisition.getElementsByTagName("lsmimage:scannerSettings");
    
    if (configuration != null && scanners != null) {
        parseScannerSettings(configuration, scanners);
    }
}

private void parseScannerSettings(Element configuration, NodeList scanners) {
    Element usedScanner = getFirstChild(configuration, "lsmimage:scannerType");
    if (usedScanner != null) {
        String scannerType = usedScanner.getTextContent();
        findAndParseMatchingScanner(scannerType, scanners);
    }
}

private void findAndParseMatchingScanner(String scannerType, NodeList scanners) {
    for (int i = 0; i < scanners.getLength(); i++) {
        Element scanner = (Element) scanners.item(i);
        if (scannerType.equals(scanner.getAttribute("type"))) {
            parseScannerSpeed(scanner);
        }
    }
}

private void parseScannerSpeed(Element scanner) {
    Element speed = getFirstChild(getFirstChild(scanner, "lsmimage:param"), "lsmparam:speed");
    speed = getFirstChild(speed, "commonparam:speedInformation");
    Element seriesInterval = getFirstChild(speed, "commonparam:seriesInterval");

    if (seriesInterval != null && tStep == null) {
        tStep = DataTools.parseDouble(seriesInterval.getTextContent());
    }
}

private void parseImagingLasers(Element acquisition) {
    NodeList imagingMainLasers = acquisition.getElementsByTagName("lsmimage:imagingMainLaser");
    if (imagingMainLasers != null) {
        for (int i = 0; i < imagingMainLasers.getLength(); i++) {
            parseSingleImagingLaser((Element) imagingMainLasers.item(i));
        }
    }
}

private void parseSingleImagingLaser(Element mainLaser) {
    String id = mainLaser.getAttribute("id");
    String enable = mainLaser.getAttribute("enable");

    if ("true".equals(enable)) {
        Element wavelength = getFirstChild(mainLaser, "commonimage:wavelength");
        if (wavelength != null) {
            updateLaserWavelength(id, wavelength);
        }
    }
}

private void updateLaserWavelength(String id, Element wavelength) {
    for (Laser l : lasers) {
        if (id.equals(l.dataId)) {
            l.wavelength = DataTools.parseDouble(wavelength.getTextContent());
        }
    }
}

private void parseChannelLinkages(Element acquisition) throws FormatException {
    NodeList channelLinkages = acquisition.getElementsByTagName("commonphase:channel");

    if (pixelBlocks.size() > 0) {
        cleanChannelsWithoutPixelBlocks();
        
        boolean appendChannels = channels.size() == 0;
        if (channelLinkages != null && channelLinkages.getLength() > 0) {
            parseChannelLinkageItems(channelLinkages, appendChannels);
        } else {
            parseLegacyChannelLinkages(acquisition, appendChannels);
        }

        // Clean up null channels again
        channels.removeIf(Objects::isNull);
    }
}

private void cleanChannelsWithoutPixelBlocks() {
    channels.removeIf(channel -> !hasAssociatedPixelBlock(channel));
}

private boolean hasAssociatedPixelBlock(Channel channel) {
    String id = channel.id;
    return pixelBlocks.keySet().stream()
                      .anyMatch(uid -> uid.indexOf(id) >= 0);
}

private void parseChannelLinkageItems(NodeList channelLinkages, boolean appendChannels) throws FormatException {
    for (int i = 0; i < channelLinkages.getLength(); i++) {
        Element channel = (Element) channelLinkages.item(i);
        parseChannel(channel, appendChannels);
    }
}

private void parseLegacyChannelLinkages(Element acquisition, boolean appendChannels) throws FormatException {
    NodeList channelLinkages = acquisition.getElementsByTagName("lsmimage:channel");
    for (int i = 0; i < channelLinkages.getLength(); i++) {
        Element channel = (Element) channelLinkages.item(i);
        parseChannel(channel, appendChannels);
    }
}