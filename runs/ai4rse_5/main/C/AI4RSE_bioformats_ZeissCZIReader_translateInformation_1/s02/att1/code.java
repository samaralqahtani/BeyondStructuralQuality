private void translateInformation(Element root) throws FormatException {
  NodeList informations = root.getElementsByTagName("Information");
  if (informations == null || informations.getLength() == 0) {
    return;
  }

  Element information = (Element) informations.item(0);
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

private void translateObjectiveSettings(Element objectiveSettings) {
  correctionCollar = getFirstNodeValue(objectiveSettings, "CorrectionCollar");
  medium = getFirstNodeValue(objectiveSettings, "Medium");
  refractiveIndex = getFirstNodeValue(objectiveSettings, "RefractiveIndex");
}

private void translateAngleCount(Element image) {
  String sizeV = getFirstNodeValue(image, "SizeV");
  if (sizeV != null && angles == 1) {
    angles = Integer.parseInt(sizeV);
  }
}

private void translateTimeIncrement(Element dimensions) {
  Element tNode = getFirstNode(dimensions, "T");
  Element positionsNode = getFirstNode(tNode, "Positions");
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
    nextPosition = translateScenePositions(scene, nextPosition);

    if (isPlate) {
      translatePlateScene(scene);
    }
  }
}

private int translateScenePositions(Element scene, int nextPosition) {
  NodeList scenePositions = scene.getElementsByTagName("Position");

  for (int i = 0; i < scenePositions.getLength(); i++) {
    Element position = (Element) scenePositions.item(i);
    if (nextPosition < positionsX.length && positionsX[nextPosition] == null) {
      positionsX[nextPosition] = micrometerLength(position.getAttribute("X"));
      positionsY[nextPosition] = micrometerLength(position.getAttribute("Y"));
      positionsZ[nextPosition] = micrometerLength(position.getAttribute("Z"));
      nextPosition++;
    }
  }

  if (scenePositions.getLength() == 0 && shouldUseSceneCenter()) {
    NodeList centers = scene.getElementsByTagName("CenterPosition");
    if (centers.getLength() > 0 && nextPosition < positionsX.length) {
      setCenterPosition((Element) centers.item(0), nextPosition);
    }
    nextPosition++;
  }

  return nextPosition;
}

private boolean shouldUseSceneCenter() {
  return mosaics <= 1 || Boolean.TRUE.equals(prestitched);
}

private void setCenterPosition(Element center, int index) {
  String[] coordinates = center.getTextContent().split(",");
  positionsX[index] = micrometerLength(coordinates[0]);
  positionsY[index] = micrometerLength(coordinates[1]);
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
    Element channelElement = (Element) channelNodes.item(i);
    Channel channel = getOrCreateChannel(i);

    channel.emission = getFirstNodeValue(channelElement, "EmissionWavelength");
    channel.excitation =
      getFirstNodeValue(channelElement, "ExcitationWavelength");
    channel.pinhole = getFirstNodeValue(channelElement, "PinholeSize");
    channel.name = channelElement.getAttribute("Name");
    channel.intensity = getFirstNodeValue(channelElement, "Intensity");

    translateChannelModes(channelElement, channel);
    translateChannelDetectorSettings(channelElement);
    translateChannelReferences(channelElement, channel);
  }
}

private Channel getOrCreateChannel(int index) {
  while (channels.size() <= index) {
    channels.add(new Channel());
  }
  return channels.get(index);
}

private void translateChannelModes(Element channelElement, Channel channel)
  throws FormatException
{
  String illumination =
    getFirstNodeValue(channelElement, "IlluminationType");
  if (illumination != null) {
    channel.illumination = MetadataTools.getIlluminationType(illumination);
  }

  String acquisition = getFirstNodeValue(channelElement, "AcquisitionMode");
  if (acquisition != null) {
    channel.acquisitionMode = MetadataTools.getAcquisitionMode(acquisition);
  }
}

