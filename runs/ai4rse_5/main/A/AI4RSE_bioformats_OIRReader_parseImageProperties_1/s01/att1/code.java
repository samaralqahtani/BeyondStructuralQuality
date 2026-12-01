private void parseImageProperties(Element root) throws FormatException {
  CoreMetadata metadata = core.get(0);

  parseGeneralProperties(root);
  parseLasers(root);
  parseImageInfo(root, metadata);
  removeNullChannels();

  Element acquisition = firstChild(root,
    "commonimage:acquisition", "lsmimage:acquisition");
  if (acquisition != null) {
    parseAcquisition(acquisition);
  }
}

private void parseGeneralProperties(Element root) {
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

  parseImageDimensions(imageInfo, metadata);
  parseImageAxes(imageInfo);
  parseImageChannels(imageInfo, metadata);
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

private void parseImageAxes(Element imageInfo) throws FormatException {
  NodeList axisNodes = imageInfo.getElementsByTagName("commonimage:axis");
  for (int i = 0; i < axisNodes.getLength(); i++) {
    parseAxis((Element) axisNodes.item(i));
  }
}

private void parseImageChannels(Element imageInfo, CoreMetadata metadata) {
  NodeList channelNodes =
    imageInfo.getElementsByTagName("commonphase:channel");

  for (int i = 0; i < channelNodes.getLength(); i++) {
    parseImageChannel((Element) channelNodes.item(i), metadata);
  }
}

private void parseImageChannel(Element channelNode, CoreMetadata metadata) {
  Channel channel = new Channel();
  channel.id = channelNode.getAttribute("id");

  int channelIndex = parseOrder(channelNode);
  channel.name = childText(channelNode, "commonphase:name");
  channel.pinhole = parsePinhole(channelNode);
  channel.excitation = parseExcitationWavelength(channelNode);
  channel.emission = parseEmissionWavelength(channelNode);

  parseImageDefinition(channelNode, metadata);
  parsePhysicalSizes(channelNode);
  insertImageChannel(channelNode, channel, channelIndex);
}

private int parseOrder(Element element) {
  return Integer.parseInt(element.getAttribute("order")) - 1;
}

private Length parsePinhole(Element channelNode) {
  Double value = parseDoubleChild(channelNode, "fvCommonphase:pinholeDiameter");
  return value == null ? null : new Length(value, UNITS.MICROMETER);
}

private Length parseExcitationWavelength(Element channelNode) {
  Double value =
    parseDoubleChild(channelNode, "opticalelement:startWavelength");
  return value == null ? null : FormatTools.getExcitationWavelength(value);
}

private Length parseEmissionWavelength(Element channelNode) {
  Double value =
    parseDoubleChild(channelNode, "opticalelement:endWavelength");
  return value == null ? null : FormatTools.getEmissionWavelength(value);
}

private void parseImageDefinition(
  Element channelNode, CoreMetadata metadata)
{
  Element imageDefinition =
    getFirstChild(channelNode, "commonphase:imageDefinition");
  if (imageDefinition == null) {
    return;
  }

  boolean rgb = "RGB".equalsIgnoreCase(
    trimmedChildText(imageDefinition, "commonphase:colorType"));

  Element depth = getFirstChild(imageDefinition, "commonphase:depth");
  if (depth != null) {
    int bytes = Integer.parseInt(depth.getTextContent());
    metadata.pixelType =
      FormatTools.pixelTypeFromBytes(rgb ? bytes / 3 : bytes, false, false);
  }

  Element bitCount =
    getFirstChild(imageDefinition, "commonphase:bitCounts");
  if (bitCount != null) {
    int bitsPerPixel = Integer.parseInt(bitCount.getTextContent());
    metadata.bitsPerPixel = rgb ? bitsPerPixel / 3 : bitsPerPixel;
  }
}

private void parsePhysicalSizes(Element channelNode) {
  Element length = getFirstChild(channelNode, "commonphase:length");
  if (length == null) {
    return;
  }

  Element pixelUnit = getFirstChild(channelNode, "commonphase:pixelUnit");

  Element xLength = getFirstChild(length, "commonparam:x");
  if (xLength != null) {
    physicalSizeX = parsePhysicalSize(
      xLength, childText(pixelUnit, "commonphase:x"));
  }

  Element yLength = getFirstChild(length, "commonparam:y");
  if (yLength != null) {
    physicalSizeY = parsePhysicalSize(
      yLength, childText(pixelUnit, "commonphase:y"));
  }

  Element zLength = getFirstChild(length, "commonparam:z");
  if (zLength != null) {
    physicalSizeZ = parsePhysicalSize(
      zLength, childText(pixelUnit, "commonphase:z"));
  }
}

private Length parsePhysicalSize(Element valueElement, String unit) {
  Double value = DataTools.parseDouble(valueElement.getTextContent());
  return FormatTools.getPhysicalSize(value, unit);
}

private void insertImageChannel(
  Element channelNode, Channel channel, int channelIndex)
{
  NodeList elementChannels =
    channelNode.getElementsByTagName("commonphase:elementChannel");

  if (elementChannels.getLength() == 0) {
    insertChannel(channelIndex, channel);
    return;
  }

  for (int i = 0; i < elementChannels.getLength(); i++) {
    Element component = (Element) elementChannels.item(i);
    Channel componentChannel = new Channel(channel);

    componentChannel.id = component.getAttribute("id");
    appendComponentName(componentChannel, component);

    int componentIndex = parseOrder(component);
    int totalIndex = channelIndex * 3 + componentIndex;
    insertChannel(totalIndex, componentChannel);
  }
}

private void appendComponentName(
  Channel componentChannel, Element component)
{
  String componentName = childText(component, "commonphase:name");
  if (componentName != null) {
    componentChannel.name += " - " + componentName;
  }
}

private void parseAcquisition(Element acquisition) throws FormatException {
  parseObjectives(acquisition);

  Element imagingParam = firstChild(acquisition,
    "commonimage:imagingParam", "lsmimage:imagingParam");
  if (imagingParam != null) {
    parseImagingParameters(imagingParam);
  }

  parseScannerSettings(acquisition);
  parseImagingMainLasers(acquisition);
  parseAcquisitionChannels(acquisition);
}

private void parseObjectives(Element acquisition) {
  Element microscopeConfiguration =
    getFirstChild(acquisition, "commonimage:microscopeConfiguration");
  if (microscopeConfiguration == null) {
    return;
  }

  NodeList objectiveLenses = microscopeConfiguration.getElementsByTagName(
    "commonimage:objectiveLens");

  for (int i = 0; i < objectiveLenses.getLength(); i++) {
    objectives.add(parseObjective((Element) objectiveLenses.item(i)));
  }
}

private Objective parseObjective(Element lens) {
  Objective objective = new Objective();

  objective.name = childText(lens, "opticalelement:displayName");
  objective.magnification =
    parseDoubleChild(lens, "opticalelement:magnification");
  objective.na = parseDoubleChild(lens, "opticalelement:naValue");
  objective.wd = parseDoubleChild(lens, "opticalelement:wdValue");
  objective.ri = parseDoubleChild(lens, "opticalelement:refraction");

  String immersion = childText(lens, "opticalelement:immersion");
  if (immersion != null) {
    objective.immersion = MetadataTools.getImmersion(immersion);
  }

  return objective;
}

private void parseImagingParameters(Element imagingParam)
  throws FormatException
{
  parseEnabledAxes(imagingParam);
  parseDetectors(imagingParam);
  parseMainLaserParameters(imagingParam);
  parsePixelResolution(imagingParam);
  parseFrameInterval(imagingParam);
}

private void parseEnabledAxes(Element imagingParam) throws FormatException {
  NodeList axes = imagingParam.getElementsByTagName("commonparam:axis");

  for (int i = 0; i < axes.getLength(); i++) {
    Element axis = (Element) axes.item(i);
    if (isEnabled(axis)) {
      parseAxis(axis);
    }
  }
}

private boolean isEnabled(Element element) {
  return "true".equals(element.getAttribute("enable")) &&
    (!element.hasAttribute("paramEnable") ||
      "true".equals(element.getAttribute("paramEnable")));
}

private void parseDetectors(Element imagingParam) {
  NodeList pmtNodes = imagingParam.getElementsByTagName("lsmparam:pmt");

  for (int i = 0; i < pmtNodes.getLength(); i++) {
    detectors.add(parseDetector((Element) pmtNodes.item(i)));
  }
}

private Detector parseDetector(Element pmt) {
  Detector detector = new Detector();

  detector.id = pmt.getAttribute("detectorId");
  detector.channelId = pmt.getAttribute("channelId");
  detector.voltage = parseDoubleChild(pmt, "lsmparam:voltage");
  detector.offset = parseDoubleChild(pmt, "lsmparam:offset");
  detector.gain = parseDoubleChild(pmt, "lsmparam:gain");

  return detector;
}

private void parseMainLaserParameters(Element imagingParam) {
  NodeList mainLasers =
    imagingParam.getElementsByTagName("lsmparam:mainLaser");

  for (int i = 0; i < mainLasers.getLength(); i++) {
    updateMainLaser((Element) mainLasers.item(i));
  }
}

private void updateMainLaser(Element mainLaser) {
  String dataId = mainLaser.getAttribute("laserDataId");
  Laser laser = findLaserByDataIdPrefix(dataId);
  if (laser == null) {
    return;
  }

  laser.dataId = dataId;
  laser.power = parseDoubleChild(mainLaser, "commonparam:power");
  laser.transmissivity =
    parseDoubleChild(mainLaser, "commonparam:transmissivity");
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
    physicalSizeX =
      parsePhysicalSizeChild(resolution, "commonparam:x");
  }
  if (physicalSizeY == null) {
    physicalSizeY =
      parsePhysicalSizeChild(resolution, "commonparam:y");
  }
  if (physicalSizeZ == null) {
    physicalSizeZ =
      parsePhysicalSizeChild(resolution, "commonparam:z");
  }
}

