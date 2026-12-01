private void parseImageProperties(Element root) throws FormatException {
  CoreMetadata metadata = core.get(0);

  parseCreationDate(root);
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
  parseAcquisitionChannels(acquisition);
}

private void parseCreationDate(Element root) {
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
  parseAxes(imageInfo, "commonimage:axis");

  NodeList channelNodes =
    imageInfo.getElementsByTagName("commonphase:channel");
  for (int i = 0; i < channelNodes.getLength(); i++) {
    parseImageChannel((Element) channelNodes.item(i), metadata);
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

private void parseAxes(Element parent, String tagName) {
  NodeList axisNodes = parent.getElementsByTagName(tagName);
  for (int i = 0; i < axisNodes.getLength(); i++) {
    parseAxis((Element) axisNodes.item(i));
  }
}

private void parseImageChannel(Element channelNode, CoreMetadata metadata)
  throws FormatException
{
  Channel channel = new Channel();
  channel.id = channelNode.getAttribute("id");
  int index = parseOrder(channelNode);

  String name = childText(channelNode, "commonphase:name");
  if (name != null) {
    channel.name = name;
  }

  channel.pinhole = parseMicrometerLength(
    child(channelNode, "fvCommonphase:pinholeDiameter"));
  channel.excitation = parseExcitationWavelength(
    child(channelNode, "opticalelement:startWavelength"));
  channel.emission = parseEmissionWavelength(
    child(channelNode, "opticalelement:endWavelength"));

  parseImageDefinition(channelNode, metadata);
  parsePhysicalSizes(channelNode);
  insertImageChannel(channelNode, channel, index);
}

private int parseOrder(Element element) {
  return Integer.parseInt(element.getAttribute("order")) - 1;
}

private Length parseMicrometerLength(Element element) {
  Double value = parseDouble(element);
  return value == null ? null : new Length(value, UNITS.MICROMETER);
}

private Length parseExcitationWavelength(Element element)
  throws FormatException
{
  Double value = parseDouble(element);
  return value == null ? null : FormatTools.getExcitationWavelength(value);
}

private Length parseEmissionWavelength(Element element)
  throws FormatException
{
  Double value = parseDouble(element);
  return value == null ? null : FormatTools.getEmissionWavelength(value);
}

private void parseImageDefinition(
  Element channelNode, CoreMetadata metadata)
{
  Element definition =
    getFirstChild(channelNode, "commonphase:imageDefinition");
  if (definition == null) {
    return;
  }

  boolean rgb = "RGB".equalsIgnoreCase(
    trimmedChildText(definition, "commonphase:colorType"));

  Element depth = child(definition, "commonphase:depth");
  if (depth != null) {
    int bytes = Integer.parseInt(depth.getTextContent());
    metadata.pixelType =
      FormatTools.pixelTypeFromBytes(rgb ? bytes / 3 : bytes, false, false);
  }

  Element bitCount = child(definition, "commonphase:bitCounts");
  if (bitCount != null) {
    int bits = Integer.parseInt(bitCount.getTextContent());
    metadata.bitsPerPixel = rgb ? bits / 3 : bits;
  }
}

private void parsePhysicalSizes(Element channelNode) {
  Element lengths = getFirstChild(channelNode, "commonphase:length");
  if (lengths == null) {
    return;
  }

  Element units = getFirstChild(channelNode, "commonphase:pixelUnit");
  physicalSizeX = parsePhysicalSize(
    lengths, units, "commonparam:x", "commonphase:x", physicalSizeX);
  physicalSizeY = parsePhysicalSize(
    lengths, units, "commonparam:y", "commonphase:y", physicalSizeY);
  physicalSizeZ = parsePhysicalSize(
    lengths, units, "commonparam:z", "commonphase:z", physicalSizeZ);
}

private Length parsePhysicalSize(
  Element lengths,
  Element units,
  String lengthTag,
  String unitTag,
  Length currentValue)
{
  Element length = getFirstChild(lengths, lengthTag);
  if (length == null) {
    return currentValue;
  }

  Double value = DataTools.parseDouble(length.getTextContent());
  String unit = childText(units, unitTag);
  return FormatTools.getPhysicalSize(value, unit);
}

private void insertImageChannel(
  Element channelNode, Channel channel, int channelIndex)
{
  NodeList components =
    channelNode.getElementsByTagName("commonphase:elementChannel");
  if (components.getLength() == 0) {
    insertChannel(channelIndex, channel);
    return;
  }

  for (int i = 0; i < components.getLength(); i++) {
    Element component = (Element) components.item(i);
    Channel componentChannel = new Channel(channel);
    componentChannel.id = component.getAttribute("id");

    String componentName = childText(component, "commonphase:name");
    if (componentName != null) {
      componentChannel.name += " - " + componentName;
    }

    int componentIndex = parseOrder(component);
    insertChannel(channelIndex * 3 + componentIndex, componentChannel);
  }
}

private void parseObjectives(Element acquisition) {
  Element configuration =
    getFirstChild(acquisition, "commonimage:microscopeConfiguration");
  if (configuration == null) {
    return;
  }

  NodeList lenses =
    configuration.getElementsByTagName("commonimage:objectiveLens");
  for (int i = 0; i < lenses.getLength(); i++) {
    objectives.add(parseObjective((Element) lenses.item(i)));
  }
}

private Objective parseObjective(Element lens) {
  Objective objective = new Objective();
  objective.name = childText(lens, "opticalelement:displayName");
  objective.magnification =
    parseChildDouble(lens, "opticalelement:magnification");
  objective.na = parseChildDouble(lens, "opticalelement:naValue");
  objective.wd = parseChildDouble(lens, "opticalelement:wdValue");
  objective.ri = parseChildDouble(lens, "opticalelement:refraction");

  String immersion = childText(lens, "opticalelement:immersion");
  if (immersion != null) {
    objective.immersion = MetadataTools.getImmersion(immersion);
  }
  return objective;
}

private void parseImagingParameters(Element acquisition) {
  Element imagingParam = firstAvailableChild(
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

private void parseEnabledAxes(Element imagingParam) {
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
  NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
  for (int i = 0; i < pmts.getLength(); i++) {
    Element pmt = (Element) pmts.item(i);
    Detector detector = new Detector();
    detector.id = pmt.getAttribute("detectorId");
    detector.channelId = pmt.getAttribute("channelId");
    detector.voltage = parseChildDouble(pmt, "lsmparam:voltage");
    detector.offset = parseChildDouble(pmt, "lsmparam:offset");
    detector.gain = parseChildDouble(pmt, "lsmparam:gain");
    detectors.add(detector);
  }
}

private void parseMainLasers(Element imagingParam) {
  NodeList mainLasers =
    imagingParam.getElementsByTagName("lsmparam:mainLaser");
  for (int i = 0; i < mainLasers.getLength(); i++) {
    Element mainLaser = (Element) mainLasers.item(i);
    Laser laser = findLaserForDataId(mainLaser.getAttribute("laserDataId"));
    if (laser == null) {
      continue;
    }

    laser.dataId = mainLaser.getAttribute("laserDataId");
    laser.power = parseChildDouble(mainLaser, "commonparam:power");
    laser.transmissivity =
      parseChildDouble(mainLaser, "commonparam:transmissivity");
  }
}

private Laser findLaserForDataId(String dataId) {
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
    physicalSizeX = parsePhysicalSize(resolution, "commonparam:x");
  }
  if (physicalSizeY == null) {
    physicalSizeY = parsePhysicalSize(resolution, "commonparam:y");
  }
  if (physicalSizeZ == null) {
    physicalSizeZ = parsePhysicalSize(resolution, "commonparam:z");
  }
}

private Length parsePhysicalSize(Element parent, String tagName) {
  Double value = parseChildDouble(parent, tagName);
  return value == null ? null : FormatTools.getPhysicalSize(value, null);
}

private void parseFrameInterval(Element imagingParam) {
  Element frameInterval =
    getFirstChild(imagingParam, "fvCommonparam:specifiedFrameInterval");
  if (frameInterval == null) {
    return;
  }

  String frameCount = childText(frameInterval, "commonparam:frameCount");
  Double interval = parseChildDouble(frameInterval, "commonparam:interval");
  if (frameCount != null && interval != null) {
    timestampAdjustments.put(Integer.parseInt(frameCount), interval);
  }
}

private void parseScannerSettings(Element acquisition) {
  Element configuration =
    getFirstChild(acquisition, "commonimage:configuration");
  if (configuration == null || tStep != null) {
    return;
  }

  String scannerType = childText(configuration, "lsmimage:scannerType");
  if (scannerType == null) {
    return;
  }

  NodeList scanners =
    acquisition.getElementsByTagName("lsmimage:scannerSettings");
  for (int i = 0; i < scanners.getLength() && tStep == null; i++) {
    Element scanner = (Element) scanners.item(i);
    if (scannerType.equals(scanner.getAttribute("type"))) {
      tStep = parseScannerSeriesInterval(scanner);
    }
  }
}

private Double parseScannerSeriesInterval(Element scanner) {
  Element parameters = child(scanner, "lsmimage:param");
  Element speed = child(parameters, "lsmparam:speed");
  Element speedInformation =
    child(speed, "commonparam:speedInformation");
  return parseChildDouble(speedInformation, "commonparam:seriesInterval");
}

private void parseImagingMainLasers(Element acquisition) {
  NodeList mainLasers =
    acquisition.getElementsByTagName("lsmimage:imagingMainLaser");
  for (int i = 0; i < mainLasers.getLength(); i++) {
    Element mainLaser = (Element) mainLasers.item(i);
    if (!"true".equals(mainLaser.getAttribute("enable"))) {
      continue;
    }

    Double wavelength =
      parseChildDouble(mainLaser, "commonimage:wavelength");
    if (wavelength != null) {
      setLaserWavelength(mainLaser.getAttribute("id"), wavelength);
    }
  }
}

private void setLaserWavelength(String dataId, Double wavelength) {
  for (Laser laser : lasers) {
    if (dataId.equals(laser.dataId)) {
      laser.wavelength = wavelength;
    }
  }
}

private void parseAcquisitionChannels(Element acquisition)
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
  channels.removeIf(channel ->
    channel == null || !hasPixelBlockForChannel(channel.id));
}

private boolean hasPixelBlockForChannel(String channelId) {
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
  Element child = getFirstChild(parent, primaryTag);
  return child == null ? getFirstChild(parent, fallbackTag) : child;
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

private Double parseChildDouble(Element parent, String tagName) {
  return parseDouble(child(parent, tagName));
}

private Double parseDouble(Element element) {
  return element == null
    ? null
    : DataTools.parseDouble(element.getTextContent());
}