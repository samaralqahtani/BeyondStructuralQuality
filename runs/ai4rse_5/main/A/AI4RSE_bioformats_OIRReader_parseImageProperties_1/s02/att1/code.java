private void parseImageProperties(Element root) throws FormatException {
  CoreMetadata metadata = core.get(0);

  parseGeneralProperties(root);
  parseLasers(root);
  parseImageInfo(root, metadata);
  removeNullChannels();

  Element acquisition = getFirstAvailableChild(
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

private void parseGeneralProperties(Element root) {
  Element general = getFirstChild(root, "commonimage:general");
  Element creationDate = getFirstChildSafe(general, "base:creationDateTime");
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
    laser.id = getChildText(laserNode, "commonimage:id");
    laser.name = getChildText(laserNode, "commonimage:name");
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
  channel.name = getChildText(channelNode, "commonphase:name");

  parseChannelOpticalProperties(channelNode, channel);
  parseChannelImageDefinition(channelNode, channel, metadata);
  parseChannelPhysicalSizes(channelNode);
  insertImageChannel(channelNode, channel, channelIndex);
}

private void parseChannelOpticalProperties(
  Element channelNode, Channel channel)
{
  Double pinhole = getChildDouble(
    channelNode, "fvCommonphase:pinholeDiameter");
  if (pinhole != null) {
    channel.pinhole = new Length(pinhole, UNITS.MICROMETER);
  }

  Double excitation = getChildDouble(
    channelNode, "opticalelement:startWavelength");
  if (excitation != null) {
    channel.excitation =
      FormatTools.getExcitationWavelength(excitation);
  }

  Double emission = getChildDouble(
    channelNode, "opticalelement:endWavelength");
  if (emission != null) {
    channel.emission = FormatTools.getEmissionWavelength(emission);
  }
}

private void parseChannelImageDefinition(
  Element channelNode, Channel channel, CoreMetadata metadata)
{
  Element imageDefinition =
    getFirstChild(channelNode, "commonphase:imageDefinition");
  if (imageDefinition == null) {
    return;
  }

  String colorType =
    getChildText(imageDefinition, "commonphase:colorType");
  boolean rgb = colorType != null &&
    "RGB".equalsIgnoreCase(colorType.trim());

  Element depth = getFirstChild(imageDefinition, "commonphase:depth");
  if (depth != null) {
    int bytes = Integer.parseInt(depth.getTextContent());
    if (rgb) {
      bytes /= 3;
    }
    metadata.pixelType =
      FormatTools.pixelTypeFromBytes(bytes, false, false);
  }

  Element bitCount =
    getFirstChild(imageDefinition, "commonphase:bitCounts");
  if (bitCount != null) {
    metadata.bitsPerPixel =
      Integer.parseInt(bitCount.getTextContent());
    if (rgb) {
      metadata.bitsPerPixel /= 3;
    }
  }
}

private void parseChannelPhysicalSizes(Element channelNode) {
  Element length = getFirstChild(channelNode, "commonphase:length");
  if (length == null) {
    return;
  }

  Element pixelUnit =
    getFirstChild(channelNode, "commonphase:pixelUnit");

  physicalSizeX = parsePhysicalSize(
    length, pixelUnit, "commonparam:x", "commonphase:x", physicalSizeX);
  physicalSizeY = parsePhysicalSize(
    length, pixelUnit, "commonparam:y", "commonphase:y", physicalSizeY);
  physicalSizeZ = parsePhysicalSize(
    length, pixelUnit, "commonparam:z", "commonphase:z", physicalSizeZ);
}

private <T> T parsePhysicalSize(
  Element length,
  Element pixelUnit,
  String lengthTag,
  String unitTag,
  T currentValue)
{
  Element lengthElement = getFirstChild(length, lengthTag);
  if (lengthElement == null) {
    return currentValue;
  }

  Double value = DataTools.parseDouble(lengthElement.getTextContent());
  String unit = getChildText(pixelUnit, unitTag);

  @SuppressWarnings("unchecked")
  T physicalSize = (T) FormatTools.getPhysicalSize(value, unit);
  return physicalSize;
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
  String componentName =
    getChildText(component, "commonphase:name");
  if (componentName != null) {
    componentChannel.name += " - " + componentName;
  }
}

private int parseOrder(Element element) {
  return Integer.parseInt(element.getAttribute("order")) - 1;
}

private void parseObjectives(Element acquisition) {
  Element microscopeConfiguration = getFirstChild(
    acquisition, "commonimage:microscopeConfiguration");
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

  objective.name =
    getChildText(lens, "opticalelement:displayName");
  objective.magnification =
    getChildDouble(lens, "opticalelement:magnification");
  objective.na =
    getChildDouble(lens, "opticalelement:naValue");
  objective.wd =
    getChildDouble(lens, "opticalelement:wdValue");
  objective.ri =
    getChildDouble(lens, "opticalelement:refraction");

  String immersion = getChildText(lens, "opticalelement:immersion");
  if (immersion != null) {
    objective.immersion = MetadataTools.getImmersion(immersion);
  }

  return objective;
}

private void parseImagingParameters(Element acquisition)
  throws FormatException
{
  Element imagingParam = getFirstAvailableChild(
    acquisition, "commonimage:imagingParam", "lsmimage:imagingParam");
  if (imagingParam == null) {
    return;
  }

  parseEnabledAxes(imagingParam);
  parseDetectors(imagingParam);
  parseMainLasers(imagingParam);
  parsePixelResolution(imagingParam);
  parseFrameInterval(imagingParam);
}

private void parseEnabledAxes(Element imagingParam) throws FormatException {
  NodeList axes = imagingParam.getElementsByTagName("commonparam:axis");
  for (int i = 0; i < axes.getLength(); i++) {
    Element axis = (Element) axes.item(i);
    if (isEnabledAxis(axis)) {
      parseAxis(axis);
    }
  }
}

private boolean isEnabledAxis(Element axis) {
  return axis.hasAttribute("enable") &&
    "true".equals(axis.getAttribute("enable")) &&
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
    detector.voltage = getChildDouble(pmt, "lsmparam:voltage");
    detector.offset = getChildDouble(pmt, "lsmparam:offset");
    detector.gain = getChildDouble(pmt, "lsmparam:gain");

    detectors.add(detector);
  }
}

private void parseMainLasers(Element imagingParam) {
  NodeList mainLasers =
    imagingParam.getElementsByTagName("lsmparam:mainLaser");

  for (int i = 0; i < mainLasers.getLength(); i++) {
    Element mainLaser = (Element) mainLasers.item(i);
    String dataId = mainLaser.getAttribute("laserDataId");
    Laser laser = findLaserByDataIdPrefix(dataId);

    if (laser == null) {
      continue;
    }

    laser.dataId = dataId;
    laser.power =
      getChildDouble(mainLaser, "commonparam:power");
    laser.transmissivity =
      getChildDouble(mainLaser, "commonparam:transmissivity");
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
    physicalSizeX = getPhysicalSize(resolution, "commonparam:x");
  }
  if (physicalSizeY == null) {
    physicalSizeY = getPhysicalSize(resolution, "commonparam:y");
  }
  if (physicalSizeZ == null) {
    physicalSizeZ = getPhysicalSize(resolution, "commonparam:z");
  }
}

private <T> T getPhysicalSize(Element parent, String tagName) {
  Element valueElement = getFirstChild(parent, tagName);
  if (valueElement == null) {
    return null;
  }

  Double value = DataTools.parseDouble(valueElement.getTextContent());
  @SuppressWarnings("unchecked")
  T physicalSize = (T) FormatTools.getPhysicalSize(value, null);
  return physicalSize;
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
  if (tStep != null) {
    return;
  }

  Element configuration =
    getFirstChild(acquisition, "commonimage:configuration");
  Element usedScanner =
    getFirstChildSafe(configuration, "lsmimage:scannerType");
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
  Element parameters = getFirstChild(scanner, "lsmimage:param");
  Element speed = getFirstChildSafe(parameters, "lsmparam:speed");
  Element speedInformation =
    getFirstChildSafe(speed, "commonparam:speedInformation");
  Element seriesInterval =
    getFirstChildSafe(speedInformation, "commonparam:seriesInterval");

  if (seriesInterval != null && tStep == null) {
    tStep = DataTools.parseDouble(seriesInterval.getTextContent());
  }
}

private void parseImagingMainLasers(Element acquisition) {
  NodeList mainLasers =
    acquisition.getElementsByTagName("lsmimage:imagingMainLaser");

  for (int i = 0; i < mainLasers.getLength(); i++) {
    Element mainLaser = (Element) mainLasers.item(i);
    if (!"true".equals(mainLaser.getAttribute("enable"))) {
      continue;
    }

    Element wavelength =
      getFirstChild(mainLaser, "commonimage:wavelength");
    if (wavelength == null) {
      continue;
    }

    updateLaserWavelength(
      mainLaser.getAttribute("id"),
      DataTools.parseDouble(wavelength.getTextContent()));
  }
}

private void updateLaserWavelength(String dataId, Double wavelength) {
  for (Laser laser : lasers) {
    if (dataId.equals(laser.dataId)) {
      laser.wavelength = wavelength;
    }
  }
}

private void parseChannelLinkages(Element acquisition)
  throws FormatException
{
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
  for (int i = 0; i < channels.size(); i++) {
    Channel channel = channels.get(i);
    if (!hasPixelBlock(channel.id)) {
      channels.remove(i);
      i--;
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
  for (int i = 0; i < channels.size(); i++) {
    if (channels.get(i) == null) {
      channels.remove(i);
      i--;
    }
  }
}

private Element getFirstAvailableChild(
  Element parent, String primaryTag, String fallbackTag)
{
  Element child = getFirstChildSafe(parent, primaryTag);
  return child != null
    ? child
    : getFirstChildSafe(parent, fallbackTag);
}

private Element getFirstChildSafe(Element parent, String tagName) {
  return parent == null ? null : getFirstChild(parent, tagName);
}

private String getChildText(Element parent, String tagName) {
  Element child = getFirstChildSafe(parent, tagName);
  return child == null ? null : child.getTextContent();
}

private Double getChildDouble(Element parent, String tagName) {
  String value = getChildText(parent, tagName);
  return value == null ? null : DataTools.parseDouble(value);
}