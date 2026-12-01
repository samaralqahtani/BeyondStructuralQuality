private void translateInformation(Element root) throws FormatException {
  NodeList informationNodes = root.getElementsByTagName("Information");
  if (informationNodes == null || informationNodes.getLength() == 0) {
    return;
  }

  Element information = (Element) informationNodes.item(0);
  translateImage(getFirstNode(information, "Image"));
  translateUser(getFirstNode(information, "User"));
  translateEnvironment(getFirstNode(information, "Environment"));
  translateInstrument(getFirstNode(information, "Instrument"));
  translateDocument(getFirstNode(information, "Document"));
}

private void translateImage(Element image) {
  if (image == null) {
    return;
  }

  String bitCount = getFirstNodeValue(image, "ComponentBitCount");
  if (bitCount != null) {
    core.get(0).bitsPerPixel = Integer.parseInt(bitCount);
  }

  acquiredDate = getFirstNodeValue(image, "AcquisitionDateAndTime");
  translateObjectiveSettings(getFirstNode(image, "ObjectiveSettings"));

  String sizeV = getFirstNodeValue(image, "SizeV");
  if (sizeV != null && angles == 1) {
    angles = Integer.parseInt(sizeV);
  }

  Element dimensions = getFirstNode(image, "Dimensions");
  translateTimeIncrement(dimensions);
  translateScenes(dimensions);
  translateChannels(image, dimensions);
}

private void translateObjectiveSettings(Element objectiveSettings) {
  correctionCollar = getFirstNodeValue(objectiveSettings, "CorrectionCollar");
  medium = getFirstNodeValue(objectiveSettings, "Medium");
  refractiveIndex = getFirstNodeValue(objectiveSettings, "RefractiveIndex");
}

private void translateTimeIncrement(Element dimensions) {
  Element time = getFirstNode(dimensions, "T");
  Element positions = getFirstNode(time, "Positions");
  Element interval = getFirstNode(positions, "Interval");
  Element increment = getFirstNode(interval, "Increment");

  if (increment != null) {
    timeIncrement = new Time(
      DataTools.parseDouble(increment.getTextContent()), UNITS.SECOND);
  }
}

private void translateScenes(Element dimensions) {
  Element spatialDimension = getFirstNode(dimensions, "S");
  if (spatialDimension == null) {
    return;
  }

  NodeList scenes = spatialDimension.getElementsByTagName("Scene");
  boolean isPlate = !platePositions.isEmpty();
  if (isPlate) {
    platePositions.clear();
    fieldNames.clear();
    imageNames.clear();
  }

  int nextPosition = 0;
  for (int i = 0; i < scenes.getLength(); i++) {
    Element scene = (Element) scenes.item(i);
    nextPosition = translateScenePositions(scene, nextPosition);

    if (isPlate) {
      translatePlateScene(scene);
    }
  }
}

private int translateScenePositions(Element scene, int nextPosition) {
  NodeList positions = scene.getElementsByTagName("Position");

  for (int i = 0; i < positions.getLength(); i++) {
    Element position = (Element) positions.item(i);
    if (nextPosition < positionsX.length && positionsX[nextPosition] == null) {
      positionsX[nextPosition] = micrometerLength(position.getAttribute("X"));
      positionsY[nextPosition] = micrometerLength(position.getAttribute("Y"));
      positionsZ[nextPosition] = micrometerLength(position.getAttribute("Z"));
      nextPosition++;
    }
  }

  if (positions.getLength() == 0 && shouldUseCenterPosition()) {
    NodeList centerPositions = scene.getElementsByTagName("CenterPosition");
    if (centerPositions.getLength() > 0 && nextPosition < positionsX.length) {
      Element centerPosition = (Element) centerPositions.item(0);
      String[] coordinates = centerPosition.getTextContent().split(",");
      positionsX[nextPosition] = micrometerLength(coordinates[0]);
      positionsY[nextPosition] = micrometerLength(coordinates[1]);
    }
    nextPosition++;
  }

  return nextPosition;
}

private boolean shouldUseCenterPosition() {
  return mosaics <= 1 || Boolean.TRUE.equals(prestitched);
}

