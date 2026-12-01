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
            acquisitionDate = new Timestamp(creationDate.getTextContent());
        }
    }
}

private void parseLsmProperties(Element root) {
    Element lsm = getFirstChild(root, "commonimage:lsm");
    if (lsm != null) {
        NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
        for (int i = 0; i < laserNodes.getLength(); i++) {
            Element laserElement = (Element) laserNodes.item(i);
            Laser laser = new Laser();
            laser.id = getTextContent(getFirstChild(laserElement, "commonimage:id"));
            laser.name = getTextContent(getFirstChild(laserElement, "commonimage:name"));
            lasers.add(laser);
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
    metadata.sizeX = parseDimension(imageInfo, "commonimage:width", metadata.sizeX);
    metadata.sizeY = parseDimension(imageInfo, "commonimage:height", metadata.sizeY);
}

private int parseDimension(Element parent, String tagName, int currentValue) {
    Element element = getFirstChild(parent, tagName);
    return (element != null && currentValue == 0) ? Integer.parseInt(element.getTextContent()) : currentValue;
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
        Channel channel = parseChannelProperties(channelNode, metadata);
        parseChannelComponents(channelNode, channel, metadata);
    }
}

private Channel parseChannelProperties(Element channelNode, CoreMetadata metadata) {
    Channel channel = new Channel();
    channel.id = channelNode.getAttribute("id");
    int index = Integer.parseInt(channelNode.getAttribute("order")) - 1;

    channel.name = getTextContent(getFirstChild(channelNode, "commonphase:name"));
    channel.pinhole = parsePinhole(channelNode);
    channel.excitation = parseWavelength(channelNode, "opticalelement:startWavelength");
    channel.emission = parseWavelength(channelNode, "opticalelement:endWavelength");

    parseImageDefinition(channelNode, metadata);
    parsePhysicalSizes(channelNode);

    return channel;
}

private Length parsePinhole(Element channelNode) {
    Element pinhole = getFirstChild(channelNode, "fvCommonphase:pinholeDiameter");
    return (pinhole != null) ? new Length(DataTools.parseDouble(pinhole.getTextContent()), UNITS.MICROMETER) : null;
}

private Double parseWavelength(Element channelNode, String tagName) {
    Element wavelengthElement = getFirstChild(channelNode, tagName);
    return (wavelengthElement != null) ? DataTools.parseDouble(wavelengthElement.getTextContent()) : null;
}

private void parseImageDefinition(Element channelNode, CoreMetadata metadata) {
    Element imageDefinition = getFirstChild(channelNode, "commonphase:imageDefinition");
    if (imageDefinition != null) {
        parsePixelType(imageDefinition, metadata);
    }
}

private void parsePixelType(Element imageDefinition, CoreMetadata metadata) {
    Element depth = getFirstChild(imageDefinition, "commonphase:depth");
    Element bitCount = getFirstChild(imageDefinition, "commonphase:bitCounts");
    Element colorType = getFirstChild(imageDefinition, "commonphase:colorType");

    boolean isRgb = colorType != null && "RGB".equalsIgnoreCase(colorType.getTextContent().trim());
    if (depth != null) {
        int bytes = Integer.parseInt(depth.getTextContent());
        metadata.pixelType = FormatTools.pixelTypeFromBytes(isRgb ? bytes / 3 : bytes, false, false);
    }
    if (bitCount != null) {
        metadata.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
        if (isRgb) {
            metadata.bitsPerPixel /= 3;
        }
    }
}

private void parsePhysicalSizes(Element channelNode) {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");

    physicalSizeX = parsePhysicalSize(length, pixelUnit, "commonparam:x", "commonphase:x");
    physicalSizeY = parsePhysicalSize(length, pixelUnit, "commonparam:y", "commonphase:y");
    physicalSizeZ = parsePhysicalSize(length, pixelUnit, "commonparam:z", "commonphase:z");
}

private Length parsePhysicalSize(Element length, Element pixelUnit, String lengthTag, String unitTag) {
    if (length == null) return null;

    Element lengthElement = getFirstChild(length, lengthTag);
    Element unitElement = getFirstChild(pixelUnit, unitTag);

    if (lengthElement != null) {
        Double value = DataTools.parseDouble(lengthElement.getTextContent());
        String unit = (unitElement != null) ? unitElement.getTextContent() : null;
        return value != null ? new Length(value, FormatTools.getUnit(unit)) : null;
    }
    return null;
}

private void parseChannelComponents(Element channelNode, Channel channel, CoreMetadata metadata) {
    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    if (elementChannels.getLength() > 0) {
        for (int ec = 0; ec < elementChannels.getLength(); ec++) {
            Element component = (Element) elementChannels.item(ec);
            Channel componentChannel = new Channel(channel);
            componentChannel.id = component.getAttribute("id");
            componentChannel.name += " - " + getTextContent(getFirstChild(component, "commonphase:name"));
            int totalIndex = Integer.parseInt(channelNode.getAttribute("order")) - 1;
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
            Objective objective = new Objective();
            objective.name = getTextContent(getFirstChild(lens, "opticalelement:displayName"));
            objective.magnification = parseDouble(getFirstChild(lens, "opticalelement:magnification"));
            objective.na = parseDouble(getFirstChild(lens, "opticalelement:naValue"));
            objective.wd = parseDouble(getFirstChild(lens, "opticalelement:wdValue"));
            objective.ri = parseDouble(getFirstChild(lens, "opticalelement:refraction"));
            objective.immersion = MetadataTools.getImmersion(getTextContent(getFirstChild(lens, "opticalelement:immersion")));
            objectives.add(objective);
        }
    }
}

private void parseImagingParameters(Element acquisition) {
    Element imagingParam = getFirstChild(acquisition, "commonimage:imagingParam");
    if (imagingParam == null) {
        imagingParam = getFirstChild(acquisition, "lsmimage:imagingParam");
    }
    if (imagingParam != null) {
        parseResolution(imagingParam);
        parseFrameInterval(imagingParam);
    }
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
    Element element = getFirstChild(resolution, tagName);
    if (element != null && currentSize == null) {
        Double value = DataTools.parseDouble(element.getTextContent());
        return value != null ? new Length(value, UNITS.MICROMETER) : null;
    }
    return currentSize;
}

private void parseFrameInterval(Element imagingParam) {
    Element frameInterval = getFirstChild(imagingParam, "fvCommonparam:specifiedFrameInterval");
    if (frameInterval != null) {
        Element frameCount = getFirstChild(frameInterval, "commonparam:frameCount");
        Element interval = getFirstChild(frameInterval, "commonparam:interval");
        if (frameCount != null && interval != null) {
            int count = Integer.parseInt(frameCount.getTextContent());
            double intervalValue = DataTools.parseDouble(interval.getTextContent());
            timestampAdjustments.put(count, intervalValue);
        }
    }
}

private String getTextContent(Element element) {
    return (element != null) ? element.getTextContent() : null;
}

private Double parseDouble(Element element) {
    return (element != null) ? DataTools.parseDouble(element.getTextContent()) : null;
}