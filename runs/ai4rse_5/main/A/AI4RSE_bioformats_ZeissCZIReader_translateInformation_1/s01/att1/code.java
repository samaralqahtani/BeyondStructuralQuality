private void translateInformation(Element root) throws FormatException {
  NodeList informations = root.getElementsByTagName("Information");
  if (informations == null || informations.getLength() == 0) {
    return;
  }

  Element information = (Element) informations.item(0);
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
  translateTimeDimension(dimensions);
  translateSceneDimension(dimensions);
  translateChannels(image, dimensions);
}

private void translateObjectiveSettings(Element objectiveSettings) {
  correctionCollar =
    getFirstNodeValue(objectiveSettings, "CorrectionCollar");
  medium = getFirstNodeValue(objectiveSettings, "Medium");
  refractiveIndex =
    getFirstNodeValue(objectiveSettings, "RefractiveIndex");
}

private void translateTimeDimension(Element dimensions) {
  Element time = getFirstNode(dimensions, "T");
  Element positions = getFirstNode(time, "Positions");
  Element interval = getFirstNode(positions, "Interval");
  Element increment = getFirstNode(interval, "Increment");

  if (increment != null) {
    timeIncrement = new Time(
      DataTools.parseDouble(increment.getTextContent()), UNITS.SECOND);
  }
}

