private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata metadata = core.get(0);

    parseGeneralProperties(root);
    parseLsmProperties(root);
    parseImageInfo(root, metadata);
    parseAcquisitionProperties(root);
    cleanUpChannels();
}

private void parseGeneralProperties(Element root) {
    Element general = getFirstChild(root, "commonimage:general");
    if (general != null) {
        Element creationDate = getFirstChild(general, "base:creationDateTime");
        if (creationDate != null) {
            acquisitionDate = new Timestamp(creationDate.getTextContent());
        }
    }
}

private void parseLsmProperties(Element root) {
    Element lsm = getFirstChild(root, "commonimage:lsm");
    if (lsm != null) {
        NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
        for (int i = 0; i < laserNodes.getLength(); i++) {
            Element laser = (Element) laserNodes.item(i);
            Laser l = new Laser();
            l.id = getTextContent(getFirstChild(laser, "commonimage:id"));
            l.name = getTextContent(getFirstChild(laser, "commonimage:name"));
            lasers.add(l);
        }
    }
}

private void parseImageInfo(Element root, CoreMetadata metadata) {
    Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
    if (imageInfo != null) {
        parseImageDimensions(imageInfo, metadata);
        parseAxes(imageInfo);
        parseChannels(imageInfo, metadata);
    }
}

