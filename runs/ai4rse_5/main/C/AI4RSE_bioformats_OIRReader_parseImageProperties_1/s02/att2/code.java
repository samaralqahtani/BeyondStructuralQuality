private void parseImageProperties(Element root) throws FormatException {
  parseGeneralProperties(root);
  parseLasers(root);
  parseImageInfo(root);
  removeNullChannels();
  parseAcquisition(root);
}

private void parseGeneralProperties(Element root) {
  Element general = getFirstChild(root, "commonimage:general");
  Element creationDate = getChild(general, "base:creationDateTime");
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
    Element laserElement = (Element) laserNodes.item(i);
    Laser laser = new Laser();
    laser.id = getChildText(laserElement, "commonimage:id");
    laser.name = getChildText(laserElement, "commonimage:name");
    lasers.add(laser);
  }
}

private void parseImageInfo(Element root) throws FormatException {
  Element imageInfo = getFirstChild(root, "commonimage:imageInfo");
  if (imageInfo == null) {
    return;
  }

  parseImageDimensions(imageInfo);
  parseImageAxes(imageInfo);
  parseImageChannels(imageInfo);
}

private void parseImageDimensions(Element imageInfo) {
  CoreMetadata metadata = core.get(0);
  Element width = getFirstChild(imageInfo, "commonimage:width");
  Element height = getFirstChild(imageInfo, "commonimage:height");

  if (width != null && getSizeX() == 0) {
    metadata.sizeX = Integer.parseInt(width.getTextContent());
  }
  if (height != null && getSizeY() == 0) {
    metadata.sizeY = Integer.parseInt(height.getTextContent());
  }
}

private void parseImageAxes(Element imageInfo) {
  NodeList axisNodes = imageInfo.getElementsByTagName("commonimage:axis");
  for (int i = 0; i < axisNodes.getLength(); i++) {
    parseAxis((Element) axisNodes.item(i));
  }
}

private void parseImageChannels(Element imageInfo) throws FormatException {
  NodeList channelNodes =
    imageInfo.getElementsByTagName("commonphase:channel");

  for (int i = 0; i < channelNodes.getLength(); i++) {
    parseImageChannel((Element) channelNodes.item(i));
  }
}

private void parseImageChannel(Element channelElement)
  throws FormatException
{
  Channel channel = new Channel();
  channel.id = channelElement.getAttribute("id");
  int channelIndex = parseOrder(channelElement);

  channel.name = getChildText(channelElement, "commonphase:name");
  parseChannelPinhole(channelElement, channel);
  parseChannelWavelengths(channelElement, channel);
  parseChannelImageDefinition(channelElement);
  parsePhysicalSizes(channelElement);
  insertImageChannel(channelElement, channel, channelIndex);
}

private int parseOrder(Element element) {
  return Integer.parseInt(element.getAttribute("order")) - 1;
}

private void parseChannelPinhole(
  Element channelElement, Channel channel)
{
  Double pinholeSize =
    getChildDouble(channelElement, "fvCommonphase:pinholeDiameter");

  if (pinholeSize != null) {
    channel.pinhole = new Length(pinholeSize, UNITS.MICROMETER);
  }
}

private void parseChannelWavelengths(
  Element channelElement, Channel channel) throws FormatException
{
  Double excitation =
    getChildDouble(channelElement, "opticalelement:startWavelength");
  Double emission =
    getChildDouble(channelElement, "opticalelement:endWavelength");

  if (excitation != null) {
    channel.excitation =
      FormatTools.getExcitationWavelength(excitation);
  }
  if (emission != null) {
    channel.emission =
      FormatTools.getEmissionWavelength(emission);
  }
}

