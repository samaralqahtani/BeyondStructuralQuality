private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata metadata = core.get(0);

    parseGeneralProperties(root);
    parseLSMProperties(root);
    parseImageInfo(root, metadata);
    parseAcquisitionProperties(root);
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

private void parseLSMProperties(Element root) {
    Element lsm = getFirstChild(root, "commonimage:lsm");
    if (lsm != null) {
        NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
        for (int i = 0; i < laserNodes.getLength(); i++) {
            Element laserElement = (Element) laserNodes.item(i);
            Laser laser = parseLaser(laserElement);
            lasers.add(laser);
        }
    }
}

private Laser parseLaser(Element laserElement) {
    Laser laser = new Laser();
    Element idNode = getFirstChild(laserElement, "commonimage:id");
    Element nameNode = getFirstChild(laserElement, "commonimage:name");
    if (idNode != null) {
        laser.id = idNode.getTextContent();
    }
    if (nameNode != null) {
        laser.name = nameNode.getTextContent();
    }
    return laser;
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
        Channel channel = parseChannel(channelNode, metadata);
        insertChannel(Integer.parseInt(channelNode.getAttribute("order")) - 1, channel);
    }
}

private Channel parseChannel(Element channelNode, CoreMetadata metadata) {
    Channel channel = new Channel();
    channel.id = channelNode.getAttribute("id");

    Element name = getFirstChild(channelNode, "commonphase:name");
    if (name != null) {
        channel.name = name.getTextContent();
    }

    parseChannelPinhole(channelNode, channel);
    parseChannelWavelengths(channelNode, channel);
    parseChannelImageDefinition(channelNode, metadata, channel);
    parseChannelPhysicalSizes(channelNode);

    return channel;
}

private void parseChannelPinhole(Element channelNode, Channel channel) {
    Element pinhole = getFirstChild(channelNode, "fvCommonphase:pinholeDiameter");
    if (pinhole != null) {
        Double pinholeSize = DataTools.parseDouble(pinhole.getTextContent());
        if (pinholeSize != null) {
            channel.pinhole = new Length(pinholeSize, UNITS.MICROMETER);
        }
    }
}

private void parseChannelWavelengths(Element channelNode, Channel channel) {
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

private void parseChannelImageDefinition(Element channelNode, CoreMetadata metadata, Channel channel) {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        Element depth = getFirstChild(imageDefinition, "commonphase:depth");
        Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
        Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

        boolean isRGB = colorType != null && colorType.getTextContent().trim().equalsIgnoreCase("RGB");

        if (depth != null) {
            int bytes = Integer.parseInt(depth.getTextContent());
            if (isRGB) {
                bytes /= 3;
            }
            metadata.pixelType = FormatTools.pixelTypeFromBytes(bytes, false, false);
        }
        if (bitCount != null) {
            metadata.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
            if (isRGB) {
                metadata.bitsPerPixel /= 3;
            }
        }
    }
}

private void parseChannelPhysicalSizes(Element channelNode) {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");

    if (length != null) {
        physicalSizeX = parsePhysicalSize(length, pixelUnit, "x");
        physicalSizeY = parsePhysicalSize(length, pixelUnit, "y");
        physicalSizeZ = parsePhysicalSize(length, pixelUnit, "z");
    }
}

private Length parsePhysicalSize(Element length, Element pixelUnit, String dimension) {
    Element lengthElement = getFirstChild(length, "commonparam:" + dimension);
    Element unitElement = getFirstChild(pixelUnit, "commonphase:" + dimension);

    if (lengthElement != null) {
        Double size = DataTools.parseDouble(lengthElement.getTextContent());
        String unit = unitElement != null ? unitElement.getTextContent() : null;
        return FormatTools.getPhysicalSize(size, unit);
    }
    return null;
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
            Objective objective = parseObjective(lens);
            objectives.add(objective);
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
        parseFrameInterval(imagingParam);
    }
}

private void parseDetectors(Element imagingParam) {
    NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
    for (int i = 0; i < pmts.getLength(); i++) {
        Element pmt = (Element) pmts.item(i);
        Detector detector = parseDetector(pmt);
        detectors.add(detector);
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

private void parseLasers(Element imagingParam) {
    NodeList mainLasers = imagingParam.getElementsByTagName("lsmparam:mainLaser");
    for (int i = 0; i < mainLasers.getLength(); i++) {
        Element mainLaser = (Element) mainLasers.item(i);
        updateLaser(mainLaser);
    }
}

private void updateLaser(Element mainLaser) {
    String id = mainLaser.getAttribute("laserDataId");
    Laser currentLaser = lasers.stream()
            .filter(laser -> id.startsWith(laser.id))
            .findFirst()
            .orElse(null);

    if (currentLaser != null) {
        currentLaser.dataId = id;
        currentLaser.power = parseDouble(mainLaser, "commonparam:power");
        currentLaser.transmissivity = parseDouble(mainLaser, "commonparam:transmissivity");
    }
}

private void parseResolution(Element imagingParam) {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        physicalSizeX = parsePhysicalSize(resolution, "x");
        physicalSizeY = parsePhysicalSize(resolution, "y");
        physicalSizeZ = parsePhysicalSize(resolution, "z");
    }
}

private Length parsePhysicalSize(Element resolution, String dimension) {
    Element dimensionElement = getFirstChild(resolution, "commonparam:" + dimension);
    if (dimensionElement != null) {
        Double value = DataTools.parseDouble(dimensionElement.getTextContent());
        return FormatTools.getPhysicalSize(value, null);
    }
    return null;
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

private String getTextContent(Element parent, String tagName) {
    Element child = getFirstChild(parent, tagName);
    return child != null ? child.getTextContent() : null;
}

private Double parseDouble(Element parent, String tagName) {
    String text = getTextContent(parent, tagName);
    return text != null ? DataTools.parseDouble(text) : null;
}