private Length parsePhysicalSizeChild(Element parent, String tagName) {
  Element value = getFirstChild(parent, tagName);
  return value == null ? null : parsePhysicalSize(value, null);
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
  if (configuration == null) {
    return;
  }

  Element usedScanner =
    getFirstChild(configuration, "lsmimage:scannerType");
  if (usedScanner == null) {
    return;
  }

  String scannerType = usedScanner.getTextContent();
  NodeList scanners =
    acquisition.getElementsByTagName("lsmimage:scannerSettings");

  for (int i = 0; i < scanners.getLength(); i++) {
    Element scanner = (Element) scanners.item(i);
    if (scannerType.equals(scanner.getAttribute("type"))) {
      parseScannerInterval(scanner);
    }
  }
}

private void parseScannerInterval(Element scanner) {
  Element parameter = getFirstChild(scanner, "lsmimage:param");
  Element speed = child(parameter, "lsmparam:speed");
  Element speedInformation =
    child(speed, "commonparam:speedInformation");
  Element seriesInterval =
    child(speedInformation, "commonparam:seriesInterval");

  if (seriesInterval != null && tStep == null) {
    tStep = DataTools.parseDouble(seriesInterval.getTextContent());
  }
}

private void parseImagingMainLasers(Element acquisition) {
  NodeList imagingMainLasers =
    acquisition.getElementsByTagName("lsmimage:imagingMainLaser");

  for (int i = 0; i < imagingMainLasers.getLength(); i++) {
    updateImagingMainLaser((Element) imagingMainLasers.item(i));
  }
}