private Length micrometerLength(String value) {
  return new Length(DataTools.parseDouble(value), UNITS.MICROMETER);
}

private void translatePlateScene(Element scene) {
  String sceneName = scene.getAttribute("Name");
  NodeList shapes = scene.getElementsByTagName("Shape");

  for (int i = 0; i < shapes.getLength(); i++) {
    Element shape = (Element) shapes.item(i);
    String id = shape.getAttribute("Id");
    if (!platePositions.contains(id)) {
      platePositions.add(id);
    }

    imageNames.add(shape.getAttribute("Name"));
    fieldNames.add(sceneName);
  }
}

private void translateChannels(Element image, Element dimensions) {
  NodeList channelNodes = getGrandchildren(dimensions, "Channel");
  if (channelNodes == null) {
    channelNodes = image.getElementsByTagName("Channel");
  }
  if (channelNodes == null) {
    return;
  }

  for (int i = 0; i < channelNodes.getLength(); i++) {
    translateChannel((Element) channelNodes.item(i), i);
  }
}

private void translateChannel(Element channelElement, int index) {
  while (channels.size() <= index) {
    channels.add(new Channel());
  }

  Channel channel = channels.get(index);
  channel.emission = getFirstNodeValue(channelElement, "EmissionWavelength");
  channel.excitation = getFirstNodeValue(channelElement, "ExcitationWavelength");
  channel.pinhole = getFirstNodeValue(channelElement, "PinholeSize");
  channel.name = channelElement.getAttribute("Name");
  channel.intensity = getFirstNodeValue(channelElement, "Intensity");

  String illumination = getFirstNodeValue(channelElement, "IlluminationType");
  if (illumination != null) {
    channel.illumination = MetadataTools.getIlluminationType(illumination);
  }

  String acquisition = getFirstNodeValue(channelElement, "AcquisitionMode");
  if (acquisition != null) {
    channel.acquisitionMode = MetadataTools.getAcquisitionMode(acquisition);
  }

  translateChannelDetectorSettings(channelElement);
  translateChannelReferences(channelElement, channel);
}

private void translateChannelDetectorSettings(Element channel) {
  Element detectorSettings = getFirstNode(channel, "DetectorSettings");

  String binning = getFirstNodeValue(detectorSettings, "Binning");
  if (binning != null) {
    binnings.add(binning.replace(",", "x"));
  }

  Element scanInfo = getFirstNode(channel, "LaserScanInfo");
  if (scanInfo != null) {
    zoom = getFirstNodeValue(scanInfo, "ZoomX");
  }

  Element detector = getFirstNode(detectorSettings, "Detector");
  if (detector != null) {
    detectorRefs.add(normalizeDetectorId(detector.getAttribute("Id")));
  }
}

private void translateChannelReferences(Element channelElement, Channel channel) {
  Element filterSet = getFirstNode(channelElement, "FilterSetRef");
  if (filterSet != null) {
    channel.filterSetRef = filterSet.getAttribute("Id");
  }

  Element lightSource = getFirstNode(channelElement, "LightSource");
  if (lightSource != null) {
    channel.lightSourceRef = lightSource.getAttribute("Id");
  }
}

private void translateUser(Element user) {
  if (user == null) {
    return;
  }

  userDisplayName = getFirstNodeValue(user, "DisplayName");
  userFirstName = getFirstNodeValue(user, "FirstName");
  userLastName = getFirstNodeValue(user, "LastName");
  userMiddleName = getFirstNodeValue(user, "MiddleName");
  userEmail = getFirstNodeValue(user, "Email");
  userInstitution = getFirstNodeValue(user, "Institution");
  userName = getFirstNodeValue(user, "UserName");
}

private void translateEnvironment(Element environment) {
  if (environment == null) {
    return;
  }

  temperature = getFirstNodeValue(environment, "Temperature");
  airPressure = getFirstNodeValue(environment, "AirPressure");
  humidity = getFirstNodeValue(environment, "Humidity");
  co2Percent = getFirstNodeValue(environment, "CO2Percent");
}