private void parseImageDimensions(Element imageInfo, CoreMetadata metadata) {
    Element width = getFirstChild(imageInfo, "commonimage:width");
    Element height = getFirstChild(imageInfo, "commonimage:height");

    if (width != null && getSizeX() == 0) {
        metadata.sizeX = Integer.parseInt(width.getTextContent());
    }
    if (height != null && getSizeY() == 0) {
        metadata.sizeY = Integer.parseInt(height.getTextContent());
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

private void parseChannels(Element imageInfo, CoreMetadata metadata) {
    NodeList channelNodes = imageInfo.getElementsByTagName("commonphase:channel");
    for (int i = 0; i < channelNodes.getLength(); i++) {
        Element channelNode = (Element) channelNodes.item(i);
        Channel channel = parseChannelNode(channelNode, metadata);
        handleElementChannels(channelNode, channel);
    }
}

private Channel parseChannelNode(Element channelNode, CoreMetadata metadata) {
    Channel channel = new Channel();
    channel.id = channelNode.getAttribute("id");
    int index = Integer.parseInt(channelNode.getAttribute("order")) - 1;

    channel.name = getTextContent(getFirstChild(channelNode, "commonphase:name"));
    parsePinhole(channelNode, channel);
    parseWavelengths(channelNode, channel);
    parseImageDefinition(channelNode, metadata);
    parsePhysicalSizes(channelNode);

    insertChannel(index, channel);
    return channel;
}

private void parsePinhole(Element channelNode, Channel channel) {
    Element pinhole = getFirstChild(channelNode, "fvCommonphase:pinholeDiameter");
    if (pinhole != null) {
        Double pinholeSize = DataTools.parseDouble(pinhole.getTextContent());
        if (pinholeSize != null) {
            channel.pinhole = new Length(pinholeSize, UNITS.MICROMETER);
        }
    }
}

private void parseWavelengths(Element channelNode, Channel channel) {
    Element startWavelength = getFirstChild(channelNode, "opticalelement:startWavelength");
    Element endWavelength = getFirstChild(channelNode, "opticalelement:endWavelength");

    if (startWavelength != null) {
        channel.excitation = parseWavelength(startWavelength);
    }
    if (endWavelength != null) {
        channel.emission = parseWavelength(endWavelength);
    }
}

private Double parseWavelength(Element wavelengthElement) {
    Double wave = DataTools.parseDouble(wavelengthElement.getTextContent());
    return wave != null ? FormatTools.getExcitationWavelength(wave) : null;
}

private void parseImageDefinition(Element channelNode, CoreMetadata metadata) {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        parsePixelType(imageDefinition, metadata);
        parseBitsPerPixel(imageDefinition, metadata);
    }
}

private void parsePixelType(Element imageDefinition, CoreMetadata metadata) {
    Element depth = getFirstChild(imageDefinition, "commonphase:depth");
    Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

    boolean isRgb = colorType != null && colorType.getTextContent().trim().equalsIgnoreCase("RGB");
    if (depth != null) {
        int bytes = Integer.parseInt(depth.getTextContent());
        if (isRgb) bytes /= 3;
        metadata.pixelType = FormatTools.pixelTypeFromBytes(bytes, false, false);
    }
}

private void parseBitsPerPixel(Element imageDefinition, CoreMetadata metadata) {
    Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
    Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

    boolean isRgb = colorType != null && colorType.getTextContent().trim().equalsIgnoreCase("RGB");
    if (bitCount != null) {
        metadata.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
        if (isRgb) metadata.bitsPerPixel /= 3;
    }
}

private void parsePhysicalSizes(Element channelNode) {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");

    if (length != null) {
        physicalSizeX = parsePhysicalSize(length, pixelUnit, "x");
        physicalSizeY = parsePhysicalSize(length, pixelUnit, "y");
        physicalSizeZ = parsePhysicalSize(length, pixelUnit, "z");
    }
}

private Length parsePhysicalSize(Element length, Element pixelUnit, String axis) {
    Element axisLength = getFirstChild(length, "commonparam:" + axis);
    Element axisUnit = getFirstChild(pixelUnit, "commonphase:" + axis);

    if (axisLength != null) {
        Double value = DataTools.parseDouble(axisLength.getTextContent());
        String unit = axisUnit != null ? axisUnit.getTextContent() : null;
        return FormatTools.getPhysicalSize(value, unit);
    }
    return null;
}

private void handleElementChannels(Element channelNode, Channel channel) {
    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    if (elementChannels.getLength() > 0) {
        for (int i = 0; i < elementChannels.getLength(); i++) {
            Element component = (Element) elementChannels.item(i);
            Channel componentChannel = new Channel(channel);
            componentChannel.id = component.getAttribute("id");
            componentChannel.name += " - " + getTextContent(getFirstChild(component, "commonphase:name"));
            int totalIndex = Integer.parseInt(channelNode.getAttribute("order")) * 3 + Integer.parseInt(component.getAttribute("order")) - 1;
            insertChannel(totalIndex, componentChannel);
        }
    }
}

private void parseAcquisitionProperties(Element root) {
    Element acquisition = getFirstChild(root, "commonimage:acquisition");
    if (acquisition == null) {
        acquisition = getFirstChild(root, "lsmimage:acquisition");
    }
    if (acquisition != null) {
        parseMicroscopeConfiguration(acquisition);
        parseImagingParameters(acquisition);
    }
}

private void parseMicroscopeConfiguration(Element acquisition) {
    Element microscopeConfiguration = getFirstChild(acquisition, "commonimage:microscopeConfiguration");
    if (microscopeConfiguration != null) {
        NodeList objectiveLenses = microscopeConfiguration.getElementsByTagName("commonimage:objectiveLens");
        for (int i = 0; i < objectiveLenses.getLength(); i++) {
            objectives.add(parseObjective((Element) objectiveLenses.item(i)));
        }
    }
}

private Objective parseObjective(Element lens) {
    Objective objective = new Objective();
    objective.name = getTextContent(getFirstChild(lens, "opticalelement:displayName"));
    objective.magnification = parseDouble(getFirstChild(lens, "opticalelement:magnification"));
    objective.na = parseDouble(getFirstChild(lens, "opticalelement:naValue"));
    objective.wd = parseDouble(getFirstChild(lens, "opticalelement:wdValue"));
    objective.ri = parseDouble(getFirstChild(lens, "opticalelement:refraction"));
    objective.immersion = MetadataTools.getImmersion(getTextContent(getFirstChild(lens, "opticalelement:immersion")));
    return objective;
}

private void parseImagingParameters(Element acquisition) {
    Element imagingParam = getFirstChild(acquisition, "commonimage:imagingParam");
    if (imagingParam == null) {
        imagingParam = getFirstChild(acquisition, "lsmimage:imagingParam");
    }
    if (imagingParam != null) {
        parseAxes(imagingParam);
        parseDetectors(imagingParam);
        parseLasers(imagingParam);
        parseResolution(imagingParam);
        parseFrameIntervals(imagingParam);
    }
}

private void parseDetectors(Element imagingParam) {
    NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
    for (int i = 0; i < pmts.getLength(); i++) {
        detectors.add(parseDetector((Element) pmts.item(i)));
    }
}

private Detector parseDetector(Element pmt) {
    Detector detector = new Detector();
    detector.id = pmt.getAttribute("detectorId");
    detector.channelId = pmt.getAttribute("channelId");
    detector.voltage = parseDouble(getFirstChild(pmt, "lsmparam:voltage"));
    detector.offset = parseDouble(getFirstChild(pmt, "lsmparam:offset"));
    detector.gain = parseDouble(getFirstChild(pmt, "lsmparam:gain"));
    return detector;
}

private void parseLasers(Element imagingParam) {
    NodeList mainLasers = imagingParam.getElementsByTagName("lsmparam:mainLaser");
    for (int i = 0; i < mainLasers.getLength(); i++) {
        Element mainLaser = (Element) mainLasers.item(i);
        Laser laser = findLaserById(mainLaser.getAttribute("laserDataId"));
        if (laser != null) {
            laser.power = parseDouble(getFirstChild(mainLaser, "commonparam:power"));
            laser.transmissivity = parseDouble(getFirstChild(mainLaser, "commonparam:transmissivity"));
        }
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

private void parseResolution(Element imagingParam) {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        physicalSizeX = parsePhysicalSize(resolution, "x");
        physicalSizeY = parsePhysicalSize(resolution, "y");
        physicalSizeZ = parsePhysicalSize(resolution, "z");
    }
}

private Length parsePhysicalSize(Element resolution, String axis) {
    Element axisElement = getFirstChild(resolution, "commonparam:" + axis);
    if (axisElement != null) {
        Double value = DataTools.parseDouble(axisElement.getTextContent());
        return FormatTools.getPhysicalSize(value, null);
    }
    return null;
}

private void parseFrameIntervals(Element imagingParam) {
    Element frameInterval = getFirstChild(imagingParam, "fvCommonparam:specifiedFrameInterval");
    if (frameInterval != null) {
        Element frameCount = getFirstChild(frameInterval, "commonparam:frameCount");
        Element interval = getFirstChild(frameInterval, "commonparam:interval");
        if (frameCount != null && interval != null) {
            timestampAdjustments.put(Integer.parseInt(frameCount.getTextContent()), DataTools.parseDouble(interval.getTextContent()));
        }
    }
}

private void cleanUpChannels() {
    channels.removeIf(channel -> channel == null);
}

private String getTextContent(Element element) {
    return element != null ? element.getTextContent() : null;
}

private Double parseDouble(Element element) {
    return element != null ? DataTools.parseDouble(element.getTextContent()) : null;
}