private void translateChannelDetectorSettings(Element channelElement) {
  Element detectorSettings = getFirstNode(channelElement, "DetectorSettings");

  String binning = getFirstNodeValue(detectorSettings, "Binning");
  if (binning != null) {
    binnings.add(binning.replace(",", "x"));
  }

  Element scanInfo = getFirstNode(channelElement, "LaserScanInfo");
  if (scanInfo != null) {
    zoom = getFirstNodeValue(scanInfo, "ZoomX");
  }

  Element detector = getFirstNode(detectorSettings, "Detector");
  if (detector != null) {
    detectorRefs.add(normalizeDetectorID(detector.getAttribute("Id")));
  }
}

private void translateChannelReferences(
  Element channelElement, Channel channel)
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
  translateMicroscope(instrument);
  translateLightSources(instrument);
  translateDetectors(instrument);
  parseObjectives(getGrandchildren(instrument, "Objective"));
  translateFilterSets(instrument);
  translateFilters(instrument);
  translateDichroics(instrument);
}

private void translateMicroscope(Element instrument) throws FormatException {
  NodeList microscopes = getGrandchildren(instrument, "Microscope");
  if (microscopes == null || microscopes.getLength() == 0) {
    return;
  }

  Element microscope = (Element) microscopes.item(0);
  String[] manufacturer = getManufacturerInformation(microscope);

  store.setMicroscopeManufacturer(manufacturer[0], 0);
  store.setMicroscopeModel(manufacturer[1], 0);
  store.setMicroscopeSerialNumber(manufacturer[2], 0);
  store.setMicroscopeLotNumber(manufacturer[3], 0);

  String microscopeType = getFirstNodeValue(microscope, "Type");
  if (microscopeType != null) {
    store.setMicroscopeType(
      MetadataTools.getMicroscopeType(microscopeType), 0);
  }
}

private void translateLightSources(Element instrument) {
  NodeList lightSources = getGrandchildren(instrument, "LightSource");
  if (lightSources == null) {
    return;
  }

  for (int i = 0; i < lightSources.getLength(); i++) {
    translateLightSource((Element) lightSources.item(i), i);
  }
}