private void translateInstrument(Element instrument) throws FormatException {
  if (instrument == null) {
    return;
  }

  store.setInstrumentID(MetadataTools.createLSID("Instrument", 0), 0);

  translateMicroscope(getGrandchildren(instrument, "Microscope"));
  translateLightSources(getGrandchildren(instrument, "LightSource"));
  translateDetectors(getGrandchildren(instrument, "Detector"));
  parseObjectives(getGrandchildren(instrument, "Objective"));
  translateFilterSets(getGrandchildren(instrument, "FilterSet"));
  translateFilters(getGrandchildren(instrument, "Filter"));
  translateDichroics(getGrandchildren(instrument, "Dichroic"));
}

private void translateMicroscope(NodeList microscopes) {
  if (microscopes == null) {
    return;
  }

  Element microscope = (Element) microscopes.item(0);
  ManufacturerInfo manufacturer =
    readManufacturer(getFirstNode(microscope, "Manufacturer"));

  store.setMicroscopeManufacturer(manufacturer.name, 0);
  store.setMicroscopeModel(manufacturer.model, 0);
  store.setMicroscopeSerialNumber(manufacturer.serialNumber, 0);
  store.setMicroscopeLotNumber(manufacturer.lotNumber, 0);

  String type = getFirstNodeValue(microscope, "Type");
  if (type != null) {
    store.setMicroscopeType(MetadataTools.getMicroscopeType(type), 0);
  }
}

private void translateLightSources(NodeList lightSources) {
  if (lightSources == null) {
    return;
  }

  for (int i = 0; i < lightSources.getLength(); i++) {
    translateLightSource((Element) lightSources.item(i), i);
  }
}

private void translateLightSource(Element lightSource, int index) {
  ManufacturerInfo manufacturer =
    readManufacturer(getFirstNode(lightSource, "Manufacturer"));

  String name = lightSource.getAttribute("Name");
  String type = readLightSourceType(lightSource);
  String model = manufacturer.model;

  if (type == null && model == null) {
    model = name;
    if (model.startsWith("LED")) {
      type = "LightEmittingDiode";
    }
    else {
      type = "Laser";
      LOGGER.warn("Unknown light source name '{}'; assuming Laser", model);
    }
  }

  String sourceId = lightSource.getAttribute("Id");
  String realId = MetadataTools.createLSID("LightSource", 0, index);
  if (sourceId != null) {
    lightSourceIDs.put(sourceId, realId);
  }

  String power = getFirstNodeValue(lightSource, "Power");
  if ("Laser".equals(type)) {
    storeLaser(realId, index, power, manufacturer, model);
  }
  else if ("Arc".equals(type)) {
    storeArc(realId, index, power, manufacturer, model);
  }
  else if ("LightEmittingDiode".equals(type)) {
    storeLightEmittingDiode(realId, index, power, manufacturer, model);
  }
  else if ("Filament".equals(type)) {
    storeFilament(realId, index, power, manufacturer, model);
  }
  else {
    lightSourceIDs.remove(sourceId);
  }
}

private String readLightSourceType(Element lightSource) {
  Element typeNode = getFirstNode(lightSource, "LightSourceType");
  if (typeNode == null) {
    return null;
  }

  if (!typeNode.hasChildNodes()) {
    return typeNode.getTextContent();
  }

  NodeList children = typeNode.getChildNodes();
  for (int i = 0; i < children.getLength(); i++) {
    Node child = children.item(i);
    if (child.getNodeType() != Node.TEXT_NODE) {
      return child.getNodeName();
    }
  }
  return null;
}

private Power milliwattPower(String power) {
  return new Power(Double.parseDouble(power), UNITS.MILLIWATT);
}

private void storeLaser(
  String id, int index, String power, ManufacturerInfo manufacturer,
  String model)
{
  store.setLaserID(id, 0, index);
  if (power != null) {
    store.setLaserPower(milliwattPower(power), 0, index);
  }
  store.setLaserLotNumber(manufacturer.lotNumber, 0, index);
  store.setLaserManufacturer(manufacturer.name, 0, index);
  store.setLaserModel(model, 0, index);
  store.setLaserSerialNumber(manufacturer.serialNumber, 0, index);
}

