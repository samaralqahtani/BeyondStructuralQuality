private void parseImageProperties(Element root) throws FormatException {
  CoreMetadata metadata = core.get(0);

  parseCreationDate(root);
  parseLasers(root);

  Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
  if (imageInfo != null) {
    parseImageInfo(imageInfo, metadata);
  }

  removeNullChannels();

  Element acquisition = firstChild(
    root, "commonimage:acquisition", "lsmimage:acquisition");
  if (acquisition != null) {
    parseAcquisition(acquisition);
  }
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

private void parseImageInfo(Element imageInfo, CoreMetadata metadata)
  throws FormatException
{
  if (getSizeX() == 0) {
    Integer width = parseIntegerChild(imageInfo, "commonimage:width");
    if (width != null) {
      metadata.sizeX = width;
    }
  }

  if (getSizeY() == 0) {
    Integer height = parseIntegerChild(imageInfo, "commonimage:height");
    if (height != null) {
      metadata.sizeY = height;
    }
  }

  parseAxes(imageInfo, "commonimage:axis", false);

  NodeList channelNodes =
    imageInfo.getElementsByTagName("commonphase:channel");
  for (int i = 0; i < channelNodes.getLength(); i++) {
    parseImageChannel((Element) channelNodes.item(i), metadata);
  }
}

private void parseImageChannel(Element channelNode, CoreMetadata metadata)
  throws FormatException
{
  Channel channel = new Channel();
  channel.id = channelNode.getAttribute("id");
  int channelIndex = parseOrder(channelNode);

  String name = childText(channelNode, "commonphase:name");
  if (name != null) {
    channel.name = name;
  }

  Double pinhole = parseDoubleChild(
    channelNode, "fvCommonphase:pinholeDiameter");
  if (pinhole != null) {
    channel.pinhole = new Length(pinhole, UNITS.MICROMETER);
  }

  Double excitation = parseDoubleChild(
    channelNode, "opticalelement:startWavelength");
  if (excitation != null) {
    channel.excitation = FormatTools.getExcitationWavelength(excitation);
  }

  Double emission = parseDoubleChild(
    channelNode, "opticalelement:endWavelength");
  if (emission != null) {
    channel.emission = FormatTools.getEmissionWavelength(emission);
  }

  parseImageDefinition(channelNode, metadata);
  parsePhysicalSizes(channelNode);
  insertImageChannel(channelNode, channel, channelIndex);
}

private void parseImageDefinition(Element channelNode, CoreMetadata metadata)
  throws FormatException
{
  Element definition =
    getFirstChild(channelNode, "commonphase:imageDefinition");
  if (definition == null) {
    return;
  }

  String colorType = childText(definition, "commonphase:colorType");
  boolean rgb = colorType != null &&
    "RGB".equalsIgnoreCase(colorType.trim());

  Integer depth = parseIntegerChild(definition, "commonphase:depth");
  if (depth != null) {
    int bytes = rgb ? depth / 3 : depth;
    metadata.pixelType =
      FormatTools.pixelTypeFromBytes(bytes, false, false);
  }

  Integer bitCount =
    parseIntegerChild(definition, "commonphase:bitCounts");
  if (bitCount != null) {
    metadata.bitsPerPixel = rgb ? bitCount / 3 : bitCount;
  }
}

private void parsePhysicalSizes(Element channelNode) {
  Element length = getFirstChild(channelNode, "commonphase:length");
  if (length == null) {
    return;
  }

  Element pixelUnit =
    getFirstChild(channelNode, "commonphase:pixelUnit");

  Length x = parsePhysicalSize(
    length, pixelUnit, "commonparam:x", "commonphase:x");
  if (x != null || child(length, "commonparam:x") != null) {
    physicalSizeX = x;
  }

  Length y = parsePhysicalSize(
    length, pixelUnit, "commonparam:y", "commonphase:y");
  if (y != null || child(length, "commonparam:y") != null) {
    physicalSizeY = y;
  }

  Length z = parsePhysicalSize(
    length, pixelUnit, "commonparam:z", "commonphase:z");
  if (z != null || child(length, "commonparam:z") != null) {
    physicalSizeZ = z;
  }
}

private Length parsePhysicalSize(
  Element length, Element pixelUnit, String valueTag, String unitTag)
{
  Element valueElement = child(length, valueTag);
  if (valueElement == null) {
    return null;
  }

  Double value = DataTools.parseDouble(valueElement.getTextContent());
  String unit = childText(pixelUnit, unitTag);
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
    appendComponentName(componentChannel, component);

    int componentIndex = parseOrder(component);
    insertChannel(channelIndex * 3 + componentIndex, componentChannel);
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

private int parseOrder(Element element) {
  return Integer.parseInt(element.getAttribute("order")) - 1;
}

private void parseAcquisition(Element acquisition) throws FormatException {
  parseObjectives(acquisition);

  Element imagingParam = firstChild(
    acquisition, "commonimage:imagingParam", "lsmimage:imagingParam");
  if (imagingParam != null) {
    parseImagingParameters(imagingParam);
  }

  parseScannerSettings(acquisition);
  parseImagingMainLasers(acquisition);
  reconcileChannels(acquisition);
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
  NodeList pmts = imagingParam.getElementsByTagName("lsmparam:pmt");
  for (int i = 0; i < pmts.getLength(); i++) {
    Element pmt = (Element) pmts.item(i);
    Detector detector = new Detector();

    detector.id = pmt.getAttribute("detectorId");
    detector.channelId = pmt.getAttribute("channelId");
    detector.voltage = parseDoubleChild(pmt, "lsmparam:voltage");
    detector.offset = parseDoubleChild(pmt, "lsmparam:offset");
    detector.gain = parseDoubleChild(pmt, "lsmparam:gain");

    detectors.add(detector);
  }
}

private void parseMainLasers(Element imagingParam) {
  NodeList mainLasers =
    imagingParam.getElementsByTagName("lsmparam:mainLaser");

  for (int i = 0; i < mainLasers.getLength(); i++) {
    Element mainLaser = (Element) mainLasers.item(i);
    Laser laser = findLaser(mainLaser.getAttribute("laserDataId"));
    if (laser == null) {
      continue;
    }

    laser.dataId = mainLaser.getAttribute("laserDataId");
    laser.power = parseDoubleChild(mainLaser, "commonparam:power");
    laser.transmissivity =
      parseDoubleChild(mainLaser, "commonparam:transmissivity");
  }
}

private Laser findLaser(String dataId) {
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
      parseResolution(resolution, "commonparam:x");
  }
  if (physicalSizeY == null) {
    physicalSizeY =
      parseResolution(resolution, "commonparam:y");
  }
  if (physicalSizeZ == null) {
    physicalSizeZ =
      parseResolution(resolution, "commonparam:z");
  }
}

private Length parseResolution(Element resolution, String tagName) {
  Element value = getFirstChild(resolution, tagName);
  if (value == null) {
    return null;
  }

  return FormatTools.getPhysicalSize(
    DataTools.parseDouble(value.getTextContent()), null);
}

private void parseFrameInterval(Element imagingParam) {
  Element frameInterval = getFirstChild(
    imagingParam, "fvCommonparam:specifiedFrameInterval");
  if (frameInterval == null) {
    return;
  }

  Integer frameCount =
    parseIntegerChild(frameInterval, "commonparam:frameCount");
  Element interval = getFirstChild(frameInterval, "commonparam:interval");
  if (frameCount != null && interval != null) {
    timestampAdjustments.put(
      frameCount, DataTools.parseDouble(interval.getTextContent()));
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
    Element mainLaser = (Element) imagingMainLasers.item(i);
    if (!"true".equals(mainLaser.getAttribute("enable"))) {
      continue;
    }

    Double wavelength =
      parseDoubleChild(mainLaser, "commonimage:wavelength");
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

private void reconcileChannels(Element acquisition)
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
    channel == null || !hasPixelBlock(channel.id));
}

private boolean hasPixelBlock(String channelId) {
  for (String uid : pixelBlocks.keySet()) {
    if (uid.indexOf(channelId) >= 0) {
      return true;
    }
  }
  return false;
}

private void removeNullChannels() {
  channels.removeIf(Objects::isNull);
}

private Element firstChild(Element parent, String... names) {
  for (String name : names) {
    Element result = child(parent, name);
    if (result != null) {
      return result;
    }
  }
  return null;
}

private Element child(Element parent, String name) {
  return parent == null ? null : getFirstChild(parent, name);
}

private String childText(Element parent, String name) {
  Element element = child(parent, name);
  return element == null ? null : element.getTextContent();
}

private Double parseDoubleChild(Element parent, String name) {
  String value = childText(parent, name);
  return value == null ? null : DataTools.parseDouble(value);
}

private Integer parseIntegerChild(Element parent, String name) {
  String value = childText(parent, name);
  return value == null ? null : Integer.parseInt(value);
}