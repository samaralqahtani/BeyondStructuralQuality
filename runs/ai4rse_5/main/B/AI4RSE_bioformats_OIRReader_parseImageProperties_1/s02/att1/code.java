private void parseImageProperties(Element root) throws FormatException {
  CoreMetadata metadata = core.get(0);

  parseAcquisitionDate(root);
  parseLasers(root);
  parseImageInfo(root, metadata);
  removeNullChannels();

  Element acquisition = firstAvailableChild(
    root, "commonimage:acquisition", "lsmimage:acquisition");
  if (acquisition == null) {
    return;
  }

  parseObjectives(acquisition);
  parseImagingParameters(acquisition);
  parseScannerSettings(acquisition);
  parseImagingMainLasers(acquisition);
  parseChannelLinkages(acquisition);
}

private void parseAcquisitionDate(Element root) {
  Element general = getFirstChild(root, "commonimage:general");
  Element creationDate = child(general, "base:creationDateTime");
  if (creationDate != null) {
    acquisitionDate = new Timestamp(creationDate.getTextContent());
  }
}

private void parseLasers(Element root) {
  Element lsm = getFirstChild(root, "commonimage:lsm");
  if (lsm == null) {
    return;
  }

  NodeList laserNodes = lsm.getElementsByTagName("commonimage:laser");
  for (int i = 0; i < laserNodes.getLength(); i++) {
    Element laserNode = (Element) laserNodes.item(i);
    Laser laser = new Laser();
    laser.id = childText(laserNode, "commonimage:id");
    laser.name = childText(laserNode, "commonimage:name");
    lasers.add(laser);
  }
}

private void parseImageInfo(Element root, CoreMetadata metadata)
  throws FormatException
{
  Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
  if (imageInfo == null) {
    return;
  }

  setImageDimensions(imageInfo, metadata);
  parseAxes(imageInfo, "commonimage:axis", false);
  parseImageChannels(imageInfo, metadata);
}

private void setImageDimensions(Element imageInfo, CoreMetadata metadata) {
  Element width = getFirstChild(imageInfo, "commonimage:width");
  Element height = getFirstChild(imageInfo, "commonimage:height");

  if (width != null && getSizeX() == 0) {
    metadata.sizeX = Integer.parseInt(width.getTextContent());
  }
  if (height != null && getSizeY() == 0) {
    metadata.sizeY = Integer.parseInt(height.getTextContent());
  }
}

private void parseImageChannels(Element imageInfo, CoreMetadata metadata)
  throws FormatException
{
  NodeList channelNodes =
    imageInfo.getElementsByTagName("commonphase:channel");

  for (int i = 0; i < channelNodes.getLength(); i++) {
    Element channelNode = (Element) channelNodes.item(i);
    Channel channel = createImageChannel(channelNode, metadata);
    int channelIndex = parseOrder(channelNode);

    NodeList components =
      channelNode.getElementsByTagName("commonphase:elementChannel");
    if (components.getLength() == 0) {
      insertChannel(channelIndex, channel);
      continue;
    }

    insertComponentChannels(components, channel, channelIndex);
  }
}

private Channel createImageChannel(
  Element channelNode, CoreMetadata metadata) throws FormatException
{
  Channel channel = new Channel();
  channel.id = channelNode.getAttribute("id");
  channel.name = childText(channelNode, "commonphase:name");
  channel.pinhole = parseLength(
    child(channelNode, "fvCommonphase:pinholeDiameter"),
    UNITS.MICROMETER);

  Double excitation = childDouble(
    channelNode, "opticalelement:startWavelength");
  if (excitation != null) {
    channel.excitation = FormatTools.getExcitationWavelength(excitation);
  }

  Double emission = childDouble(
    channelNode, "opticalelement:endWavelength");
  if (emission != null) {
    channel.emission = FormatTools.getEmissionWavelength(emission);
  }

  parseImageDefinition(channelNode, metadata);
  parsePhysicalSizes(channelNode);
  return channel;
}

private void parseImageDefinition(
  Element channelNode, CoreMetadata metadata) throws FormatException
{
  Element definition =
    getFirstChild(channelNode, "commonphase:imageDefinition");
  if (definition == null) {
    return;
  }

  boolean rgb = "RGB".equalsIgnoreCase(
    trimmedChildText(definition, "commonphase:colorType"));

  Element depth = getFirstChild(definition, "commonphase:depth");
  if (depth != null) {
    int bytes = Integer.parseInt(depth.getTextContent());
    metadata.pixelType =
      FormatTools.pixelTypeFromBytes(rgb ? bytes / 3 : bytes, false, false);
  }

  Element bitCount =
    getFirstChild(definition, "commonphase:bitCounts");
  if (bitCount != null) {
    int bits = Integer.parseInt(bitCount.getTextContent());
    metadata.bitsPerPixel = rgb ? bits / 3 : bits;
  }
}

