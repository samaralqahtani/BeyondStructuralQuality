private void parseImageProperties(Element root) throws FormatException {
    CoreMetadata m = core.get(0);

    try {
        parseGeneralProperties(root, m);
        parseLaserProperties(root);
        parseImageInfoProperties(root, m);
        parseAcquisitionProperties(root);
        
        // Clean up null channels
        channels.removeIf(Objects::isNull);
    } catch (Exception e) {
        throw new FormatException("Error parsing image properties", e);
    }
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

private void parseLaserProperties(Element root) throws FormatException {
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

private void parseImageInfoProperties(Element root, CoreMetadata m) throws FormatException {
    Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
    if (imageInfo != null) {
        Element width = getFirstChild(imageInfo, "commonimage:width");
        Element height = getFirstChild(imageInfo, "commonimage:height");

        if (width != null && getSizeX() == 0) {
            m.sizeX = Integer.parseInt(width.getTextContent());
        }
        if (height != null && getSizeY() == 0) {
            m.sizeY = Integer.parseInt(height.getTextContent());
        }

        NodeList axisNodes = imageInfo.getElementsByTagName("commonimage:axis");
        if (axisNodes != null) {
            for (int i = 0; i < axisNodes.getLength(); i++) {
                parseAxis((Element) axisNodes.item(i));
            }
        }

        parseChannels(imageInfo);
    }
}

private void parseChannels(Element imageInfo) throws FormatException {
    NodeList channelNodes = imageInfo.getElementsByTagName("commonphase:channel");
    for (int i = 0; i < channelNodes.getLength(); i++) {
        Channel c = new Channel();
        Element channelNode = (Element) channelNodes.item(i);

        c.id = channelNode.getAttribute("id");
        int index = Integer.parseInt(channelNode.getAttribute("order")) - 1;

        parseChannelBasicInfo(channelNode, c);
        parseChannelWavelengths(channelNode, c);
        parseChannelImageDefinition(channelNode, c);
        parseChannelPhysicalSizes(channelNode, c);
        
        NodeList elementChannels = channelNode.getElementsByTagName("commonphase:elementChannel");
        processElementChannels(elementChannels, c, index);
    }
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

        if (depth != null) {
            int bytes = Integer.parseInt(depth.getTextContent());
            if (rgb) {
                bytes /= 3;
            }
            core.get(0).pixelType = FormatTools.pixelTypeFromBytes(bytes, false, false);
        }
        if (bitCount != null) {
            int bits = Integer.parseInt(bitCount.getTextContent());
            if (rgb) {
                bits /= 3;
            }
            core.get(0).bitsPerPixel = bits;
        }
    }
}

private void parseChannelPhysicalSizes(Element channelNode, Channel c) throws FormatException {
    Element length = getFirstChild(channelNode, "commonphase:length");
    Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");
    if (length != null) {
        parsePhysicalDimension(length, pixelUnit, "x", 
            value -> physicalSizeX = FormatTools.getPhysicalSize(value, null));
        parsePhysicalDimension(length, pixelUnit, "y", 
            value -> physicalSizeY = FormatTools.getPhysicalSize(value, null));
        parsePhysicalDimension(length, pixelUnit, "z", 
            value -> physicalSizeZ = FormatTools.getPhysicalSize(value, null));
    }
}

private void parsePhysicalDimension(Element length, Element pixelUnit, String dimension,
        java.util.function.Consumer<Double> setter) throws FormatException {
    Element dimLength = getFirstChild(length, "commonparam:" + dimension);
    Element dimUnit = getFirstChild(pixelUnit, "commonphase:" + dimension);

    if (dimLength != null) {
        Double value = DataTools.parseDouble(dimLength.getTextContent());
        String unit = dimUnit != null ? dimUnit.getTextContent() : null;
        setter.accept(FormatTools.getPhysicalSize(value, unit).value().doubleValue());
    }
}

private void processElementChannels(NodeList elementChannels, Channel c, int index) throws FormatException {
    if (elementChannels.getLength() > 0) {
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
    } else {
        insertChannel(index, c);
    }
}

private void parseAcquisitionProperties(Element root) throws FormatException {
    Element acquisition = getFirstChild(root, "commonimage:acquisition");
    if (acquisition == null) {
        acquisition = getFirstChild(root, "lsmimage:acquisition");
    }
    
    if (acquisition != null) {
        parseObjectiveLenses(acquisition);
        parseImagingParameters(acquisition);
        parseConfigurationAndScanners(acquisition);
        parseImagingLasers(acquisition);
        parseChannelLinkages(acquisition);
    }
}

private void parseObjectiveLenses(Element acquisition) throws FormatException {
    Element microscopeConfiguration = getFirstChild(acquisition, "commonimage:microscopeConfiguration");
    if (microscopeConfiguration != null) {
        NodeList objectiveLenses = microscopeConfiguration.getElementsByTagName("commonimage:objectiveLens");
        if (objectiveLenses != null) {
            for (int i = 0; i < objectiveLenses.getLength(); i++) {
                Element lens = (Element) objectiveLenses.item(i);
                Objective objective = new Objective();
                populateObjectiveDetails(lens, objective);
                objectives.add(objective);
            }
        }
    }
}

private void populateObjectiveDetails(Element lens, Objective objective) throws FormatException {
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

private void parseImagingParameters(Element acquisition) throws FormatException {
    Element imagingParam = getFirstChild(acquisition, "commonimage:imagingParam");
    if (imagingParam == null) {
        imagingParam = getFirstChild(acquisition, "lsmimage:imagingParam");
    }

    if (imagingParam != null) {
        parseAxes(imagingParam);
        parseDetectors(imagingParam);
        parseMainLasers(imagingParam);
        parsePixelResolution(imagingParam);
        parseFrameIntervals(imagingParam);
    }
}

private void parseAxes(Element imagingParam) throws FormatException {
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

private void parseDetectors(Element imagingParam) throws FormatException {
    NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
    if (pmts != null) {
        for (int i = 0; i < pmts.getLength(); i++) {
            Element pmt = (Element) pmts.item(i);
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
    }
}

private void parseMainLasers(Element imagingParam) throws FormatException {
    NodeList mainLasers = imagingParam.getElementsByTagName("lsmparam:mainLaser");
    if (mainLasers != null) {
        for (int i = 0; i < mainLasers.getLength(); i++) {
            Element mainLaser = (Element) mainLasers.item(i);

            String id = mainLaser.getAttribute("laserDataId");
            Laser currentLaser = findLaserById(id);
            if (currentLaser == null) {
                continue;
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
    }
}

private Laser findLaserById(String id) throws FormatException {
    return lasers.stream()
        .filter(laser -> id.startsWith(laser.id))
        .findFirst()
        .orElse(null);
}

private void parsePixelResolution(Element imagingParam) throws FormatException {
    Element resolution = getFirstChild(imagingParam, "commonparam:pixelResolution");
    if (resolution != null) {
        parseResolutionComponent(resolution, "x", () -> physicalSizeX == null, 
            value -> physicalSizeX = FormatTools.getPhysicalSize(value, null));
        parseResolutionComponent(resolution, "y", () -> physicalSizeY == null, 
            value -> physicalSizeY = FormatTools.getPhysicalSize(value, null));
        parseResolutionComponent(resolution, "z", () -> physicalSizeZ == null, 
            value -> physicalSizeZ = FormatTools.getPhysicalSize(value, null));
    }
}

private void parseResolutionComponent(Element resolution, String component, 
        java.util.function.BooleanSupplier condition, 
        java.util.function.Consumer<Double> setter) throws FormatException {
    Element elem = getFirstChild(resolution, "commonparam:" + component);
    if (elem != null && condition.getAsBoolean()) {
        Double value = DataTools.parseDouble(elem.getTextContent());
        setter.accept(value);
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
            String scannerType = usedScanner.getTextContent();
            findAndProcessScanner(scanners, scannerType);
        }
    }
}

private void findAndProcessScanner(NodeList scanners, String scannerType) throws FormatException {
    for (int i = 0; i < scanners.getLength(); i++) {
        Element scanner = (Element) scanners.item(i);
        if (scannerType.equals(scanner.getAttribute("type"))) {
            Element speed = getFirstChild(getFirstChild(scanner, "lsmimage:param"), "lsmparam:speed");
            speed = getFirstChild(speed, "commonparam:speedInformation");
            Element seriesInterval = getFirstChild(speed, "commonparam:seriesInterval");

            if (seriesInterval != null && tStep == null) {
                tStep = DataTools.parseDouble(seriesInterval.getTextContent());
            }
        }
    }
}

private void parseImagingLasers(Element acquisition) throws FormatException {
    NodeList imagingMainLasers = acquisition.getElementsByTagName("lsmimage:imagingMainLaser");
    if (imagingMainLasers != null) {
        for (int i = 0; i < imagingMainLasers.getLength(); i++) {
            Element mainLaser = (Element) imagingMainLasers.item(i);
            processImagingLaser(mainLaser);
        }
    }
}

private void processImagingLaser(Element mainLaser) throws FormatException {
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
    for (Laser l : lasers) {
        if (id.equals(l.dataId)) {
            l.wavelength = DataTools.parseDouble(wavelengthText);
        }
    }
}

private void parseChannelLinkages(Element acquisition) throws FormatException {
    NodeList channelLinkages = acquisition.getElementsByTagName("commonphase:channel");

    if (pixelBlocks.size() > 0) {
        filterChannelsWithoutPixelBlocks();
        
        boolean appendChannels = channels.size() == 0;
        if (channelLinkages != null && channelLinkages.getLength() > 0) {
            processChannelLinkages(channelLinkages, appendChannels);
        } else {
            processLegacyChannelLinkages(acquisition, appendChannels);
        }

        // Clean up null channels again after parsing
        channels.removeIf(Objects::isNull);
    }
}

private void filterChannelsWithoutPixelBlocks() throws FormatException {
    channels.removeIf(channel -> {
        String id = channel.id;
        return pixelBlocks.keySet().stream()
            .noneMatch(uid -> uid.contains(id));
    });
}

private void processChannelLinkages(NodeList channelLinkages, boolean appendChannels) throws FormatException {
    for (int i = 0; i < channelLinkages.getLength(); i++) {
        Element channel = (Element) channelLinkages.item(i);
        try {
            parseChannel(channel, appendChannels);
        } catch (FormatException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error processing channel linkage", e);
        }
    }
}

private void processLegacyChannelLinkages(Element acquisition, boolean appendChannels) throws FormatException {
    NodeList channelLinkages = acquisition.getElementsByTagName("lsmimage:channel");
    for (int i = 0; i < channelLinkages.getLength(); i++) {
        Element channel = (Element) channelLinkages.item(i);
        try {
            parseChannel(channel, appendChannels);
        } catch (FormatException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Error processing legacy channel linkage", e);
        }
    }
}