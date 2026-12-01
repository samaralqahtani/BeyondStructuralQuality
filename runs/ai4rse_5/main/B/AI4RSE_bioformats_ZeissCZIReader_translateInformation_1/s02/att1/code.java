private void translateInformation(Element root) throws FormatException {
  NodeList informationNodes = root.getElementsByTagName("Information");
  if (informationNodes == null || informationNodes.getLength() == 0) {
    return;
  }

  Element information = (Element) informationNodes.item(0);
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

  String sizeV = getFirstNodeValue(image, "SizeV");
  if (sizeV != null && angles == 1) {
    angles = Integer.parseInt(sizeV);
  }

  Element dimensions = getFirstNode(image, "Dimensions");
  translateTimeIncrement(dimensions);
  translateScenePositions(dimensions);
  translateChannels(image, dimensions);
}

private void translateObjectiveSettings(Element objectiveSettings) {
  correctionCollar = getFirstNodeValue(objectiveSettings, "CorrectionCollar");
  medium = getFirstNodeValue(objectiveSettings, "Medium");
  refractiveIndex = getFirstNodeValue(objectiveSettings, "RefractiveIndex");
}

private void translateTimeIncrement(Element dimensions) {
  Element timeDimension = getFirstNode(dimensions, "T");
  Element positionsNode = getFirstNode(timeDimension, "Positions");
  Element interval = getFirstNode(positionsNode, "Interval");
  Element incrementNode = getFirstNode(interval, "Increment");

  if (incrementNode != null) {
    timeIncrement = new Time(
      DataTools.parseDouble(incrementNode.getTextContent()), UNITS.SECOND);
  }
}

private void translateScenePositions(Element dimensions) {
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
    nextPosition = translateScenePosition(scene, nextPosition);

    if (isPlate) {
      translatePlateScene(scene);
    }
  }
}

private int translateScenePosition(Element scene, int nextPosition) {
  NodeList positionNodes = scene.getElementsByTagName("Position");

  for (int i = 0; i < positionNodes.getLength(); i++) {
    Element position = (Element) positionNodes.item(i);
    if (nextPosition >= positionsX.length) {
      break;
    }
    if (positionsX[nextPosition] != null) {
      continue;
    }

    positionsX[nextPosition] = micrometerLength(position.getAttribute("X"));
    positionsY[nextPosition] = micrometerLength(position.getAttribute("Y"));
    positionsZ[nextPosition] = micrometerLength(position.getAttribute("Z"));
    nextPosition++;
  }

  if (positionNodes.getLength() == 0 && shouldUseSceneCenter()) {
    translateSceneCenter(scene, nextPosition);
    nextPosition++;
  }

  return nextPosition;
}

private boolean shouldUseSceneCenter() {
  return mosaics <= 1 || Boolean.TRUE.equals(prestitched);
}

private void translateSceneCenter(Element scene, int positionIndex) {
  if (positionIndex >= positionsX.length) {
    return;
  }

  NodeList centerPositions = scene.getElementsByTagName("CenterPosition");
  if (centerPositions.getLength() == 0) {
    return;
  }

  String[] coordinates = centerPositions.item(0).getTextContent().split(",");
  if (coordinates.length > 0) {
    positionsX[positionIndex] = micrometerLength(coordinates[0]);
  }
  if (coordinates.length > 1) {
    positionsY[positionIndex] = micrometerLength(coordinates[1]);
  }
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

  Element detectorSettings = getFirstNode(channelElement, "DetectorSettings");
  translateChannelBinning(detectorSettings);
  translateChannelDetector(detectorSettings);

  Element scanInfo = getFirstNode(channelElement, "LaserScanInfo");
  if (scanInfo != null) {
    zoom = getFirstNodeValue(scanInfo, "ZoomX");
  }

  Element filterSet = getFirstNode(channelElement, "FilterSetRef");
  if (filterSet != null) {
    channel.filterSetRef = filterSet.getAttribute("Id");
  }

  Element lightSource = getFirstNode(channelElement, "LightSource");
  if (lightSource != null) {
    channel.lightSourceRef = lightSource.getAttribute("Id");
  }
}

private void translateChannelBinning(Element detectorSettings) {
  String binning = getFirstNodeValue(detectorSettings, "Binning");
  if (binning != null) {
    binnings.add(binning.replace(",", "x"));
  }
}

private void translateChannelDetector(Element detectorSettings) {
  Element detector = getFirstNode(detectorSettings, "Detector");
  if (detector != null) {
    detectorRefs.add(normalizeDetectorID(detector.getAttribute("Id")));
  }
}

