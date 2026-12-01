private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata metadata = core.get(0);

    parseGeneralProperties(root);
    parseLsmProperties(root);
    parseImageInfo(root, metadata);
    parseAcquisitionProperties(root);
}

private void parseGeneralProperties(Element root) {
    Element general = getFirstChild(root, "commonimage:general");
    if (general != null) {
        Element creationDate = getFirstChild(general, "base:creationDateTime");
        if (creationDate != null) {
            String date = creationDate.getTextContent();
            acquisitionDate = new Timestamp(date);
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

private void parseImageInfo(Element root, CoreMetadata metadata) throws FormatException {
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
    for (int i = 0; i < axisNodes.getLength(); i++) {
        parseAxis((Element) axisNodes.item(i));
    }
}

private void parseChannels(Element imageInfo, CoreMetadata metadata) throws FormatException {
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
    channel.pinhole = parsePinhole(channelNode);
    parseWavelengths(channelNode, channel);
    parseImageDefinition(channelNode, metadata);

    insertChannel(index, channel);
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
    Element startWavelength = getFirstChild(channelNode, "opticalelement:startWavelength");
    Element endWavelength = getFirstChild(channelNode, "opticalelement:endWavelength");

    if (startWavelength != null) {
        Double wave = DataTools.parseDouble(startWavelength.getTextContent());
        if (wave != null) {
            channel.excitation = FormatTools.getExcitationWavelength(wave);
        }
    }
    if (endWavelength != null) {
        Double wave = DataTools.parseDouble(endWavelength.getTextContent());
        if (wave != null) {
            channel.emission = FormatTools.getEmissionWavelength(wave);
        }
    }
}

private void parseImageDefinition(Element channelNode, CoreMetadata metadata) {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        parsePixelType(imageDefinition, metadata);
        parseBitCounts(imageDefinition, metadata);
    }
}

private void parsePixelType(Element imageDefinition, CoreMetadata metadata) {
    Element depth = getFirstChild(imageDefinition, "commonphase:depth");
    Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

    boolean rgb = colorType != null && colorType.getTextContent().trim().equalsIgnoreCase("RGB");
    if (depth != null) {
        int bytes = Integer.parseInt(depth.getTextContent());
        if (rgb) {
            bytes /= 3;
        }
        metadata.pixelType = FormatTools.pixelTypeFromBytes(bytes, false, false);
    }
}

private void parseBitCounts(Element imageDefinition, CoreMetadata metadata) {
    Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
    Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

    boolean rgb = colorType != null && colorType.getTextContent().trim().equalsIgnoreCase("RGB");
    if (bitCount != null) {
        metadata.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
        if (rgb) {
            metadata.bitsPerPixel /= 3;
        }
    }
}

private void handleElementChannels(Element channelNode, Channel channel) {
    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    if (elementChannels.getLength() > 0) {
        for (int i = 0; i < elementChannels.getLength(); i++) {
            Element component = (Element) elementChannels.item(i);
            Channel componentChannel = new Channel(channel);

            componentChannel.id = component.getAttribute("id");
            int componentIndex = Integer.parseInt(component.getAttribute("order")) - 1;

            Element componentName = getFirstChild(component, "commonphase:name");
            if (componentName != null) {
                componentChannel.name += " - " + componentName.getTextContent();
            }

            int totalIndex = Integer.parseInt(channelNode.getAttribute("order")) - 1;
            totalIndex = totalIndex * 3 + componentIndex;
            insertChannel(totalIndex, componentChannel);
        }
    } else {
        insertChannel(Integer.parseInt(channelNode.getAttribute("order")) - 1, channel);
    }
}

private void parseAcquisitionProperties(Element root) throws FormatException {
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
            Element lens = (Element) objectiveLenses.item(i);
            objectives.add(parseObjective(lens));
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

private void parseImagingParameters(Element acquisition) throws FormatException {
    Element imagingParam = getFirstChild(acquisition, "commonimage:imagingParam");
    if (imagingParam == null) {
        imagingParam = getFirstChild(acquisition, "lsmimage:imagingParam");
    }
    if (imagingParam != null) {
        parseAxes(imagingParam);
        parseDetectors(imagingParam);
        parseLasers(imagingParam);
        parseResolution(imagingParam);
        parseFrameInterval(imagingParam);
    }
}

private void parseDetectors(Element imagingParam) {
    NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
    for (int i = 0; i < pmts.getLength(); i++) {
        Element pmt = (Element) pmts.item(i);
        detectors.add(parseDetector(pmt));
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
        updateLaser(mainLaser);
    }
}

private void updateLaser(Element mainLaser) {
    String id = mainLaser.getAttribute("laserDataId");
    Laser currentLaser = lasers.stream().filter(l -> id.startsWith(l.id)).findFirst().orElse(null);
    if (currentLaser != null) {
        currentLaser.dataId = id;
        currentLaser.power = parseDouble(getFirstChild(mainLaser, "commonparam:power"));
        currentLaser.transmissivity = parseDouble(getFirstChild(mainLaser, "commonparam:transmissivity"));
    }
}

private void parseResolution(Element imagingParam) {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        physicalSizeX = parsePhysicalSize(getFirstChild(resolution, "commonparam:x"), physicalSizeX);
        physicalSizeY = parsePhysicalSize(getFirstChild(resolution, "commonparam:y"), physicalSizeY);
        physicalSizeZ = parsePhysicalSize(getFirstChild(resolution, "commonparam:z"), physicalSizeZ);
    }
}

private Length parsePhysicalSize(Element sizeElement, Length currentSize) {
    if (sizeElement != null && currentSize == null) {
        Double sizeValue = DataTools.parseDouble(sizeElement.getTextContent());
        return FormatTools.getPhysicalSize(sizeValue, null);
    }
    return currentSize;
}

private void parseFrameInterval(Element imagingParam) {
    Element frameInterval = getFirstChild(imagingParam, "fvCommonparam:specifiedFrameInterval");
    if (frameInterval != null) {
        Element frameCount = getFirstChild(frameInterval, "commonparam:frameCount");
        Element interval = getFirstChild(frameInterval, "commonparam:interval");
        if (frameCount != null && interval != null) {
            timestampAdjustments.put(Integer.parseInt(frameCount.getTextContent()), DataTools.parseDouble(interval.getTextContent()));
        }
    }
}

private String getTextContent(Element element) {
    return element != null ? element.getTextContent() : null;
}

private Double parseDouble(Element element) {
    return element != null ? DataTools.parseDouble(element.getTextContent()) : null;
}