private void storeArc(
  String id, int index, String power, ManufacturerInfo manufacturer,
  String model)
{
  store.setArcID(id, 0, index);
  if (power != null) {
    store.setArcPower(milliwattPower(power), 0, index);
  }
  store.setArcLotNumber(manufacturer.lotNumber, 0, index);
  store.setArcManufacturer(manufacturer.name, 0, index);
  store.setArcModel(model, 0, index);
  store.setArcSerialNumber(manufacturer.serialNumber, 0, index);
}

private void storeLightEmittingDiode(
  String id, int index, String power, ManufacturerInfo manufacturer,
  String model)
{
  store.setLightEmittingDiodeID(id, 0, index);
  if (power != null) {
    store.setLightEmittingDiodePower(milliwattPower(power), 0, index);
  }
  store.setLightEmittingDiodeLotNumber(manufacturer.lotNumber, 0, index);
  store.setLightEmittingDiodeManufacturer(manufacturer.name, 0, index);
  store.setLightEmittingDiodeModel(model, 0, index);
  store.setLightEmittingDiodeSerialNumber(
    manufacturer.serialNumber, 0, index);
}

private void storeFilament(
  String id, int index, String power, ManufacturerInfo manufacturer,
  String model)
{
  store.setFilamentID(id, 0, index);
  if (power != null) {
    store.setFilamentPower(milliwattPower(power), 0, index);
  }
  store.setFilamentLotNumber(manufacturer.lotNumber, 0, index);
  store.setFilamentManufacturer(manufacturer.name, 0, index);
  store.setFilamentModel(model, 0, index);
  store.setFilamentSerialNumber(manufacturer.serialNumber, 0, index);
}

private void translateDetectors(NodeList detectors) {
  if (detectors == null) {
    return;
  }

  HashSet<String> uniqueDetectors = new HashSet<String>();
  for (int i = 0; i < detectors.getLength(); i++) {
    Element detector = (Element) detectors.item(i);
    String detectorId = normalizeDetectorId(detector.getAttribute("Id"));
    if (!uniqueDetectors.add(detectorId)) {
      continue;
    }

    translateDetector(detector, detectorId, uniqueDetectors.size() - 1);
  }
}

private void translateDetector(
  Element detector, String detectorId, int detectorIndex)
{
  ManufacturerInfo manufacturer =
    readManufacturer(getFirstNode(detector, "Manufacturer"));

  detectorIDs.add(detectorId);
  store.setDetectorID(detectorId, 0, detectorIndex);
  store.setDetectorManufacturer(manufacturer.name, 0, detectorIndex);
  store.setDetectorModel(manufacturer.model, 0, detectorIndex);
  store.setDetectorSerialNumber(manufacturer.serialNumber, 0, detectorIndex);
  store.setDetectorLotNumber(manufacturer.lotNumber, 0, detectorIndex);

  translateDetectorGain(detector, detectorIndex);
  translateDetectorOffset(detector, detectorIndex);
  translateDetectorZoom(detector, detectorIndex);
  translateDetectorAmplificationGain(detector, detectorIndex);
  translateDetectorType(detector, detectorIndex);
}

private void translateDetectorGain(Element detector, int detectorIndex) {
  gain = getFirstNodeValue(detector, "Gain");
  if (isEmpty(gain)) {
    return;
  }

  String value = gain;
  if (detectorIndex > 0 && detectorIndex < gains.size()) {
    value = gains.get(detectorIndex);
  }
  store.setDetectorGain(DataTools.parseDouble(value), 0, detectorIndex);
}

private void translateDetectorOffset(Element detector, int detectorIndex) {
  String offset = getFirstNodeValue(detector, "Offset");
  if (!isEmpty(offset)) {
    store.setDetectorOffset(Double.parseDouble(offset), 0, detectorIndex);
  }
}

private void translateDetectorZoom(Element detector, int detectorIndex) {
  zoom = getFirstNodeValue(detector, "Zoom");
  if (isEmpty(zoom)) {
    return;
  }

  int separator = zoom.indexOf(',');
  if (separator >= 0) {
    zoom = zoom.substring(0, separator);
  }
  store.setDetectorZoom(DataTools.parseDouble(zoom), 0, detectorIndex);
}