private void parseChannelImageDefinition(Element channelElement)
  throws FormatException
{
  Element imageDefinition =
    getFirstChild(channelElement, "commonphase:imageDefinition");

  if (imageDefinition == null) {
    return;
  }

  CoreMetadata metadata = core.get(0);
  boolean rgb = isRgb(imageDefinition);

  Element depth =
    getFirstChild(imageDefinition, "commonphase:depth");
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

private boolean isRgb(Element imageDefinition) {
  String colorType =
    getChildText(imageDefinition, "commonphase:colorType");

  return colorType != null &&
    "RGB".equalsIgnoreCase(colorType.trim());
}

private void parsePhysicalSizes(Element channelElement) {
  Element length =
    getFirstChild(channelElement, "commonphase:length");
  if (length == null) {
    return;
  }

  Element pixelUnit =
    getFirstChild(channelElement, "commonphase:pixelUnit");

  physicalSizeX = parsePhysicalSize(
    length, pixelUnit, "commonparam:x", "commonphase:x",
    physicalSizeX);
  physicalSizeY = parsePhysicalSize(
    length, pixelUnit, "commonparam:y", "commonphase:y",
    physicalSizeY);
  physicalSizeZ = parsePhysicalSize(
    length, pixelUnit, "commonparam:z", "commonphase:z",
    physicalSizeZ);
}

private Length parsePhysicalSize(
  Element length,
  Element pixelUnit,
  String valueTag,
  String unitTag,
  Length currentValue)
{
  Element valueElement = getFirstChild(length, valueTag);
  if (valueElement == null) {
    return currentValue;
  }

  Element unitElement = getChild(pixelUnit, unitTag);
  Double value = DataTools.parseDouble(valueElement.getTextContent());
  String unit =
    unitElement == null ? null : unitElement.getTextContent();

  return FormatTools.getPhysicalSize(value, unit);
}

private void insertImageChannel(
  Element channelElement, Channel channel, int channelIndex)
{
  NodeList componentNodes =
    channelElement.getElementsByTagName(
      "commonphase:elementChannel");

  if (componentNodes.getLength() == 0) {
    insertChannel(channelIndex, channel);
    return;
  }

  for (int i = 0; i < componentNodes.getLength(); i++) {
    Element component = (Element) componentNodes.item(i);
    Channel componentChannel = new Channel(channel);
    componentChannel.id = component.getAttribute("id");

    String componentName =
      getChildText(component, "commonphase:name");
    if (componentName != null) {
      componentChannel.name += " - " + componentName;
    }

    int totalIndex =
      channelIndex * 3 + parseOrder(component);
    insertChannel(totalIndex, componentChannel);
  }
}

private void parseAcquisition(Element root) throws FormatException {
  Element acquisition = getFirstAvailableChild(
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

private void parseObjectives(Element acquisition)
  throws FormatException
{
  Element microscopeConfiguration = getFirstChild(
    acquisition, "commonimage:microscopeConfiguration");

  if (microscopeConfiguration == null) {
    return;
  }

  NodeList objectiveNodes =
    microscopeConfiguration.getElementsByTagName(
      "commonimage:objectiveLens");

  for (int i = 0; i < objectiveNodes.getLength(); i++) {
    objectives.add(
      parseObjective((Element) objectiveNodes.item(i)));
  }
}

private Objective parseObjective(Element lens)
  throws FormatException
{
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

  String immersion =
    getChildText(lens, "opticalelement:immersion");
  if (immersion != null) {
    objective.immersion =
      MetadataTools.getImmersion(immersion);
  }

  return objective;
}

private void parseImagingParameters(Element acquisition)
  throws FormatException
{
  Element imagingParam = getFirstAvailableChild(
    acquisition,
    "commonimage:imagingParam",
    "lsmimage:imagingParam");

  if (imagingParam == null) {
    return;
  }

  parseEnabledAxes(imagingParam);
  parseDetectors(imagingParam);
  parseMainLaserParameters(imagingParam);
  parsePixelResolution(imagingParam);
  parseFrameInterval(imagingParam);
}

private void parseEnabledAxes(Element imagingParam) {
  NodeList axes =
    imagingParam.getElementsByTagName("commonparam:axis");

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
  NodeList pmtNodes =
    imagingParam.getElementsByTagName("lsmparam:pmt");

  for (int i = 0; i < pmtNodes.getLength(); i++) {
    Element pmt = (Element) pmtNodes.item(i);
    Detector detector = new Detector();

    detector.id = pmt.getAttribute("detectorId");
    detector.channelId = pmt.getAttribute("channelId");
    detector.voltage =
      getChildDouble(pmt, "lsmparam:voltage");
    detector.offset =
      getChildDouble(pmt, "lsmparam:offset");
    detector.gain =
      getChildDouble(pmt, "lsmparam:gain");

    detectors.add(detector);
  }
}

private void parseMainLaserParameters(Element imagingParam) {
  NodeList mainLaserNodes =
    imagingParam.getElementsByTagName("lsmparam:mainLaser");

  for (int i = 0; i < mainLaserNodes.getLength(); i++) {
    Element mainLaser = (Element) mainLaserNodes.item(i);
    String dataId = mainLaser.getAttribute("laserDataId");
    Laser laser = findLaserForDataId(dataId);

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

private Length parseResolution(
  Element resolution, String tagName)
{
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
  Element usedScanner =
    getChild(configuration, "lsmimage:scannerType");

  if (usedScanner == null) {
    return;
  }

  String scannerType = usedScanner.getTextContent();
  NodeList scanners =
    acquisition.getElementsByTagName("lsmimage:scannerSettings");

  for (int i = 0; i < scanners.getLength(); i++) {
    Element scanner = (Element) scanners.item(i);
    if (scannerType.equals(scanner.getAttribute("type"))) {
      parseScannerTimeStep(scanner);
    }
  }
}

private void parseScannerTimeStep(Element scanner) {
  Element parameter =
    getFirstChild(scanner, "lsmimage:param");
  Element speed =
    getChild(parameter, "lsmparam:speed");
  Element speedInformation =
    getChild(speed, "commonparam:speedInformation");
  Element seriesInterval =
    getChild(speedInformation, "commonparam:seriesInterval");

  if (seriesInterval != null && tStep == null) {
    tStep =
      DataTools.parseDouble(seriesInterval.getTextContent());
  }
}

private void parseImagingMainLasers(Element acquisition) {
  NodeList mainLaserNodes =
    acquisition.getElementsByTagName(
      "lsmimage:imagingMainLaser");

  for (int i = 0; i < mainLaserNodes.getLength(); i++) {
    Element mainLaser = (Element) mainLaserNodes.item(i);
    if (!"true".equals(mainLaser.getAttribute("enable"))) {
      continue;
    }

    Double wavelength =
      getChildDouble(mainLaser, "commonimage:wavelength");
    if (wavelength != null) {
      assignLaserWavelength(
        mainLaser.getAttribute("id"), wavelength);
    }
  }
}

private void assignLaserWavelength(
  String dataId, Double wavelength)
{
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
    parseChannel(
      (Element) channelLinkages.item(i), appendChannels);
  }

  removeNullChannels();
}

private void removeChannelsWithoutPixelBlocks() {
  channels.removeIf(channel ->
    channel == null ||
      !hasPixelBlockForChannel(channel.id));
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

private Element getFirstAvailableChild(
  Element parent, String primaryName, String fallbackName)
{
  Element result = getFirstChild(parent, primaryName);
  return result == null
    ? getFirstChild(parent, fallbackName)
    : result;
}

private Element getChild(Element parent, String name) {
  return parent == null ? null : getFirstChild(parent, name);
}

private String getChildText(Element parent, String name) {
  Element child = getChild(parent, name);
  return child == null ? null : child.getTextContent();
}

private Double getChildDouble(Element parent, String name) {
  String value = getChildText(parent, name);
  return value == null ? null : DataTools.parseDouble(value);
}