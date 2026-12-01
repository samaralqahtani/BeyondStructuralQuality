private void translateInformation(Element root) throws FormatException {
  Element information = firstElement(root.getElementsByTagName("Information"));
  if (information == null) {
    return;
  }

  translateImageInformation(getFirstNode(information, "Image"));
  translateUserInformation(getFirstNode(information, "User"));
  translateEnvironmentInformation(getFirstNode(information, "Environment"));
  translateInstrumentInformation(getFirstNode(information, "Instrument"));
  translateDocumentInformation(getFirstNode(information, "Document"));
}

private void translateImageInformation(Element image) throws FormatException {
  if (image == null) {
    return;
  }

  String bitCount = getFirstNodeValue(image, "ComponentBitCount");
  if (bitCount != null) {
    core.get(0).bitsPerPixel = Integer.parseInt(bitCount);
  }

  acquiredDate = getFirstNodeValue(image, "AcquisitionDateAndTime");
  translateObjectiveSettings(getFirstNode(image, "ObjectiveSettings"));
  translateAngleCount(image);

  Element dimensions = getFirstNode(image, "Dimensions");
  translateTimeIncrement(dimensions);
  translateScenes(dimensions);
  translateChannels(image, dimensions);
}

private void translateObjectiveSettings(Element settings) {
  correctionCollar = getFirstNodeValue(settings, "CorrectionCollar");
  medium = getFirstNodeValue(settings, "Medium");
  refractiveIndex = getFirstNodeValue(settings, "RefractiveIndex");
}

private void translateAngleCount(Element image) {
  String sizeV = getFirstNodeValue(image, "SizeV");
  if (sizeV != null && angles == 1) {
    angles = Integer.parseInt(sizeV);
  }
}

private void translateTimeIncrement(Element dimensions) {
  Element timeDimension = getFirstNode(dimensions, "T");
  Element positionsNode = getFirstNode(timeDimension, "Positions");
  Element interval = getFirstNode(positionsNode, "Interval");
  Element increment = getFirstNode(interval, "Increment");

  if (increment != null) {
    timeIncrement = new Time(
      DataTools.parseDouble(increment.getTextContent()), UNITS.SECOND);
  }
}

private void translateScenes(Element dimensions) {
  Element sceneDimension = getFirstNode(dimensions, "S");
  if (sceneDimension == null) {
    return;
  }

  NodeList scenes = sceneDimension.getElementsByTagName("Scene");
  boolean isPlate = !platePositions.isEmpty();
  if (isPlate) {
    platePositions.clear();
    fieldNames.clear();
    imageNames.clear();
  }

  int nextPosition = 0;
  for (int i = 0; i < scenes.getLength(); i++) {
    Element scene = (Element) scenes.item(i);
    NodeList scenePositions = scene.getElementsByTagName("Position");

    nextPosition = translateScenePositions(scenePositions, nextPosition);
    if (scenePositions.getLength() == 0 && canUseSceneCenter()) {
      nextPosition = translateSceneCenter(scene, nextPosition);
    }

    if (isPlate) {
      translatePlateScene(scene);
    }
  }
}

private int translateScenePositions(NodeList scenePositions, int nextPosition) {
  for (int i = 0; i < scenePositions.getLength(); i++) {
    if (nextPosition >= positionsX.length) {
      break;
    }
    if (positionsX[nextPosition] != null) {
      continue;
    }

    Element position = (Element) scenePositions.item(i);
    positionsX[nextPosition] = micrometerLength(position.getAttribute("X"));
    positionsY[nextPosition] = micrometerLength(position.getAttribute("Y"));
    positionsZ[nextPosition] = micrometerLength(position.getAttribute("Z"));
    nextPosition++;
  }
  return nextPosition;
}

private boolean canUseSceneCenter() {
  return mosaics <= 1 || Boolean.TRUE.equals(prestitched);
}