private void translateDetectorAmplificationGain(
  Element detector, int detectorIndex)
{
  String amplificationGain =
    getFirstNodeValue(detector, "AmplificationGain");
  if (!isEmpty(amplificationGain)) {
    store.setDetectorAmplificationGain(
      Double.parseDouble(amplificationGain), 0, detectorIndex);
  }
}

private void translateDetectorType(Element detector, int detectorIndex) {
  String detectorType = getFirstNodeValue(detector, "Type");
  if (!isEmpty(detectorType)) {
    store.setDetectorType(
      MetadataTools.getDetectorType(detectorType), 0, detectorIndex);
  }
}

private String normalizeDetectorId(String detectorId) {
  String normalized = detectorId.replaceAll("\\s", "");
  return normalized.startsWith("Detector:")
    ? normalized
    : "Detector:" + normalized;
}

private void translateFilterSets(NodeList filterSets) {
  if (filterSets == null) {
    return;
  }

  for (int i = 0; i < filterSets.getLength(); i++) {
    translateFilterSet((Element) filterSets.item(i), i);
  }
}

private void translateFilterSet(Element filterSet, int index) {
  ManufacturerInfo manufacturer =
    readManufacturer(getFirstNode(filterSet, "Manufacturer"));

  String dichroicRef = readDichroicReference(filterSet);
  NodeList excitations = readFilterReferences(
    filterSet, "ExcitationFilters", "ExcitationFilterRef");
  NodeList emissions = readFilterReferences(
    filterSet, "EmissionFilters", "EmissionFilterRef");

  if (dichroicRef != null || excitations != null || emissions != null) {
    store.setFilterSetID(filterSet.getAttribute("Id"), 0, index);
    store.setFilterSetManufacturer(manufacturer.name, 0, index);
    store.setFilterSetModel(manufacturer.model, 0, index);
    store.setFilterSetSerialNumber(manufacturer.serialNumber, 0, index);
    store.setFilterSetLotNumber(manufacturer.lotNumber, 0, index);
  }

  if (!isEmpty(dichroicRef)) {
    store.setFilterSetDichroicRef(dichroicRef, 0, index);
  }

  storeFilterReferences(excitations, index, true);
  storeFilterReferences(emissions, index, false);
}

private String readDichroicReference(Element filterSet) {
  String reference = getFirstNodeValue(filterSet, "DichroicRef");
  if (!isEmpty(reference)) {
    return reference;
  }

  Element referenceNode = getFirstNode(filterSet, "DichroicRef");
  return referenceNode == null ? reference : referenceNode.getAttribute("Id");
}

private NodeList readFilterReferences(
  Element filterSet, String containerName, String referenceName)
{
  NodeList references =
    getGrandchildren(filterSet, containerName, referenceName);
  return references == null
    ? filterSet.getElementsByTagName(referenceName)
    : references;
}

private void storeFilterReferences(
  NodeList references, int filterSetIndex, boolean excitation)
{
  if (references == null) {
    return;
  }

  for (int i = 0; i < references.getLength(); i++) {
    Element referenceElement = (Element) references.item(i);
    String reference = referenceElement.getTextContent();
    if (isEmpty(reference)) {
      reference = referenceElement.getAttribute("Id");
    }
    if (isEmpty(reference)) {
      continue;
    }

    if (excitation) {
      store.setFilterSetExcitationFilterRef(
        reference, 0, filterSetIndex, i);
    }
    else {
      store.setFilterSetEmissionFilterRef(
        reference, 0, filterSetIndex, i);
    }
  }
}

private void translateFilters(NodeList filters) {
  if (filters == null) {
    return;
  }

  for (int i = 0; i < filters.getLength(); i++) {
    translateFilter((Element) filters.item(i), i);
  }
}