private void translateLightSource(Element lightSource, int index) {
  String[] manufacturer = getManufacturerInformation(lightSource);
  String type = getLightSourceType(lightSource);
  String model = manufacturer[1];

  if (type == null && model == null) {
    model = lightSource.getAttribute("Name");
    if (model.startsWith("LED")) {
      type = "LightEmittingDiode";
    }
    else {
      type = "Laser";
      LOGGER.warn(
        "Unknown light source name '{}'; assuming Laser", model);
    }
  }

  String sourceID = lightSource.getAttribute("Id");
  String metadataID = MetadataTools.createLSID("LightSource", 0, index);
  if (sourceID != null) {
    lightSourceIDs.put(sourceID, metadataID);
  }

  String power = getFirstNodeValue(lightSource, "Power");
  if (!storeLightSource(
    type, metadataID, index, power, manufacturer[0], model,
    manufacturer[2], manufacturer[3]))
  {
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

private boolean storeLightSource(
  String type, String id, int index, String power, String manufacturer,
  String model, String serialNumber, String lotNumber)
{
  Power sourcePower = power == null
    ? null : new Power(Double.parseDouble(power), UNITS.MILLIWATT);

  if ("Laser".equals(type)) {
    store.setLaserID(id, 0, index);
    if (sourcePower != null) {
      store.setLaserPower(sourcePower, 0, index);
    }
    store.setLaserLotNumber(lotNumber, 0, index);
    store.setLaserManufacturer(manufacturer, 0, index);
    store.setLaserModel(model, 0, index);
    store.setLaserSerialNumber(serialNumber, 0, index);
    return true;
  }

  if ("Arc".equals(type)) {
    store.setArcID(id, 0, index);
    if (sourcePower != null) {
      store.setArcPower(sourcePower, 0, index);
    }
    store.setArcLotNumber(lotNumber, 0, index);
    store.setArcManufacturer(manufacturer, 0, index);
    store.setArcModel(model, 0, index);
    store.setArcSerialNumber(serialNumber, 0, index);
    return true;
  }

  if ("LightEmittingDiode".equals(type)) {
    store.setLightEmittingDiodeID(id, 0, index);
    if (sourcePower != null) {
      store.setLightEmittingDiodePower(sourcePower, 0, index);
    }
    store.setLightEmittingDiodeLotNumber(lotNumber, 0, index);
    store.setLightEmittingDiodeManufacturer(manufacturer, 0, index);
    store.setLightEmittingDiodeModel(model, 0, index);
    store.setLightEmittingDiodeSerialNumber(serialNumber, 0, index);
    return true;
  }

  if ("Filament".equals(type)) {
    store.setFilamentID(id, 0, index);
    if (sourcePower != null) {
      store.setFilamentPower(sourcePower, 0, index);
    }
    store.setFilamentLotNumber(lotNumber, 0, index);
    store.setFilamentManufacturer(manufacturer, 0, index);
    store.setFilamentModel(model, 0, index);
    store.setFilamentSerialNumber(serialNumber, 0, index);
    return true;
  }

  return false;
}

private void translateDetectors(Element instrument) throws FormatException {
  NodeList detectors = getGrandchildren(instrument, "Detector");
  if (detectors == null) {
    return;
  }

  HashSet<String> uniqueDetectors = new HashSet<String>();
  for (int i = 0; i < detectors.getLength(); i++) {
    Element detector = (Element) detectors.item(i);
    String detectorID = normalizeDetectorID(detector.getAttribute("Id"));

    if (!uniqueDetectors.add(detectorID)) {
      continue;
    }

    translateDetector(detector, detectorID, uniqueDetectors.size() - 1);
  }
}

private void translateDetector(
  Element detector, String detectorID, int detectorIndex)
  throws FormatException
{
  String[] manufacturer = getManufacturerInformation(detector);

  detectorIDs.add(detectorID);
  store.setDetectorID(detectorID, 0, detectorIndex);
  store.setDetectorManufacturer(manufacturer[0], 0, detectorIndex);
  store.setDetectorModel(manufacturer[1], 0, detectorIndex);
  store.setDetectorSerialNumber(manufacturer[2], 0, detectorIndex);
  store.setDetectorLotNumber(manufacturer[3], 0, detectorIndex);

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

  String gainValue = detectorIndex == 0 || detectorIndex >= gains.size()
    ? gain : gains.get(detectorIndex);
  store.setDetectorGain(
    DataTools.parseDouble(gainValue), 0, detectorIndex);
}

private void translateDetectorOffset(Element detector, int detectorIndex) {
  String offset = getFirstNodeValue(detector, "Offset");
  if (!isEmpty(offset)) {
    store.setDetectorOffset(
      Double.parseDouble(offset), 0, detectorIndex);
  }
}

private void translateDetectorZoom(Element detector, int detectorIndex) {
  zoom = getFirstNodeValue(detector, "Zoom");
  if (isEmpty(zoom)) {
    return;
  }

  int comma = zoom.indexOf(',');
  if (comma >= 0) {
    zoom = zoom.substring(0, comma);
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

private void translateDetectorType(Element detector, int detectorIndex)
  throws FormatException
{
  String detectorType = getFirstNodeValue(detector, "Type");
  if (!isEmpty(detectorType)) {
    store.setDetectorType(
      MetadataTools.getDetectorType(detectorType), 0, detectorIndex);
  }
}

private String normalizeDetectorID(String detectorID) {
  String normalized = detectorID;
  if (normalized.indexOf(' ') >= 0) {
    normalized = normalized.replaceAll("\\s", "");
  }
  if (!normalized.startsWith("Detector:")) {
    normalized = "Detector:" + normalized;
  }
  return normalized;
}

private void translateFilterSets(Element instrument) {
  NodeList filterSets = getGrandchildren(instrument, "FilterSet");
  if (filterSets == null) {
    return;
  }

  for (int i = 0; i < filterSets.getLength(); i++) {
    translateFilterSet((Element) filterSets.item(i), i);
  }
}

private void translateFilterSet(Element filterSet, int index) {
  String[] manufacturer = getManufacturerInformation(filterSet);
  String dichroicRef = getFilterSetDichroicReference(filterSet);
  NodeList excitations = getFilterReferences(
    filterSet, "ExcitationFilters", "ExcitationFilterRef");
  NodeList emissions = getFilterReferences(
    filterSet, "EmissionFilters", "EmissionFilterRef");

  if (dichroicRef != null || excitations != null || emissions != null) {
    store.setFilterSetID(filterSet.getAttribute("Id"), 0, index);
    store.setFilterSetManufacturer(manufacturer[0], 0, index);
    store.setFilterSetModel(manufacturer[1], 0, index);
    store.setFilterSetSerialNumber(manufacturer[2], 0, index);
    store.setFilterSetLotNumber(manufacturer[3], 0, index);
  }

  if (!isEmpty(dichroicRef)) {
    store.setFilterSetDichroicRef(dichroicRef, 0, index);
  }

  storeFilterReferences(excitations, index, true);
  storeFilterReferences(emissions, index, false);
}

private String getFilterSetDichroicReference(Element filterSet) {
  String reference = getFirstNodeValue(filterSet, "DichroicRef");
  if (!isEmpty(reference)) {
    return reference;
  }

  Element referenceElement = getFirstNode(filterSet, "DichroicRef");
  return referenceElement == null
    ? reference : referenceElement.getAttribute("Id");
}

private NodeList getFilterReferences(
  Element filterSet, String containerName, String referenceName)
{
  NodeList references =
    getGrandchildren(filterSet, containerName, referenceName);
  return references == null
    ? filterSet.getElementsByTagName(referenceName) : references;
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

private void translateFilters(Element instrument) throws FormatException {
  NodeList filters = getGrandchildren(instrument, "Filter");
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
  String[] manufacturer = getManufacturerInformation(filter);

  store.setFilterID(filter.getAttribute("Id"), 0, index);
  store.setFilterManufacturer(manufacturer[0], 0, index);
  store.setFilterModel(manufacturer[1], 0, index);
  store.setFilterSerialNumber(manufacturer[2], 0, index);
  store.setFilterLotNumber(manufacturer[3], 0, index);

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
    parseDoubleOrZero(getFirstNodeValue(transmittance, "CutIn")));
  Length cutOut = FormatTools.getCutOut(
    parseDoubleOrZero(getFirstNodeValue(transmittance, "CutOut")));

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

private double parseDoubleOrZero(String value) {
  return value == null ? 0 : Double.parseDouble(value);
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

private void translateDichroics(Element instrument) {
  NodeList dichroics = getGrandchildren(instrument, "Dichroic");
  if (dichroics == null) {
    return;
  }

  for (int i = 0; i < dichroics.getLength(); i++) {
    Element dichroic = (Element) dichroics.item(i);
    String[] manufacturer = getManufacturerInformation(dichroic);

    store.setDichroicID(
      "Dichroic:" + dichroic.getAttribute("Id"), 0, i);
    store.setDichroicManufacturer(manufacturer[0], 0, i);
    store.setDichroicModel(manufacturer[1], 0, i);
    store.setDichroicSerialNumber(manufacturer[2], 0, i);
    store.setDichroicLotNumber(manufacturer[3], 0, i);
  }
}

private String[] getManufacturerInformation(Element element) {
  Element manufacturer = getFirstNode(element, "Manufacturer");
  return new String[] {
    getFirstNodeValue(manufacturer, "Manufacturer"),
    getFirstNodeValue(manufacturer, "Model"),
    getFirstNodeValue(manufacturer, "SerialNumber"),
    getFirstNodeValue(manufacturer, "LotNumber")
  };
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

private boolean isEmpty(String value) {
  return value == null || value.isEmpty();
}