private void parsePhysicalSizes(Element channelNode) {
  Element length = getFirstChild(channelNode, "commonphase:length");
  if (length == null) {
    return;
  }

  Element units = getFirstChild(channelNode, "commonphase:pixelUnit");
  physicalSizeX = physicalSize(
    length, units, "commonparam:x", "commonphase:x");
  physicalSizeY = physicalSize(
    length, units, "commonparam:y", "commonphase:y");
  physicalSizeZ = physicalSize(
    length, units, "commonparam:z", "commonphase:z");
}

private Length physicalSize(
  Element lengths, Element units, String lengthTag, String unitTag)
{
  Element value = getFirstChild(lengths, lengthTag);
  if (value == null) {
    return null;
  }

  Double numericValue = DataTools.parseDouble(value.getTextContent());
  String unit = childText(units, unitTag);
  return FormatTools.getPhysicalSize(numericValue, unit);
}

private void insertComponentChannels(
  NodeList components, Channel parent, int parentIndex)
{
  for (int i = 0; i < components.getLength(); i++) {
    Element component = (Element) components.item(i);
    Channel componentChannel = new Channel(parent);
    componentChannel.id = component.getAttribute("id");

    String componentName = childText(component, "commonphase:name");
    if (componentName != null) {
      componentChannel.name += " - " + componentName;
    }

    int totalIndex = parentIndex * 3 + parseOrder(component);
    insertChannel(totalIndex, componentChannel);
  }
}

private int parseOrder(Element element) {
  return Integer.parseInt(element.getAttribute("order")) - 1;
}

private void parseObjectives(Element acquisition) {
  Element configuration =
    getFirstChild(acquisition, "commonimage:microscopeConfiguration");
  if (configuration == null) {
    return;
  }

  NodeList objectiveNodes =
    configuration.getElementsByTagName("commonimage:objectiveLens");
  for (int i = 0; i < objectiveNodes.getLength(); i++) {
    Element lens = (Element) objectiveNodes.item(i);
    Objective objective = new Objective();

    objective.name = childText(lens, "opticalelement:displayName");
    objective.magnification =
      childDouble(lens, "opticalelement:magnification");
    objective.na = childDouble(lens, "opticalelement:naValue");
    objective.wd = childDouble(lens, "opticalelement:wdValue");
    objective.ri = childDouble(lens, "opticalelement:refraction");

    String immersion = childText(lens, "opticalelement:immersion");
    if (immersion != null) {
      objective.immersion = MetadataTools.getImmersion(immersion);
    }

    objectives.add(objective);
  }
}

private void parseImagingParameters(Element acquisition)
  throws FormatException
{
  Element imagingParam = firstAvailableChild(
    acquisition, "commonimage:imagingParam", "lsmimage:imagingParam");
  if (imagingParam == null) {
    return;
  }

  parseAxes(imagingParam, "commonparam:axis", true);
  parseDetectors(imagingParam);
  parseMainLasers(imagingParam);
  parsePixelResolution(imagingParam);
  parseFrameInterval(imagingParam);
}

private void parseAxes(
  Element parent, String tagName, boolean requireEnabled)
  throws FormatException
{
  NodeList axes = parent.getElementsByTagName(tagName);
  for (int i = 0; i < axes.getLength(); i++) {
    Element axis = (Element) axes.item(i);
    if (!requireEnabled || isEnabledAxis(axis)) {
      parseAxis(axis);
    }
  }
}

private boolean isEnabledAxis(Element axis) {
  return "true".equals(axis.getAttribute("enable")) &&
    (!axis.hasAttribute("paramEnable") ||
      "true".equals(axis.getAttribute("paramEnable")));
}

private void parseDetectors(Element imagingParam) {
  NodeList pmtNodes = imagingParam.getElementsByTagName("lsmparam:pmt");
  for (int i = 0; i < pmtNodes.getLength(); i++) {
    Element pmt = (Element) pmtNodes.item(i);
    Detector detector = new Detector();

    detector.id = pmt.getAttribute("detectorId");
    detector.channelId = pmt.getAttribute("channelId");
    detector.voltage = childDouble(pmt, "lsmparam:voltage");
    detector.offset = childDouble(pmt, "lsmparam:offset");
    detector.gain = childDouble(pmt, "lsmparam:gain");

    detectors.add(detector);
  }
}

private void parseMainLasers(Element imagingParam) {
  NodeList mainLaserNodes =
    imagingParam.getElementsByTagName("lsmparam:mainLaser");

  for (int i = 0; i < mainLaserNodes.getLength(); i++) {
    Element mainLaser = (Element) mainLaserNodes.item(i);
    String dataId = mainLaser.getAttribute("laserDataId");
    Laser laser = findLaserByDataIdPrefix(dataId);
    if (laser == null) {
      continue;
    }

    laser.dataId = dataId;
    laser.power = childDouble(mainLaser, "commonparam:power");
    laser.transmissivity =
      childDouble(mainLaser, "commonparam:transmissivity");
  }
}

private Laser findLaserByDataIdPrefix(String dataId) {
  for (Laser laser : lasers) {
    if (laser.id != null && dataId.startsWith(laser.id)) {
      return laser;
    }
  }
  return null;
}