private String normalizeDetectorID(String detectorID) {
  String normalized = detectorID.replaceAll("\\s", "");
  return normalized.startsWith("Detector:")
    ? normalized
    : "Detector:" + normalized;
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
  if (microscopes == null || microscopes.getLength() == 0) {
    return;
  }

  Element microscope = (Element) microscopes.item(0);
  String[] manufacturer = getManufacturerMetadata(microscope);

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

private String[] getManufacturerMetadata(Element parent) {
  Element manufacturer = getFirstNode(parent, "Manufacturer");
  return new String[] {
    getFirstNodeValue(manufacturer, "Manufacturer"),
    getFirstNodeValue(manufacturer, "Model"),
    getFirstNodeValue(manufacturer, "SerialNumber"),
    getFirstNodeValue(manufacturer, "LotNumber")
  };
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
  String[] manufacturer = getManufacturerMetadata(lightSource);
  String type = getLightSourceType(lightSource);
  String name = lightSource.getAttribute("Name");

  if (type == null && manufacturer[1] == null) {
    manufacturer[1] = name;
    if (manufacturer[1].startsWith("LED")) {
      type = "LightEmittingDiode";
    }
    else {
      type = "Laser";
      LOGGER.warn(
        "Unknown light source name '{}'; assuming Laser", manufacturer[1]);
    }
  }

  String sourceID = lightSource.getAttribute("Id");
  String realID = MetadataTools.createLSID("LightSource", 0, index);
  lightSourceIDs.put(sourceID, realID);

  String power = getFirstNodeValue(lightSource, "Power");
  if (!storeLightSource(type, realID, index, power, manufacturer)) {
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
  String type, String id, int index, String power, String[] manufacturer)
{
  if ("Laser".equals(type)) {
    store.setLaserID(id, 0, index);
    if (power != null) {
      store.setLaserPower(toPower(power), 0, index);
    }
    store.setLaserLotNumber(manufacturer[3], 0, index);
    store.setLaserManufacturer(manufacturer[0], 0, index);
    store.setLaserModel(manufacturer[1], 0, index);
    store.setLaserSerialNumber(manufacturer[2], 0, index);
    return true;
  }

  if ("Arc".equals(type)) {
    store.setArcID(id, 0, index);
    if (power != null) {
      store.setArcPower(toPower(power), 0, index);
    }
    store.setArcLotNumber(manufacturer[3], 0, index);
    store.setArcManufacturer(manufacturer[0], 0, index);
    store.setArcModel(manufacturer[1], 0, index);
    store.setArcSerialNumber(manufacturer[2], 0, index);
    return true;
  }

  if ("LightEmittingDiode".equals(type)) {
    store.setLightEmittingDiodeID(id, 0, index);
    if (power != null) {
      store.setLightEmittingDiodePower(toPower(power), 0, index);
    }
    store.setLightEmittingDiodeLotNumber(manufacturer[3], 0, index);
    store.setLightEmittingDiodeManufacturer(manufacturer[0], 0, index);
    store.setLightEmittingDiodeModel(manufacturer[1], 0, index);
    store.setLightEmittingDiodeSerialNumber(manufacturer[2], 0, index);
    return true;
  }

  if ("Filament".equals(type)) {
    store.setFilamentID(id, 0, index);
    if (power != null) {
      store.setFilamentPower(toPower(power), 0, index);
    }
    store.setFilamentLotNumber(manufacturer[3], 0, index);
    store.setFilamentManufacturer(manufacturer[0], 0, index);
    store.setFilamentModel(manufacturer[1], 0, index);
    store.setFilamentSerialNumber(manufacturer[2], 0, index);
    return true;
  }

  return false;
}

private Power toPower(String power) {
  return new Power(Double.parseDouble(power), UNITS.MILLIWATT);
}

private void translateDetectors(NodeList detectors) throws FormatException {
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

    int detectorIndex = uniqueDetectors.size() - 1;
    translateDetector(detector, detectorID, detectorIndex);
  }
}

private void translateDetector(
  Element detector, String detectorID, int detectorIndex)
  throws FormatException
{
  String[] manufacturer = getManufacturerMetadata(detector);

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

  String detectorGain =
    detectorIndex == 0 || detectorIndex >= gains.size()
      ? gain
      : gains.get(detectorIndex);
  store.setDetectorGain(
    DataTools.parseDouble(detectorGain), 0, detectorIndex);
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

private void translateDetectorType(Element detector, int detectorIndex)
  throws FormatException
{
  String detectorType = getFirstNodeValue(detector, "Type");
  if (!isEmpty(detectorType)) {
    store.setDetectorType(
      MetadataTools.getDetectorType(detectorType), 0, detectorIndex);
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
  String[] manufacturer = getManufacturerMetadata(filterSet);
  String dichroicRef = getReferenceValue(filterSet, "DichroicRef");

  NodeList excitations = getGrandchildren(
    filterSet, "ExcitationFilters", "ExcitationFilterRef");
  if (excitations == null) {
    excitations = filterSet.getElementsByTagName("ExcitationFilterRef");
  }

  NodeList emissions = getGrandchildren(
    filterSet, "EmissionFilters", "EmissionFilterRef");
  if (emissions == null) {
    emissions = filterSet.getElementsByTagName("EmissionFilterRef");
  }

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
  String[] manufacturer = getManufacturerMetadata(filter);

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
  String cutIn = getFirstNodeValue(transmittance, "CutIn");
  String cutOut = getFirstNodeValue(transmittance, "CutOut");

  Length in = FormatTools.getCutIn(
    cutIn == null ? 0 : Double.parseDouble(cutIn));
  Length out = FormatTools.getCutOut(
    cutOut == null ? 0 : Double.parseDouble(cutOut));

  if (in != null) {
    store.setTransmittanceRangeCutIn(in, 0, filterIndex);
  }
  if (out != null) {
    store.setTransmittanceRangeCutOut(out, 0, filterIndex);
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
    String[] manufacturer = getManufacturerMetadata(dichroic);

    store.setDichroicID(
      "Dichroic:" + dichroic.getAttribute("Id"), 0, i);
    store.setDichroicManufacturer(manufacturer[0], 0, i);
    store.setDichroicModel(manufacturer[1], 0, i);
    store.setDichroicSerialNumber(manufacturer[2], 0, i);
    store.setDichroicLotNumber(manufacturer[3], 0, i);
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