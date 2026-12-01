private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata metadata = core.get(0);

    parseGeneralProperties(root);
    parseLasers(root);
    parseImageInfo(root, metadata);
    parseAcquisition(root);
    cleanUpChannels();
}

private void parseGeneralProperties(Element root) throws FormatException {
    Element general = getFirstChild(root, "commonimage:general");
    if (general != null) {
        Element creationDate = getFirstChild(general, "base:creationDateTime");
        if (creationDate != null) {
            acquisitionDate = new Timestamp(creationDate.getTextContent());
        }
    }
}

private void parseLasers(Element root) {
    Element lsm = getFirstChild(root, "commonimage:lsm");
    if (lsm != null) {
        NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
        for (int i = 0; i < laserNodes.getLength(); i++) {
            Element laser = (Element) laserNodes.item(i);
            Laser l = new Laser();
            l.id = getTextContent(laser, "commonimage:id");
            l.name = getTextContent(laser, "commonimage:name");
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
    metadata.sizeX = parseDimension(imageInfo, "commonimage:width", metadata.sizeX);
    metadata.sizeY = parseDimension(imageInfo, "commonimage:height", metadata.sizeY);
}

private int parseDimension(Element parent, String tagName, int currentValue) {
    Element dimension = getFirstChild(parent, tagName);
    return (dimension != null && currentValue == 0) ? Integer.parseInt(dimension.getTextContent()) : currentValue;
}

private void parseAxes(Element imageInfo) {
    NodeList axisNodes = imageInfo.getElementsByTagName("commonimage:axis");
    for (int i = 0; i < axisNodes.getLength(); i++) {
        parseAxis((Element) axisNodes.item(i));
    }
}

private void parseChannels(Element imageInfo, CoreMetadata metadata) {
    NodeList channelNodes = imageInfo.getElementsByTagName("commonphase:channel");
    for (int i = 0; i < channelNodes.getLength(); i++) {
        Element channelNode = (Element) channelNodes.item(i);
        Channel channel = parseChannel(channelNode, metadata);
        insertChannel(Integer.parseInt(channelNode.getAttribute("order")) - 1, channel);
    }
}

private Channel parseChannel(Element channelNode, CoreMetadata metadata) {
    Channel channel = new Channel();
    channel.id = channelNode.getAttribute("id");
    channel.name = getTextContent(channelNode, "commonphase:name");
    channel.pinhole = parsePinhole(channelNode);
    parseWavelengths(channelNode, channel);
    parseImageDefinition(channelNode, metadata, channel);
    parsePhysicalSizes(channelNode);
    parseElementChannels(channelNode, channel);
    return channel;
}

private Length parsePinhole(Element channelNode) {
    Element pinhole = getFirstChild(channelNode, "fvCommonphase:pinholeDiameter");
    if (pinhole != null) {
        Double pinholeSize = DataTools.parseDouble(pinhole.getTextContent());
        if (pinholeSize != null) {
            return new Length(pinholeSize, UNITS.MICROMETER);
        }
    }
    return null;
}

private void parseWavelengths(Element channelNode, Channel channel) {
    channel.excitation = parseWavelength(channelNode, "opticalelement:startWavelength");
    channel.emission = parseWavelength(channelNode, "opticalelement:endWavelength");
}

private Wavelength parseWavelength(Element channelNode, String tagName) {
    Element wavelengthElement = getFirstChild(channelNode, tagName);
    if (wavelengthElement != null) {
        Double wave = DataTools.parseDouble(wavelengthElement.getTextContent());
        if (wave != null) {
            return tagName.contains("start") ? FormatTools.getExcitationWavelength(wave) : FormatTools.getEmissionWavelength(wave);
        }
    }
    return null;
}

private void parseImageDefinition(Element channelNode, CoreMetadata metadata, Channel channel) {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        boolean isRGB = isRGB(imageDefinition);
        metadata.pixelType = parsePixelType(imageDefinition, isRGB);
        metadata.bitsPerPixel = parseBitsPerPixel(imageDefinition, isRGB);
    }
}

private boolean isRGB(Element imageDefinition) {
    Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");
    return colorType != null && colorType.getTextContent().trim().equalsIgnoreCase("RGB");
}

private int parsePixelType(Element imageDefinition, boolean isRGB) {
    Element depth = getFirstChild(imageDefinition, "commonphase:depth");
    if (depth != null) {
        int bytes = Integer.parseInt(depth.getTextContent());
        return FormatTools.pixelTypeFromBytes(isRGB ? bytes / 3 : bytes, false, false);
    }
    return 0;
}

private int parseBitsPerPixel(Element imageDefinition, boolean isRGB) {
    Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
    if (bitCount != null) {
        int bits = Integer.parseInt(bitCount.getTextContent());
        return isRGB ? bits / 3 : bits;
    }
    return 0;
}

private void parsePhysicalSizes(Element channelNode) {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");
    if (length != null) {
        physicalSizeX = parsePhysicalSize(length, pixelUnit, "commonparam:x", "commonphase:x");
        physicalSizeY = parsePhysicalSize(length, pixelUnit, "commonparam:y", "commonphase:y");
        physicalSizeZ = parsePhysicalSize(length, pixelUnit, "commonparam:z", "commonphase:z");
    }
}

private Length parsePhysicalSize(Element length, Element pixelUnit, String lengthTag, String unitTag) {
    Element lengthElement = getFirstChild(length, lengthTag);
    Element unitElement = getFirstChild(pixelUnit, unitTag);
    if (lengthElement != null) {
        Double size = DataTools.parseDouble(lengthElement.getTextContent());
        String unit = unitElement != null ? unitElement.getTextContent() : null;
        return FormatTools.getPhysicalSize(size, unit);
    }
    return null;
}

private void parseElementChannels(Element channelNode, Channel parentChannel) {
    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    for (int i = 0; i < elementChannels.getLength(); i++) {
        Element component = (Element) elementChannels.item(i);
        Channel componentChannel = new Channel(parentChannel);
        componentChannel.id = component.getAttribute("id");
        componentChannel.name += " - " + getTextContent(component, "commonphase:name");
        insertChannel(Integer.parseInt(component.getAttribute("order")) - 1, componentChannel);
    }
}

private void parseAcquisition(Element root) {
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
    objective.name = getTextContent(lens, "opticalelement:displayName");
    objective.magnification = parseDouble(lens, "opticalelement:magnification");
    objective.na = parseDouble(lens, "opticalelement:naValue");
    objective.wd = parseDouble(lens, "opticalelement:wdValue");
    objective.ri = parseDouble(lens, "opticalelement:refraction");
    objective.immersion = MetadataTools.getImmersion(getTextContent(lens, "opticalelement:immersion"));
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
    detector.voltage = parseDouble(pmt, "lsmparam:voltage");
    detector.offset = parseDouble(pmt, "lsmparam:offset");
    detector.gain = parseDouble(pmt, "lsmparam:gain");
    return detector;
}

private void parseResolution(Element imagingParam) {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        physicalSizeX = parseResolutionDimension(resolution, "commonparam:x", physicalSizeX);
        physicalSizeY = parseResolutionDimension(resolution, "commonparam:y", physicalSizeY);
        physicalSizeZ = parseResolutionDimension(resolution, "commonparam:z", physicalSizeZ);
    }
}

private Length parseResolutionDimension(Element resolution, String tagName, Length currentSize) {
    Element dimension = getFirstChild(resolution, tagName);
    if (dimension != null && currentSize == null) {
        Double size = DataTools.parseDouble(dimension.getTextContent());
        return FormatTools.getPhysicalSize(size, null);
    }
    return currentSize;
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

private String getTextContent(Element parent, String tagName) {
    Element child = getFirstChild(parent, tagName);
    return child != null ? child.getTextContent() : null;
}

private Double parseDouble(Element parent, String tagName) {
    String content = getTextContent(parent, tagName);
    return content != null ? DataTools.parseDouble(content) : null;
}