private void parsePixelResolution(Element imagingParam) {
  Element resolution =
    getFirstChild(imagingParam, "commonparam:pixelResolution");
  if (resolution == null) {
    return;
  }

  if (physicalSizeX == null) {
    physicalSizeX = physicalSize(resolution, "commonparam:x");
  }
  if (physicalSizeY == null) {
    physicalSizeY = physicalSize(resolution, "commonparam:y");
  }
  if (physicalSizeZ == null) {
    physicalSizeZ = physicalSize(resolution, "commonparam:z");
  }
}

private Length physicalSize(Element parent, String tagName) {
  Double value = childDouble(parent, tagName);
  return value == null ? null : FormatTools.getPhysicalSize(value, null);
}

private void parseFrameInterval(Element imagingParam) {
  Element frameInterval = getFirstChild(
    imagingParam, "fvCommonparam:specifiedFrameInterval");
  if (frameInterval == null) {
    return;
  }

  Element frameCount =
    getFirstChild(frameInterval, "commonparam:frameCount");
  Element interval =
    getFirstChild(frameInterval, "commonparam:interval");
  if (frameCount != null && interval != null) {
    timestampAdjustments.put(
      Integer.parseInt(frameCount.getTextContent()),
      DataTools.parseDouble(interval.getTextContent()));
  }
}

private void parseScannerSettings(Element acquisition) {
  Element configuration =
    getFirstChild(acquisition, "commonimage:configuration");
  Element usedScanner = child(configuration, "lsmimage:scannerType");
  if (usedScanner == null) {
    return;
  }

  String scannerType = usedScanner.getTextContent();
  NodeList scanners =
    acquisition.getElementsByTagName("lsmimage:scannerSettings");

  for (int i = 0; i < scanners.getLength(); i++) {
    Element scanner = (Element) scanners.item(i);
    if (scannerType.equals(scanner.getAttribute("type"))) {
      setTimeStepFromScanner(scanner);
    }
  }
}

private void setTimeStepFromScanner(Element scanner) {
  if (tStep != null) {
    return;
  }

  Element parameter = getFirstChild(scanner, "lsmimage:param");
  Element speed = child(parameter, "lsmparam:speed");
  Element speedInformation =
    child(speed, "commonparam:speedInformation");
  Element seriesInterval =
    child(speedInformation, "commonparam:seriesInterval");

  if (seriesInterval != null) {
    tStep = DataTools.parseDouble(seriesInterval.getTextContent());
  }
}

private void parseImagingMainLasers(Element acquisition) {
  NodeList nodes =
    acquisition.getElementsByTagName("lsmimage:imagingMainLaser");

  for (int i = 0; i < nodes.getLength(); i++) {
    Element mainLaser = (Element) nodes.item(i);
    if (!"true".equals(mainLaser.getAttribute("enable"))) {
      continue;
    }

    Double wavelength = childDouble(mainLaser, "commonimage:wavelength");
    if (wavelength == null) {
      continue;
    }

    String id = mainLaser.getAttribute("id");
    for (Laser laser : lasers) {
      if (id.equals(laser.dataId)) {
        laser.wavelength = wavelength;
      }
    }
  }
}

private void parseChannelLinkages(Element acquisition) {
  if (pixelBlocks.isEmpty()) {
    return;
  }

  removeChannelsWithoutPixelBlocks();
  boolean appendChannels = channels.isEmpty();

  NodeList linkages =
    acquisition.getElementsByTagName("commonphase:channel");
  if (linkages.getLength() == 0) {
    linkages = acquisition.getElementsByTagName("lsmimage:channel");
  }

  for (int i = 0; i < linkages.getLength(); i++) {
    parseChannel((Element) linkages.item(i), appendChannels);
  }

  removeNullChannels();
}

private void removeChannelsWithoutPixelBlocks() {
  channels.removeIf(channel ->
    channel == null || !hasPixelBlock(channel.id));
}

private boolean hasPixelBlock(String channelId) {
  if (channelId == null) {
    return false;
  }

  for (String uid : pixelBlocks.keySet()) {
    if (uid.contains(channelId)) {
      return true;
    }
  }
  return false;
}

private void removeNullChannels() {
  channels.removeIf(Objects::isNull);
}

private Element firstAvailableChild(
  Element parent, String primaryTag, String fallbackTag)
{
  Element element = child(parent, primaryTag);
  return element != null ? element : child(parent, fallbackTag);
}

private Element child(Element parent, String tagName) {
  return parent == null ? null : getFirstChild(parent, tagName);
}

private String childText(Element parent, String tagName) {
  Element element = child(parent, tagName);
  return element == null ? null : element.getTextContent();
}

private String trimmedChildText(Element parent, String tagName) {
  String value = childText(parent, tagName);
  return value == null ? null : value.trim();
}

private Double childDouble(Element parent, String tagName) {
  String value = childText(parent, tagName);
  return value == null ? null : DataTools.parseDouble(value);
}

private Length parseLength(Element element, ome.units.unit.Unit<Length> unit) {
  if (element == null) {
    return null;
  }

  Double value = DataTools.parseDouble(element.getTextContent());
  return value == null ? null : new Length(value, unit);
}