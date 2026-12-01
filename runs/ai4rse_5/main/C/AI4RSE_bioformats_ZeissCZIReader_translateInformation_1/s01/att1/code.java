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
  Element timeDimension = getFirstNode(dimensions, "T");
  Element positions = getFirstNode(timeDimension, "Positions");
  Element interval = getFirstNode(positions, "Interval");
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
    translateSceneCenter(scene, nextPosition);
    nextPosition++;
  }

  return nextPosition;
}

private boolean shouldUseSceneCenter() {
  return mosaics <= 1 || Boolean.TRUE.equals(prestitched);
}

private void translateSceneCenter(Element scene, int positionIndex) {
  NodeList centerPositions = scene.getElementsByTagName("CenterPosition");
  if (centerPositions.getLength() == 0 || positionIndex >= positionsX.length) {
    return;
  }

  String[] coordinates = centerPositions.item(0).getTextContent().split(",");
  positionsX[positionIndex] = micrometerLength(coordinates[0]);
  positionsY[positionIndex] = micrometerLength(coordinates[1]);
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
  translateChannelDetectorSettings(detectorSettings);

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

private void translateChannelDetectorSettings(Element detectorSettings) {
  String binning = getFirstNodeValue(detectorSettings, "Binning");
  if (binning != null) {
    binnings.add(binning.replaceAll(",", "x"));
  }

  Element detector = getFirstNode(detectorSettings, "Detector");
  if (detector != null) {
    detectorRefs.add(normalizeDetectorID(detector.getAttribute("Id")));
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
  if (microscopes == null) {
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
  String metadataID = MetadataTools.createLSID("LightSource", 0, index);
  if (sourceID != null) {
    lightSourceIDs.put(sourceID, metadataID);
  }

  String power = getFirstNodeValue(lightSource, "Power");
  if ("Laser".equals(type)) {
    setLaserMetadata(metadataID, index, manufacturer, power);
  }
  else if ("Arc".equals(type)) {
    setArcMetadata(metadataID, index, manufacturer, power);
  }
  else if ("LightEmittingDiode".equals(type)) {
    setLedMetadata(metadataID, index, manufacturer, power);
  }
  else if ("Filament".equals(type)) {
    setFilamentMetadata(metadataID, index, manufacturer, power);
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

private void setLaserMetadata(
  String id, int index, String[] manufacturer, String power)
{
  store.setLaserID(id, 0, index);
  if (power != null) {
    store.setLaserPower(toMilliwattPower(power), 0, index);
  }
  store.setLaserLotNumber(manufacturer[3], 0, index);
  store.setLaserManufacturer(manufacturer[0], 0, index);
  store.setLaserModel(manufacturer[1], 0, index);
  store.setLaserSerialNumber(manufacturer[2], 0, index);
}

private void setArcMetadata(
  String id, int index, String[] manufacturer, String power)
{
  store.setArcID(id, 0, index);
  if (power != null) {
    store.setArcPower(toMilliwattPower(power), 0, index);
  }
  store.setArcLotNumber(manufacturer[3], 0, index);
  store.setArcManufacturer(manufacturer[0], 0, index);
  store.setArcModel(manufacturer[1], 0, index);
  store.setArcSerialNumber(manufacturer[2], 0, index);
}

private void setLedMetadata(
  String id, int index, String[] manufacturer, String power)
{
  store.setLightEmittingDiodeID(id, 0, index);
  if (power != null) {
    store.setLightEmittingDiodePower(toMilliwattPower(power), 0, index);
  }
  store.setLightEmittingDiodeLotNumber(manufacturer[3], 0, index);
  store.setLightEmittingDiodeManufacturer(manufacturer[0], 0, index);
  store.setLightEmittingDiodeModel(manufacturer[1], 0, index);
  store.setLightEmittingDiodeSerialNumber(manufacturer[2], 0, index);
}

private void setFilamentMetadata(
  String id, int index, String[] manufacturer, String power)
{
  store.setFilamentID(id, 0, index);
  if (power != null) {
    store.setFilamentPower(toMilliwattPower(power), 0, index);
  }
  store.setFilamentLotNumber(manufacturer[3], 0, index);
  store.setFilamentManufacturer(manufacturer[0], 0, index);
  store.setFilamentModel(manufacturer[1], 0, index);
  store.setFilamentSerialNumber(manufacturer[2], 0, index);
}

private Power toMilliwattPower(String value) {
  return new Power(Double.parseDouble(value), UNITS.MILLIWATT);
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
  if (gain == null || gain.isEmpty()) {
    return;
  }

  String value = detectorIndex == 0 || detectorIndex >= gains.size()
    ? gain
    : gains.get(detectorIndex);
  store.setDetectorGain(DataTools.parseDouble(value), 0, detectorIndex);
}

private void translateDetectorOffset(Element detector, int detectorIndex) {
  String offset = getFirstNodeValue(detector, "Offset");
  if (offset != null && !offset.isEmpty()) {
    store.setDetectorOffset(
      Double.parseDouble(offset), 0, detectorIndex);
  }
}

private void translateDetectorZoom(Element detector, int detectorIndex) {
  zoom = getFirstNodeValue(detector, "Zoom");
  if (zoom == null || zoom.isEmpty()) {
    return;
  }

  int separator = zoom.indexOf(',');
  if (separator >= 0) {
    zoom = zoom.substring(0, separator);
  }
  store.setDetectorZoom(
    DataTools.parseDouble(zoom), 0, detectorIndex);
}

private void translateDetectorAmplificationGain(
  Element detector, int detectorIndex)
{
  String amplificationGain =
    getFirstNodeValue(detector, "AmplificationGain");
  if (amplificationGain != null && !amplificationGain.isEmpty()) {
    store.setDetectorAmplificationGain(
      Double.parseDouble(amplificationGain), 0, detectorIndex);
  }
}

private void translateDetectorType(Element detector, int detectorIndex)
  throws FormatException
{
  String detectorType = getFirstNodeValue(detector, "Type");
  if (detectorType != null && !detectorType.isEmpty()) {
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
  String[] manufacturer = getManufacturerMetadata(filterSet);
  String dichroicRef = getFirstNodeValue(filterSet, "DichroicRef");
  NodeList excitations = getGrandchildren(
    filterSet, "ExcitationFilters", "ExcitationFilterRef");
  NodeList emissions = getGrandchildren(
    filterSet, "EmissionFilters", "EmissionFilterRef");

  if (dichroicRef == null || dichroicRef.isEmpty()) {
    Element ref = getFirstNode(filterSet, "DichroicRef");
    if (ref != null) {
      dichroicRef = ref.getAttribute("Id");
    }
  }
  if (excitations == null) {
    excitations = filterSet.getElementsByTagName("ExcitationFilterRef");
  }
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

  if (dichroicRef != null && !dichroicRef.isEmpty()) {
    store.setFilterSetDichroicRef(dichroicRef, 0, index);
  }

  translateExcitationFilterRefs(excitations, index);
  translateEmissionFilterRefs(emissions, index);
}

private void translateExcitationFilterRefs(
  NodeList references, int filterSetIndex)
{
  if (references == null) {
    return;
  }

  for (int i = 0; i < references.getLength(); i++) {
    String reference = getReferenceValue((Element) references.item(i));
    if (reference != null && !reference.isEmpty()) {
      store.setFilterSetExcitationFilterRef(
        reference, 0, filterSetIndex, i);
    }
  }
}

private void translateEmissionFilterRefs(
  NodeList references, int filterSetIndex)
{
  if (references == null) {
    return;
  }

  for (int i = 0; i < references.getLength(); i++) {
    String reference = getReferenceValue((Element) references.item(i));
    if (reference != null && !reference.isEmpty()) {
      store.setFilterSetEmissionFilterRef(
        reference, 0, filterSetIndex, i);
    }
  }
}

private String getReferenceValue(Element reference) {
  String value = reference.getTextContent();
  return value == null || value.isEmpty()
    ? reference.getAttribute("Id")
    : value;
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
  String[] manufacturer = getManufacturerMetadata(filter);

  store.setFilterID(filter.getAttribute("Id"), 0, index);
  store.setFilterManufacturer(manufacturer[0], 0, index);
  store.setFilterModel(manufacturer[1], 0, index);
  store.setFilterSerialNumber(manufacturer[2], 0, index);
  store.setFilterLotNumber(manufacturer[3], 0, index);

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

  setTransmittanceTolerances(transmittance, filterIndex);

  String percent = getFirstNodeValue(transmittance, "Transmittance");
  if (percent != null) {
    store.setTransmittanceRangeTransmittance(
      PercentFraction.valueOf(percent), 0, filterIndex);
  }
}

private void setTransmittanceTolerances(
  Element transmittance, int filterIndex)
{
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
}

private void translateDichroics(Element instrument) {
  NodeList dichroics = getGrandchildren(instrument, "Dichroic");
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

private String[] getManufacturerMetadata(Element element) {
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