private void translateFilter(Element filter, int index) {
  ManufacturerInfo manufacturer =
    readManufacturer(getFirstNode(filter, "Manufacturer"));

  store.setFilterID(filter.getAttribute("Id"), 0, index);
  store.setFilterManufacturer(manufacturer.name, 0, index);
  store.setFilterModel(manufacturer.model, 0, index);
  store.setFilterSerialNumber(manufacturer.serialNumber, 0, index);
  store.setFilterLotNumber(manufacturer.lotNumber, 0, index);

  String filterType = getFirstNodeValue(filter, "Type");
  if (filterType != null) {
    store.setFilterType(MetadataTools.getFilterType(filterType), 0, index);
  }

  store.setFilterFilterWheel(
    getFirstNodeValue(filter, "FilterWheel"), 0, index);
  translateTransmittanceRange(
    getFirstNode(filter, "TransmittanceRange"), index);
}

private void translateTransmittanceRange(
  Element transmittance, int filterIndex)
{
  Length cutIn = FormatTools.getCutIn(
    parseDoubleOrDefault(getFirstNodeValue(transmittance, "CutIn"), 0));
  Length cutOut = FormatTools.getCutOut(
    parseDoubleOrDefault(getFirstNodeValue(transmittance, "CutOut"), 0));

  if (cutIn != null) {
    store.setTransmittanceRangeCutIn(cutIn, 0, filterIndex);
  }
  if (cutOut != null) {
    store.setTransmittanceRangeCutOut(cutOut, 0, filterIndex);
  }

  String inTolerance =
    getFirstNodeValue(transmittance, "CutInTolerance");
  if (inTolerance != null) {
    store.setTransmittanceRangeCutInTolerance(
      new Length(Double.parseDouble(inTolerance), UNITS.NANOMETER),
      0, filterIndex);
  }

  String outTolerance =
    getFirstNodeValue(transmittance, "CutOutTolerance");
  if (outTolerance != null) {
    store.setTransmittanceRangeCutOutTolerance(
      new Length(Double.parseDouble(outTolerance), UNITS.NANOMETER),
      0, filterIndex);
  }

  String transmittancePercent =
    getFirstNodeValue(transmittance, "Transmittance");
  if (transmittancePercent != null) {
    store.setTransmittanceRangeTransmittance(
      PercentFraction.valueOf(transmittancePercent), 0, filterIndex);
  }
}

private double parseDoubleOrDefault(String value, double defaultValue) {
  return value == null ? defaultValue : Double.parseDouble(value);
}

private void translateDichroics(NodeList dichroics) {
  if (dichroics == null) {
    return;
  }

  for (int i = 0; i < dichroics.getLength(); i++) {
    Element dichroic = (Element) dichroics.item(i);
    ManufacturerInfo manufacturer =
      readManufacturer(getFirstNode(dichroic, "Manufacturer"));

    store.setDichroicID(
      "Dichroic:" + dichroic.getAttribute("Id"), 0, i);
    store.setDichroicManufacturer(manufacturer.name, 0, i);
    store.setDichroicModel(manufacturer.model, 0, i);
    store.setDichroicSerialNumber(manufacturer.serialNumber, 0, i);
    store.setDichroicLotNumber(manufacturer.lotNumber, 0, i);
  }
}

private ManufacturerInfo readManufacturer(Element manufacturer) {
  return new ManufacturerInfo(
    getFirstNodeValue(manufacturer, "Manufacturer"),
    getFirstNodeValue(manufacturer, "Model"),
    getFirstNodeValue(manufacturer, "SerialNumber"),
    getFirstNodeValue(manufacturer, "LotNumber"));
}

private void translateDocument(Element document) {
  if (document == null) {
    return;
  }

  description = getFirstNodeValue(document, "Description");
  if (userName == null) {
    userName = getFirstNodeValue(document, "UserName");
  }
  imageName = getFirstNodeValue(document, "Name");
}

private boolean isEmpty(String value) {
  return value == null || value.isEmpty();
}

private static final class ManufacturerInfo {
  private final String name;
  private final String model;
  private final String serialNumber;
  private final String lotNumber;

  private ManufacturerInfo(
    String name, String model, String serialNumber, String lotNumber)
  {
    this.name = name;
    this.model = model;
    this.serialNumber = serialNumber;
    this.lotNumber = lotNumber;
  }
}