private int translateSceneCenter(Element scene, int nextPosition) {
  NodeList centers = scene.getElementsByTagName("CenterPosition");
  if (centers.getLength() > 0 && nextPosition < positionsX.length) {
    String[] coordinates = centers.item(0).getTextContent().split(",");
    positionsX[nextPosition] = micrometerLength(coordinates[0]);
    positionsY[nextPosition] = micrometerLength(coordinates[1]);
  }
  return nextPosition + 1;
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

private void translateChannels(Element image, Element dimensions)
  throws FormatException
{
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

private void translateChannel(Element channelElement, int index)
  throws FormatException
{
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

  translateChannelDetectorSettings(
    getFirstNode(channelElement, "DetectorSettings"));
  translateChannelScanInfo(getFirstNode(channelElement, "LaserScanInfo"));

  Element filterSet = getFirstNode(channelElement, "FilterSetRef");
  if (filterSet != null) {
    channel.filterSetRef = filterSet.getAttribute("Id");
  }

  Element lightSource = getFirstNode(channelElement, "LightSource");
  if (lightSource != null) {
    channel.lightSourceRef = lightSource.getAttribute("Id");
  }
}

private void translateChannelDetectorSettings(Element detectorSettings) {
  String binning = getFirstNodeValue(detectorSettings, "Binning");
  if (binning != null) {
    binnings.add(binning.replace(",", "x"));
  }

  Element detector = getFirstNode(detectorSettings, "Detector");
  if (detector != null) {
    detectorRefs.add(normalizeDetectorId(detector.getAttribute("Id")));
  }
}

private void translateChannelScanInfo(Element scanInfo) {
  if (scanInfo != null) {
    zoom = getFirstNodeValue(scanInfo, "ZoomX");
  }
}

private void translateUserInformation(Element user) {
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

private void translateEnvironmentInformation(Element environment) {
  if (environment == null) {
    return;
  }

  temperature = getFirstNodeValue(environment, "Temperature");
  airPressure = getFirstNodeValue(environment, "AirPressure");
  humidity = getFirstNodeValue(environment, "Humidity");
  co2Percent = getFirstNodeValue(environment, "CO2Percent");
}

private void translateInstrumentInformation(Element instrument)
  throws FormatException
{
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

private void translateMicroscope(NodeList microscopes) throws FormatException {
  Element microscope = firstElement(microscopes);
  if (microscope == null) {
    return;
  }

  ManufacturerMetadata metadata =
    readManufacturerMetadata(getFirstNode(microscope, "Manufacturer"));

  store.setMicroscopeManufacturer(metadata.manufacturer, 0);
  store.setMicroscopeModel(metadata.model, 0);
  store.setMicroscopeSerialNumber(metadata.serialNumber, 0);
  store.setMicroscopeLotNumber(metadata.lotNumber, 0);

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
  ManufacturerMetadata metadata =
    readManufacturerMetadata(getFirstNode(lightSource, "Manufacturer"));

  String type = readLightSourceType(lightSource);
  String model = metadata.model;
  String name = lightSource.getAttribute("Name");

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
  String metadataId = MetadataTools.createLSID("LightSource", 0, index);
  lightSourceIDs.put(sourceId, metadataId);

  String power = getFirstNodeValue(lightSource, "Power");
  if ("Laser".equals(type)) {
    populateLaser(metadataId, index, power, metadata, model);
  }
  else if ("Arc".equals(type)) {
    populateArc(metadataId, index, power, metadata, model);
  }
  else if ("LightEmittingDiode".equals(type)) {
    populateLightEmittingDiode(metadataId, index, power, metadata, model);
  }
  else if ("Filament".equals(type)) {
    populateFilament(metadataId, index, power, metadata, model);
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

private Power milliwattPower(String value) {
  return value == null
    ? null
    : new Power(Double.parseDouble(value), UNITS.MILLIWATT);
}

private void populateLaser(
  String id, int index, String power, ManufacturerMetadata metadata,
  String model)
{
  store.setLaserID(id, 0, index);
  if (power != null) {
    store.setLaserPower(milliwattPower(power), 0, index);
  }
  store.setLaserLotNumber(metadata.lotNumber, 0, index);
  store.setLaserManufacturer(metadata.manufacturer, 0, index);
  store.setLaserModel(model, 0, index);
  store.setLaserSerialNumber(metadata.serialNumber, 0, index);
}

private void populateArc(
  String id, int index, String power, ManufacturerMetadata metadata,
  String model)
{
  store.setArcID(id, 0, index);
  if (power != null) {
    store.setArcPower(milliwattPower(power), 0, index);
  }
  store.setArcLotNumber(metadata.lotNumber, 0, index);
  store.setArcManufacturer(metadata.manufacturer, 0, index);
  store.setArcModel(model, 0, index);
  store.setArcSerialNumber(metadata.serialNumber, 0, index);
}

private void populateLightEmittingDiode(
  String id, int index, String power, ManufacturerMetadata metadata,
  String model)
{
  store.setLightEmittingDiodeID(id, 0, index);
  if (power != null) {
    store.setLightEmittingDiodePower(milliwattPower(power), 0, index);
  }
  store.setLightEmittingDiodeLotNumber(metadata.lotNumber, 0, index);
  store.setLightEmittingDiodeManufacturer(metadata.manufacturer, 0, index);
  store.setLightEmittingDiodeModel(model, 0, index);
  store.setLightEmittingDiodeSerialNumber(metadata.serialNumber, 0, index);
}

private void populateFilament(
  String id, int index, String power, ManufacturerMetadata metadata,
  String model)
{
  store.setFilamentID(id, 0, index);
  if (power != null) {
    store.setFilamentPower(milliwattPower(power), 0, index);
  }
  store.setFilamentLotNumber(metadata.lotNumber, 0, index);
  store.setFilamentManufacturer(metadata.manufacturer, 0, index);
  store.setFilamentModel(model, 0, index);
  store.setFilamentSerialNumber(metadata.serialNumber, 0, index);
}

private void translateDetectors(NodeList detectors) throws FormatException {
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
  throws FormatException
{
  ManufacturerMetadata metadata =
    readManufacturerMetadata(getFirstNode(detector, "Manufacturer"));

  detectorIDs.add(detectorId);
  store.setDetectorID(detectorId, 0, detectorIndex);
  store.setDetectorManufacturer(metadata.manufacturer, 0, detectorIndex);
  store.setDetectorModel(metadata.model, 0, detectorIndex);
  store.setDetectorSerialNumber(metadata.serialNumber, 0, detectorIndex);
  store.setDetectorLotNumber(metadata.lotNumber, 0, detectorIndex);

  translateDetectorGain(detector, detectorIndex);
  setDetectorOffset(detector, detectorIndex);
  setDetectorZoom(detector, detectorIndex);
  setDetectorAmplificationGain(detector, detectorIndex);
  setDetectorType(detector, detectorIndex);
}

private String normalizeDetectorId(String detectorId) {
  String normalized = detectorId.replaceAll("\\s", "");
  return normalized.startsWith("Detector:")
    ? normalized
    : "Detector:" + normalized;
}

private void translateDetectorGain(Element detector, int detectorIndex) {
  gain = getFirstNodeValue(detector, "Gain");
  if (isNullOrEmpty(gain)) {
    return;
  }

  String effectiveGain =
    detectorIndex == 0 || detectorIndex >= gains.size()
      ? gain
      : gains.get(detectorIndex);
  store.setDetectorGain(
    DataTools.parseDouble(effectiveGain), 0, detectorIndex);
}

private void setDetectorOffset(Element detector, int detectorIndex) {
  String offset = getFirstNodeValue(detector, "Offset");
  if (!isNullOrEmpty(offset)) {
    store.setDetectorOffset(
      Double.parseDouble(offset), 0, detectorIndex);
  }
}

private void setDetectorZoom(Element detector, int detectorIndex) {
  zoom = getFirstNodeValue(detector, "Zoom");
  if (isNullOrEmpty(zoom)) {
    return;
  }

  int separator = zoom.indexOf(',');
  if (separator >= 0) {
    zoom = zoom.substring(0, separator);
  }
  store.setDetectorZoom(DataTools.parseDouble(zoom), 0, detectorIndex);
}

private void setDetectorAmplificationGain(
  Element detector, int detectorIndex)
{
  String amplificationGain =
    getFirstNodeValue(detector, "AmplificationGain");
  if (!isNullOrEmpty(amplificationGain)) {
    store.setDetectorAmplificationGain(
      Double.parseDouble(amplificationGain), 0, detectorIndex);
  }
}

private void setDetectorType(Element detector, int detectorIndex)
  throws FormatException
{
  String detectorType = getFirstNodeValue(detector, "Type");
  if (!isNullOrEmpty(detectorType)) {
    store.setDetectorType(
      MetadataTools.getDetectorType(detectorType), 0, detectorIndex);
  }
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
  ManufacturerMetadata metadata =
    readManufacturerMetadata(getFirstNode(filterSet, "Manufacturer"));

  String dichroicRef = readDichroicReference(filterSet);
  NodeList excitationRefs = readFilterReferences(
    filterSet, "ExcitationFilters", "ExcitationFilterRef");
  NodeList emissionRefs = readFilterReferences(
    filterSet, "EmissionFilters", "EmissionFilterRef");

  if (dichroicRef != null || excitationRefs != null || emissionRefs != null) {
    store.setFilterSetID(filterSet.getAttribute("Id"), 0, index);
    store.setFilterSetManufacturer(metadata.manufacturer, 0, index);
    store.setFilterSetModel(metadata.model, 0, index);
    store.setFilterSetSerialNumber(metadata.serialNumber, 0, index);
    store.setFilterSetLotNumber(metadata.lotNumber, 0, index);
  }

  if (!isNullOrEmpty(dichroicRef)) {
    store.setFilterSetDichroicRef(dichroicRef, 0, index);
  }

  populateFilterSetReferences(excitationRefs, index, true);
  populateFilterSetReferences(emissionRefs, index, false);
}

private String readDichroicReference(Element filterSet) {
  String reference = getFirstNodeValue(filterSet, "DichroicRef");
  if (!isNullOrEmpty(reference)) {
    return reference;
  }

  Element referenceElement = getFirstNode(filterSet, "DichroicRef");
  return referenceElement == null
    ? reference
    : referenceElement.getAttribute("Id");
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

private void populateFilterSetReferences(
  NodeList references, int filterSetIndex, boolean excitation)
{
  if (references == null) {
    return;
  }

  for (int i = 0; i < references.getLength(); i++) {
    String reference = readReference((Element) references.item(i));
    if (isNullOrEmpty(reference)) {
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

private String readReference(Element referenceElement) {
  String reference = referenceElement.getTextContent();
  return isNullOrEmpty(reference)
    ? referenceElement.getAttribute("Id")
    : reference;
}

private void translateFilters(NodeList filters) throws FormatException {
  if (filters == null) {
    return;
  }

  for (int i = 0; i < filters.getLength(); i++) {
    translateFilter((Element) filters.item(i), i);
  }
}

private void translateFilter(Element filter, int index)
  throws FormatException
{
  ManufacturerMetadata metadata =
    readManufacturerMetadata(getFirstNode(filter, "Manufacturer"));

  store.setFilterID(filter.getAttribute("Id"), 0, index);
  store.setFilterManufacturer(metadata.manufacturer, 0, index);
  store.setFilterModel(metadata.model, 0, index);
  store.setFilterSerialNumber(metadata.serialNumber, 0, index);
  store.setFilterLotNumber(metadata.lotNumber, 0, index);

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
    parseDoubleOrDefault(
      getFirstNodeValue(transmittance, "CutIn"), 0));
  Length cutOut = FormatTools.getCutOut(
    parseDoubleOrDefault(
      getFirstNodeValue(transmittance, "CutOut"), 0));

  if (cutIn != null) {
    store.setTransmittanceRangeCutIn(cutIn, 0, filterIndex);
  }
  if (cutOut != null) {
    store.setTransmittanceRangeCutOut(cutOut, 0, filterIndex);
  }

  setTransmittanceTolerance(
    getFirstNodeValue(transmittance, "CutInTolerance"),
    filterIndex, true);
  setTransmittanceTolerance(
    getFirstNodeValue(transmittance, "CutOutTolerance"),
    filterIndex, false);

  String percent = getFirstNodeValue(transmittance, "Transmittance");
  if (percent != null) {
    store.setTransmittanceRangeTransmittance(
      PercentFraction.valueOf(percent), 0, filterIndex);
  }
}

private double parseDoubleOrDefault(String value, double defaultValue) {
  return value == null ? defaultValue : Double.parseDouble(value);
}

private void setTransmittanceTolerance(
  String value, int filterIndex, boolean cutIn)
{
  if (value == null) {
    return;
  }

  Length tolerance =
    new Length(Double.parseDouble(value), UNITS.NANOMETER);
  if (cutIn) {
    store.setTransmittanceRangeCutInTolerance(
      tolerance, 0, filterIndex);
  }
  else {
    store.setTransmittanceRangeCutOutTolerance(
      tolerance, 0, filterIndex);
  }
}

private void translateDichroics(NodeList dichroics) {
  if (dichroics == null) {
    return;
  }

  for (int i = 0; i < dichroics.getLength(); i++) {
    Element dichroic = (Element) dichroics.item(i);
    ManufacturerMetadata metadata =
      readManufacturerMetadata(getFirstNode(dichroic, "Manufacturer"));

    store.setDichroicID(
      "Dichroic:" + dichroic.getAttribute("Id"), 0, i);
    store.setDichroicManufacturer(metadata.manufacturer, 0, i);
    store.setDichroicModel(metadata.model, 0, i);
    store.setDichroicSerialNumber(metadata.serialNumber, 0, i);
    store.setDichroicLotNumber(metadata.lotNumber, 0, i);
  }
}

private void translateDocumentInformation(Element document) {
  if (document == null) {
    return;
  }

  description = getFirstNodeValue(document, "Description");
  if (userName == null) {
    userName = getFirstNodeValue(document, "UserName");
  }
  imageName = getFirstNodeValue(document, "Name");
}

private Element firstElement(NodeList nodes) {
  return nodes == null || nodes.getLength() == 0
    ? null
    : (Element) nodes.item(0);
}

private boolean isNullOrEmpty(String value) {
  return value == null || value.isEmpty();
}

private ManufacturerMetadata readManufacturerMetadata(Element manufacturer) {
  return new ManufacturerMetadata(
    getFirstNodeValue(manufacturer, "Manufacturer"),
    getFirstNodeValue(manufacturer, "Model"),
    getFirstNodeValue(manufacturer, "SerialNumber"),
    getFirstNodeValue(manufacturer, "LotNumber"));
}

private static final class ManufacturerMetadata {
  private final String manufacturer;
  private final String model;
  private final String serialNumber;
  private final String lotNumber;

  private ManufacturerMetadata(
    String manufacturer, String model, String serialNumber, String lotNumber)
  {
    this.manufacturer = manufacturer;
    this.model = model;
    this.serialNumber = serialNumber;
    this.lotNumber = lotNumber;
  }
}