private void translateSceneDimension(Element dimensions) {
  Element sceneDimension = getFirstNode(dimensions, "S");
  if (sceneDimension == null) {
    return;
  }

  NodeList scenes = sceneDimension.getElementsByTagName("Scene");
  boolean isPlate = !platePositions.isEmpty();
  if (isPlate) {
    clearPlateMetadata();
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

private void clearPlateMetadata() {
  platePositions.clear();
  fieldNames.clear();
  imageNames.clear();
}

private int translateScenePositions(Element scene, int nextPosition) {
  NodeList positions = scene.getElementsByTagName("Position");

  for (int i = 0; i < positions.getLength(); i++) {
    Element position = (Element) positions.item(i);
    if (nextPosition < positionsX.length &&
        positionsX[nextPosition] == null)
    {
      setPositionFromAttributes(position, nextPosition);
      nextPosition++;
    }
  }

  if (positions.getLength() == 0 && canUseCenterPosition()) {
    setCenterPosition(scene, nextPosition);
    nextPosition++;
  }

  return nextPosition;
}

private boolean canUseCenterPosition() {
  return mosaics <= 1 || Boolean.TRUE.equals(prestitched);
}

private void setPositionFromAttributes(Element position, int index) {
  positionsX[index] = micrometerLength(position.getAttribute("X"));
  positionsY[index] = micrometerLength(position.getAttribute("Y"));
  positionsZ[index] = micrometerLength(position.getAttribute("Z"));
}

private Length micrometerLength(String value) {
  return new Length(DataTools.parseDouble(value), UNITS.MICROMETER);
}

private void setCenterPosition(Element scene, int index) {
  NodeList positions = scene.getElementsByTagName("CenterPosition");
  if (positions.getLength() == 0 || index >= positionsX.length) {
    return;
  }

  String[] coordinates = positions.item(0).getTextContent().split(",");
  positionsX[index] = micrometerLength(coordinates[0]);
  positionsY[index] = micrometerLength(coordinates[1]);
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
  Channel channel = getOrCreateChannel(index);

  channel.emission =
    getFirstNodeValue(channelElement, "EmissionWavelength");
  channel.excitation =
    getFirstNodeValue(channelElement, "ExcitationWavelength");
  channel.pinhole = getFirstNodeValue(channelElement, "PinholeSize");
  channel.name = channelElement.getAttribute("Name");
  channel.intensity = getFirstNodeValue(channelElement, "Intensity");

  setChannelIllumination(channel, channelElement);
  setChannelAcquisitionMode(channel, channelElement);

  Element detectorSettings =
    getFirstNode(channelElement, "DetectorSettings");
  translateChannelBinning(detectorSettings);
  translateChannelScanInfo(channelElement);
  translateChannelDetector(detectorSettings);
  translateChannelReferences(channel, channelElement);
}

private Channel getOrCreateChannel(int index) {
  while (channels.size() <= index) {
    channels.add(new Channel());
  }
  return channels.get(index);
}

private void setChannelIllumination(
  Channel channel, Element channelElement)
{
  String illumination =
    getFirstNodeValue(channelElement, "IlluminationType");
  if (illumination != null) {
    channel.illumination =
      MetadataTools.getIlluminationType(illumination);
  }
}

private void setChannelAcquisitionMode(
  Channel channel, Element channelElement)
{
  String acquisition =
    getFirstNodeValue(channelElement, "AcquisitionMode");
  if (acquisition != null) {
    channel.acquisitionMode =
      MetadataTools.getAcquisitionMode(acquisition);
  }
}

private void translateChannelBinning(Element detectorSettings) {
  String binning = getFirstNodeValue(detectorSettings, "Binning");
  if (binning != null) {
    binnings.add(binning.replace(",", "x"));
  }
}

private void translateChannelScanInfo(Element channel) {
  Element scanInfo = getFirstNode(channel, "LaserScanInfo");
  if (scanInfo != null) {
    zoom = getFirstNodeValue(scanInfo, "ZoomX");
  }
}

private void translateChannelDetector(Element detectorSettings) {
  Element detector = getFirstNode(detectorSettings, "Detector");
  if (detector != null) {
    detectorRefs.add(normalizeDetectorID(detector.getAttribute("Id")));
  }
}

private void translateChannelReferences(
  Channel channel, Element channelElement)
{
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
  if (microscopes == null || microscopes.getLength() == 0) {
    return;
  }

  Element microscope = (Element) microscopes.item(0);
  ManufacturerInfo info = readManufacturerInfo(microscope);

  store.setMicroscopeManufacturer(info.manufacturer, 0);
  store.setMicroscopeModel(info.model, 0);
  store.setMicroscopeSerialNumber(info.serialNumber, 0);
  store.setMicroscopeLotNumber(info.lotNumber, 0);

  String microscopeType = getFirstNodeValue(microscope, "Type");
  if (microscopeType != null) {
    store.setMicroscopeType(
      MetadataTools.getMicroscopeType(microscopeType), 0);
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
  ManufacturerInfo info = readManufacturerInfo(lightSource);
  String type = getLightSourceType(lightSource);
  String name = lightSource.getAttribute("Name");

  if (type == null && info.model == null) {
    info.model = name;
    type = inferLightSourceType(name);
  }

  String sourceID = lightSource.getAttribute("Id");
  String realID = MetadataTools.createLSID("LightSource", 0, index);
  if (sourceID != null) {
    lightSourceIDs.put(sourceID, realID);
  }

  String power = getFirstNodeValue(lightSource, "Power");
  if ("Laser".equals(type)) {
    storeLaser(realID, index, power, info);
  }
  else if ("Arc".equals(type)) {
    storeArc(realID, index, power, info);
  }
  else if ("LightEmittingDiode".equals(type)) {
    storeLightEmittingDiode(realID, index, power, info);
  }
  else if ("Filament".equals(type)) {
    storeFilament(realID, index, power, info);
  }
  else {
    lightSourceIDs.remove(sourceID);
  }
}

private String getLightSourceType(Element lightSource) {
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

private String inferLightSourceType(String name) {
  if (name.startsWith("LED")) {
    return "LightEmittingDiode";
  }

  LOGGER.warn(
    "Unknown light source name '{}'; assuming Laser", name);
  return "Laser";
}

private Power milliwattPower(String power) {
  return new Power(Double.parseDouble(power), UNITS.MILLIWATT);
}

private void storeLaser(
  String id, int index, String power, ManufacturerInfo info)
{
  store.setLaserID(id, 0, index);
  if (power != null) {
    store.setLaserPower(milliwattPower(power), 0, index);
  }
  store.setLaserLotNumber(info.lotNumber, 0, index);
  store.setLaserManufacturer(info.manufacturer, 0, index);
  store.setLaserModel(info.model, 0, index);
  store.setLaserSerialNumber(info.serialNumber, 0, index);
}

private void storeArc(
  String id, int index, String power, ManufacturerInfo info)
{
  store.setArcID(id, 0, index);
  if (power != null) {
    store.setArcPower(milliwattPower(power), 0, index);
  }
  store.setArcLotNumber(info.lotNumber, 0, index);
  store.setArcManufacturer(info.manufacturer, 0, index);
  store.setArcModel(info.model, 0, index);
  store.setArcSerialNumber(info.serialNumber, 0, index);
}

private void storeLightEmittingDiode(
  String id, int index, String power, ManufacturerInfo info)
{
  store.setLightEmittingDiodeID(id, 0, index);
  if (power != null) {
    store.setLightEmittingDiodePower(
      milliwattPower(power), 0, index);
  }
  store.setLightEmittingDiodeLotNumber(info.lotNumber, 0, index);
  store.setLightEmittingDiodeManufacturer(
    info.manufacturer, 0, index);
  store.setLightEmittingDiodeModel(info.model, 0, index);
  store.setLightEmittingDiodeSerialNumber(
    info.serialNumber, 0, index);
}

private void storeFilament(
  String id, int index, String power, ManufacturerInfo info)
{
  store.setFilamentID(id, 0, index);
  if (power != null) {
    store.setFilamentPower(milliwattPower(power), 0, index);
  }
  store.setFilamentLotNumber(info.lotNumber, 0, index);
  store.setFilamentManufacturer(info.manufacturer, 0, index);
  store.setFilamentModel(info.model, 0, index);
  store.setFilamentSerialNumber(info.serialNumber, 0, index);
}

private void translateDetectors(NodeList detectors) {
  if (detectors == null) {
    return;
  }

  HashSet<String> uniqueDetectors = new HashSet<String>();
  for (int i = 0; i < detectors.getLength(); i++) {
    Element detector = (Element) detectors.item(i);
    String detectorID =
      normalizeDetectorID(detector.getAttribute("Id"));

    if (!uniqueDetectors.add(detectorID)) {
      continue;
    }

    translateDetector(
      detector, detectorID, uniqueDetectors.size() - 1);
  }
}

private String normalizeDetectorID(String detectorID) {
  String normalized = detectorID.replaceAll("\\s", "");
  return normalized.startsWith("Detector:")
    ? normalized
    : "Detector:" + normalized;
}

private void translateDetector(
  Element detector, String detectorID, int detectorIndex)
{
  ManufacturerInfo info = readManufacturerInfo(detector);

  detectorIDs.add(detectorID);
  store.setDetectorID(detectorID, 0, detectorIndex);
  store.setDetectorManufacturer(
    info.manufacturer, 0, detectorIndex);
  store.setDetectorModel(info.model, 0, detectorIndex);
  store.setDetectorSerialNumber(
    info.serialNumber, 0, detectorIndex);
  store.setDetectorLotNumber(info.lotNumber, 0, detectorIndex);

  translateDetectorGain(detector, detectorIndex);
  translateDetectorOffset(detector, detectorIndex);
  translateDetectorZoom(detector, detectorIndex);
  translateDetectorAmplificationGain(detector, detectorIndex);
  translateDetectorType(detector, detectorIndex);
}

private void translateDetectorGain(Element detector, int index) {
  gain = getFirstNodeValue(detector, "Gain");
  if (isEmpty(gain)) {
    return;
  }

  String value =
    index == 0 || index >= gains.size() ? gain : gains.get(index);
  store.setDetectorGain(DataTools.parseDouble(value), 0, index);
}

private void translateDetectorOffset(Element detector, int index) {
  String offset = getFirstNodeValue(detector, "Offset");
  if (!isEmpty(offset)) {
    store.setDetectorOffset(Double.parseDouble(offset), 0, index);
  }
}

private void translateDetectorZoom(Element detector, int index) {
  zoom = getFirstNodeValue(detector, "Zoom");
  if (isEmpty(zoom)) {
    return;
  }

  int separator = zoom.indexOf(',');
  if (separator >= 0) {
    zoom = zoom.substring(0, separator);
  }
  store.setDetectorZoom(DataTools.parseDouble(zoom), 0, index);
}

private void translateDetectorAmplificationGain(
  Element detector, int index)
{
  String ampGain =
    getFirstNodeValue(detector, "AmplificationGain");
  if (!isEmpty(ampGain)) {
    store.setDetectorAmplificationGain(
      Double.parseDouble(ampGain), 0, index);
  }
}

private void translateDetectorType(Element detector, int index) {
  String detectorType = getFirstNodeValue(detector, "Type");
  if (!isEmpty(detectorType)) {
    store.setDetectorType(
      MetadataTools.getDetectorType(detectorType), 0, index);
  }
}

private boolean isEmpty(String value) {
  return value == null || value.isEmpty();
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
  ManufacturerInfo info = readManufacturerInfo(filterSet);
  String dichroicRef = getReferenceValue(filterSet, "DichroicRef");

  NodeList excitations = getGrandchildren(
    filterSet, "ExcitationFilters", "ExcitationFilterRef");
  if (excitations == null) {
    excitations =
      filterSet.getElementsByTagName("ExcitationFilterRef");
  }

  NodeList emissions = getGrandchildren(
    filterSet, "EmissionFilters", "EmissionFilterRef");
  if (emissions == null) {
    emissions = filterSet.getElementsByTagName("EmissionFilterRef");
  }

  if (dichroicRef != null || excitations != null || emissions != null) {
    storeFilterSet(filterSet, index, info);
  }

  if (!isEmpty(dichroicRef)) {
    store.setFilterSetDichroicRef(dichroicRef, 0, index);
  }

  storeFilterReferences(excitations, index, true);
  storeFilterReferences(emissions, index, false);
}

private void storeFilterSet(
  Element filterSet, int index, ManufacturerInfo info)
{
  store.setFilterSetID(filterSet.getAttribute("Id"), 0, index);
  store.setFilterSetManufacturer(info.manufacturer, 0, index);
  store.setFilterSetModel(info.model, 0, index);
  store.setFilterSetSerialNumber(info.serialNumber, 0, index);
  store.setFilterSetLotNumber(info.lotNumber, 0, index);
}

private String getReferenceValue(Element parent, String elementName) {
  String reference = getFirstNodeValue(parent, elementName);
  if (!isEmpty(reference)) {
    return reference;
  }

  Element referenceElement = getFirstNode(parent, elementName);
  return referenceElement == null
    ? reference
    : referenceElement.getAttribute("Id");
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
  ManufacturerInfo info = readManufacturerInfo(filter);

  store.setFilterID(filter.getAttribute("Id"), 0, index);
  store.setFilterManufacturer(info.manufacturer, 0, index);
  store.setFilterModel(info.model, 0, index);
  store.setFilterSerialNumber(info.serialNumber, 0, index);
  store.setFilterLotNumber(info.lotNumber, 0, index);

  String filterType = getFirstNodeValue(filter, "Type");
  if (filterType != null) {
    store.setFilterType(
      MetadataTools.getFilterType(filterType), 0, index);
  }

  store.setFilterFilterWheel(
    getFirstNodeValue(filter, "FilterWheel"), 0, index);
  translateTransmittanceRange(
    getFirstNode(filter, "TransmittanceRange"), index);
}

private void translateTransmittanceRange(
  Element transmittance, int filterIndex)
{
  String cutIn = getFirstNodeValue(transmittance, "CutIn");
  String cutOut = getFirstNodeValue(transmittance, "CutOut");

  Length in = FormatTools.getCutIn(parseOrZero(cutIn));
  Length out = FormatTools.getCutOut(parseOrZero(cutOut));

  if (in != null) {
    store.setTransmittanceRangeCutIn(in, 0, filterIndex);
  }
  if (out != null) {
    store.setTransmittanceRangeCutOut(out, 0, filterIndex);
  }

  setCutInTolerance(transmittance, filterIndex);
  setCutOutTolerance(transmittance, filterIndex);
  setTransmittancePercent(transmittance, filterIndex);
}

private double parseOrZero(String value) {
  return value == null ? 0 : Double.parseDouble(value);
}

private void setCutInTolerance(
  Element transmittance, int filterIndex)
{
  String tolerance =
    getFirstNodeValue(transmittance, "CutInTolerance");
  if (tolerance != null) {
    store.setTransmittanceRangeCutInTolerance(
      new Length(Double.parseDouble(tolerance), UNITS.NANOMETER),
      0, filterIndex);
  }
}

private void setCutOutTolerance(
  Element transmittance, int filterIndex)
{
  String tolerance =
    getFirstNodeValue(transmittance, "CutOutTolerance");
  if (tolerance != null) {
    store.setTransmittanceRangeCutOutTolerance(
      new Length(Double.parseDouble(tolerance), UNITS.NANOMETER),
      0, filterIndex);
  }
}

private void setTransmittancePercent(
  Element transmittance, int filterIndex)
{
  String transmittancePercent =
    getFirstNodeValue(transmittance, "Transmittance");
  if (transmittancePercent != null) {
    store.setTransmittanceRangeTransmittance(
      PercentFraction.valueOf(transmittancePercent),
      0, filterIndex);
  }
}

private void translateDichroics(NodeList dichroics) {
  if (dichroics == null) {
    return;
  }

  for (int i = 0; i < dichroics.getLength(); i++) {
    Element dichroic = (Element) dichroics.item(i);
    ManufacturerInfo info = readManufacturerInfo(dichroic);

    store.setDichroicID(
      "Dichroic:" + dichroic.getAttribute("Id"), 0, i);
    store.setDichroicManufacturer(info.manufacturer, 0, i);
    store.setDichroicModel(info.model, 0, i);
    store.setDichroicSerialNumber(info.serialNumber, 0, i);
    store.setDichroicLotNumber(info.lotNumber, 0, i);
  }
}

private ManufacturerInfo readManufacturerInfo(Element element) {
  Element manufacturer = getFirstNode(element, "Manufacturer");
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

private static final class ManufacturerInfo {
  private final String manufacturer;
  private String model;
  private final String serialNumber;
  private final String lotNumber;

  private ManufacturerInfo(
    String manufacturer,
    String model,
    String serialNumber,
    String lotNumber)
  {
    this.manufacturer = manufacturer;
    this.model = model;
    this.serialNumber = serialNumber;
    this.lotNumber = lotNumber;
  }
}