private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata metadata = core.get(0);

    parseGeneralProperties(root);
    parseLSMProperties(root);
    parseImageInfo(root, metadata);
    parseAcquisition(root);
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
            Element laser = (Element) laserNodes.item(i);
            Laser l = new Laser();
            l.id = getTextContentFromChild(laser, "commonimage:id");
            l.name = getTextContentFromChild(laser, "commonimage:name");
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
        parseChannelNode((Element) channelNodes.item(i), metadata);
    }
}

private void parseChannelNode(Element channelNode, CoreMetadata metadata) throws FormatException {
    Channel channel = new Channel();
    channel.id = channelNode.getAttribute("id");
    int index = Integer.parseInt(channelNode.getAttribute("order")) - 1;

    channel.name = getTextContentFromChild(channelNode, "commonphase:name");
    channel.pinhole = parsePinhole(channelNode);
    parseWavelengths(channelNode, channel);
    parseImageDefinition(channelNode, metadata);
    parsePhysicalSizes(channelNode);

    NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
    if (elementChannels.getLength() > 0) {
        parseElementChannels(elementChannels, channel, index);
    } else {
        insertChannel(index, channel);
    }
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

private Double parseWavelength(Element channelNode, String tagName) {
    Element wavelengthElement = getFirstChild(channelNode, tagName);
    if (wavelengthElement != null) {
        return DataTools.parseDouble(wavelengthElement.getTextContent());
    }
    return null;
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

    boolean isRGB = colorType != null && "RGB".equalsIgnoreCase(colorType.getTextContent().trim());
    if (depth != null) {
        int bytes = Integer.parseInt(depth.getTextContent());
        metadata.pixelType = FormatTools.pixelTypeFromBytes(isRGB ? bytes / 3 : bytes, false, false);
    }
    if (bitCount != null) {
        metadata.bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
        if (isRGB) {
            metadata.bitsPerPixel /= 3;
        }
    }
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
        Double value = DataTools.parseDouble(lengthElement.getTextContent());
        String unit = unitElement != null ? unitElement.getTextContent() : null;
        return FormatTools.getPhysicalSize(value, unit);
    }
    return null;
}

private void parseElementChannels(NodeList elementChannels, Channel parentChannel, int parentIndex) {
    for (int i = 0; i < elementChannels.getLength(); i++) {
        Element component = (Element) elementChannels.item(i);
        Channel componentChannel = new Channel(parentChannel);

        componentChannel.id = component.getAttribute("id");
        int componentIndex = Integer.parseInt(component.getAttribute("order")) - 1;

        String componentName = getTextContentFromChild(component, "commonphase:name");
        if (componentName != null) {
            componentChannel.name += " - " + componentName;
        }

        int totalIndex = parentIndex * 3 + componentIndex;
        insertChannel(totalIndex, componentChannel);
    }
}

private String getTextContentFromChild(Element parent, String tagName) {
    Element child = getFirstChild(parent, tagName);
    return child != null ? child.getTextContent() : null;
}