private void updateImagingMainLaser(Element mainLaser) {
  if (!"true".equals(mainLaser.getAttribute("enable"))) {
    return;
  }

  Element wavelength =
    getFirstChild(mainLaser, "commonimage:wavelength");
  if (wavelength == null) {
    return;
  }

  String id = mainLaser.getAttribute("id");
  Double value = DataTools.parseDouble(wavelength.getTextContent());

  for (Laser laser : lasers) {
    if (id.equals(laser.dataId)) {
      laser.wavelength = value;
    }
  }
}

private void parseAcquisitionChannels(Element acquisition) {
  if (pixelBlocks.isEmpty()) {
    return;
  }

  removeChannelsWithoutPixelBlocks();

  boolean appendChannels = channels.isEmpty();
  NodeList channelLinkages =
    acquisition.getElementsByTagName("commonphase:channel");

  if (channelLinkages.getLength() == 0) {
    channelLinkages =
      acquisition.getElementsByTagName("lsmimage:channel");
  }

  for (int i = 0; i < channelLinkages.getLength(); i++) {
    parseChannel((Element) channelLinkages.item(i), appendChannels);
  }

  removeNullChannels();
}

private void removeChannelsWithoutPixelBlocks() {
  for (int i = channels.size() - 1; i >= 0; i--) {
    Channel channel = channels.get(i);
    if (channel == null || !hasPixelBlock(channel.id)) {
      channels.remove(i);
    }
  }
}

private boolean hasPixelBlock(String channelId) {
  if (channelId == null) {
    return false;
  }

  for (String uid : pixelBlocks.keySet()) {
    if (uid != null && uid.contains(channelId)) {
      return true;
    }
  }
  return false;
}

private void removeNullChannels() {
  for (int i = channels.size() - 1; i >= 0; i--) {
    if (channels.get(i) == null) {
      channels.remove(i);
    }
  }
}

private Element firstChild(
  Element parent, String primaryTag, String fallbackTag)
{
  Element result = child(parent, primaryTag);
  return result == null ? child(parent, fallbackTag) : result;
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

private Double parseDoubleChild(Element parent, String tagName) {
  String value = childText(parent, tagName);
  return value == null ? null : DataTools.parseDouble(value);
}