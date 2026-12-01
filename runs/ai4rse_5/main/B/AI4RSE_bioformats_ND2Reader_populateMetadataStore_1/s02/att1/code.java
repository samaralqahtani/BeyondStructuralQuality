private void populateMetadataStore(ND2Handler handler) throws FormatException {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateImageNames(store, handler);
  ArrayList<String> channelNames = initializeChannelColors(handler);

  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  String instrumentID = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentID, 0);

  linkImagesToInstrument(store, instrumentID);
  populatePhysicalDimensions(store, handler);
  populatePlaneMetadata(store, handler);

  if (handler == null) {
    setSeries(0);
    return;
  }

  populateInstrumentMetadata(store, handler, channelNames);
  setSeries(0);

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
    handler.populateROIs(store);
  }
}

private void populateImageNames(MetadataStore store, ND2Handler handler) {
  if (handler == null) {
    return;
  }

  String filename = new Location(getCurrentFile()).getName();
  ArrayList<String> positionNames = handler.getPositionNames();
  int nameWidth = String.valueOf(getSeriesCount()).length();

  for (int series = 0; series < getSeriesCount(); series++) {
    String defaultSuffix =
      String.format("(series %0" + nameWidth + "d)", series + 1);
    String suffix = getPositionName(positionNames, series, defaultSuffix);
    store.setImageName((filename + " " + suffix).trim(), series);
  }
}

private String getPositionName(
  ArrayList<String> positionNames, int series, String defaultName)
{
  if (series >= positionNames.size()) {
    return defaultName;
  }

  String positionName = positionNames.get(series);
  return positionName == null || positionName.isEmpty() ?
    defaultName : positionName;
}

private ArrayList<String> initializeChannelColors(ND2Handler handler) {
  colors = new int[getEffectiveSizeC()];
  ArrayList<String> channelNames = new ArrayList<>();

  if (handler == null) {
    return channelNames;
  }

  channelNames = handler.getChannelNames();
  if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
    channelNames = backupHandler.getChannelNames();
  }
  if (channelNames.size() < getEffectiveSizeC()) {
    channelNames = textChannelNames;
  }
  if (channelNames == null) {
    channelNames = new ArrayList<>();
  }

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < channelNames.size()) {
      Integer color = channelColors.get(channelNames.get(channel));
      colors[channel] = color == null ? 0 : color;
    }
  }
  return channelNames;
}

private void linkImagesToInstrument(
  MetadataStore store, String instrumentID)
{
  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageInstrumentRef(instrumentID, series);
    populateChannelColors(store, series);
  }
}

private void populateChannelColors(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    int red = colors[channel] & 0xff;
    int green = (colors[channel] >> 8) & 0xff;
    int blue = (colors[channel] >> 16) & 0xff;

    if (red != 0 || green != 0 || blue != 0) {
      store.setChannelColor(
        new Color(red, green, blue, 255), series, channel);
    }
  }
}

private void populatePhysicalDimensions(
  MetadataStore store, ND2Handler handler)
{
  if (handler == null) {
    return;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    populatePhysicalDimensions(store, handler, series);
  }
}

private void populatePhysicalDimensions(
  MetadataStore store, ND2Handler handler, int series)
{
  Length physicalSizeX = getPhysicalSizeX(handler);
  Length physicalSizeY = getPhysicalSizeY(handler);
  Length physicalSizeZ = getPhysicalSizeZ(handler);

  if (physicalSizeX != null) {
    store.setPixelsPhysicalSizeX(physicalSizeX, series);
  }
  if (physicalSizeY != null) {
    store.setPixelsPhysicalSizeY(physicalSizeY, series);
  }
  if (physicalSizeZ != null) {
    store.setPixelsPhysicalSizeZ(physicalSizeZ, series);
  }
}

private Length getPhysicalSizeX(ND2Handler handler) {
  double sizeX = trueSizeX > 0 ? trueSizeX : handler.getPixelSizeX();
  return FormatTools.getPhysicalSizeX(sizeX);
}

private Length getPhysicalSizeY(ND2Handler handler) {
  if (trueSizeY > 0) {
    return FormatTools.getPhysicalSizeY(trueSizeY);
  }
  if (trueSizeX > 0) {
    return FormatTools.getPhysicalSizeY(trueSizeX);
  }

  Length sizeY = FormatTools.getPhysicalSizeY(handler.getPixelSizeY());
  return sizeY != null ?
    sizeY : FormatTools.getPhysicalSizeY(handler.getPixelSizeX());
}

private Length getPhysicalSizeZ(ND2Handler handler) {
  double sizeZ =
    trueSizeZ != null && trueSizeZ > 0 ? trueSizeZ : handler.getPixelSizeZ();
  return FormatTools.getPhysicalSizeZ(sizeZ);
}

private void populatePlaneMetadata(
  MetadataStore store, ND2Handler handler)
{
  selectExposureTimes(handler);
  initializeStagePositions(handler);

  int channelFactor = split ? getSizeC() : 1;
  int zcPlanes = getImageCount() / (channelFactor * getSizeT());

  for (int series = 0; series < getSeriesCount(); series++) {
    populatePlaneTiming(store, series, zcPlanes);
    populateStagePositions(store, series, zcPlanes);
  }
}

private void selectExposureTimes(ND2Handler handler) {
  for (Double time : exposureTime) {
    addGlobalMetaList("Exposure time (text)", time);
  }

  if (handler == null || handler.getExposureTimes().isEmpty()) {
    return;
  }

  ArrayList<Double> primaryTimes = handler.getExposureTimes();
  addExposureMetadata("Exposure time (primary XML)", primaryTimes);

  ArrayList<Double> secondaryTimes = null;
  if (backupHandler != null) {
    secondaryTimes = backupHandler.getExposureTimes();
    addExposureMetadata("Exposure time (secondary XML)", secondaryTimes);
  }

  if (exposureTime.isEmpty() ||
      primaryTimes.size() == 1 ||
      exposureTime.size() % getSizeC() != 0)
  {
    exposureTime = primaryTimes;
    if (secondaryTimes != null &&
        secondaryTimes.size() > exposureTime.size())
    {
      exposureTime = secondaryTimes;
    }
  }
  else if (secondaryTimes == null || secondaryTimes.isEmpty()) {
    exposureTime = primaryTimes;
  }
  else if (secondaryTimes.size() == exposureTime.size()) {
    exposureTime = secondaryTimes;
  }
}

private void addExposureMetadata(String key, ArrayList<Double> times) {
  for (Double time : times) {
    addGlobalMetaList(key, time);
  }
}

private void initializeStagePositions(ND2Handler handler) {
  if (handler == null) {
    return;
  }

  if (posX == null) {
    posX = handler.getXPositions();
  }
  if (posY == null) {
    posY = handler.getYPositions();
  }
  if (posZ == null) {
    posZ = handler.getZPositions();
  }
}

private void populatePlaneTiming(
  MetadataStore store, int series, int zcPlanes)
{
  if (tsT.isEmpty()) {
    return;
  }

  setSeries(series);
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    populateDeltaT(store, series, plane, coordinates, zcPlanes);
    populateExposureTime(store, series, plane, coordinates[1]);
  }
}

private void populateDeltaT(
  MetadataStore store, int series, int plane, int[] coordinates, int zcPlanes)
{
  int timestampIndex =
    getTimestampIndex(series, plane, coordinates, zcPlanes);

  if (timestampIndex < tsT.size()) {
    store.setPlaneDeltaT(
      new Time(tsT.get(timestampIndex), UNITS.SECOND), series, plane);
  }
}

private int getTimestampIndex(
  int series, int plane, int[] coordinates, int zcPlanes)
{
  int timestampIndex = coordinates[0];

  if (!split || getSeriesCount() == 1) {
    timestampIndex =
      getIndex(coordinates[0], split ? 0 : coordinates[1], 0);
  }

  timestampIndex +=
    (coordinates[2] * getSeriesCount() + series) * zcPlanes;

  if (tsT.size() == getImageCount()) {
    return plane;
  }
  if (tsT.size() == getSizeZ()) {
    return coordinates[0];
  }
  if (tsT.size() == getSizeZ() * getSizeT()) {
    return plane / getEffectiveSizeC();
  }
  return timestampIndex;
}

private void populateExposureTime(
  MetadataStore store, int series, int plane, int channel)
{
  int exposureIndex = series * getSizeC() + channel;

  if (exposureTime.size() >= getSizeC() &&
      exposureTime.size() < getSizeC() * getSeriesCount())
  {
    exposureIndex = channel;
  }
  else if (exposureTime.size() == 1) {
    exposureIndex = 0;
  }

  if (exposureIndex < exposureTime.size()) {
    Double value = exposureTime.get(exposureIndex);
    if (value != null) {
      store.setPlaneExposureTime(
        new Time(value, UNITS.SECOND), series, plane);
    }
  }
}

private void populateStagePositions(
  MetadataStore store, int series, int zcPlanes)
{
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    int positionIndex = coordinates[0] +
      (coordinates[2] * getSeriesCount() + series) * zcPlanes;

    positionIndex =
      populateXPosition(store, series, plane, positionIndex);
    populateYPosition(store, series, plane, positionIndex);
    populateZPosition(store, series, plane, positionIndex);
  }
}

private int populateXPosition(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posX == null) {
    return positionIndex;
  }

  if (positionIndex >= posX.size()) {
    positionIndex = series;
  }
  if (positionIndex < posX.size()) {
    Length position = posX.get(positionIndex);
    String key = "X position ";
    store.setPlanePositionX(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key + "for position", position);
  }
  return positionIndex;
}

private void populateYPosition(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posY == null || positionIndex >= posY.size()) {
    return;
  }

  Length position = posY.get(positionIndex);
  String key = "Y position ";
  store.setPlanePositionY(position, series, plane);
  addSeriesMetaList(key, position);
  addGlobalMetaList(key + "for position", position);
}

private void populateZPosition(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posZ == null || positionIndex >= posZ.size()) {
    return;
  }

  Length position = posZ.get(positionIndex);
  String key = "Z position for position, plane";
  store.setPlanePositionZ(position, series, plane);
  addSeriesMetaList(key, position);
  addGlobalMetaList(key, position);
}

private void populateInstrumentMetadata(
  MetadataStore store, ND2Handler handler,
  ArrayList<String> channelNames)
{
  String detectorID = populateDetector(store, handler);
  populateChannels(store, handler, channelNames, detectorID);
  populateTemperatures(store, handler.getTemperatures());
  populateDetectorVoltage(store, handler);
  populateObjective(store, handler);
}

private String populateDetector(
  MetadataStore store, ND2Handler handler)
{
  String detectorID = MetadataTools.createLSID("Detector", 0, 0);
  store.setDetectorID(detectorID, 0, 0);
  store.setDetectorModel(handler.getCameraModel(), 0, 0);
  store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);
  return detectorID;
}

private void populateChannels(
  MetadataStore store, ND2Handler handler,
  ArrayList<String> channelNames, String detectorID)
{
  ArrayList<String> modalities = handler.getModalities();
  ArrayList<String> binnings = handler.getBinnings();
  ArrayList<Double> speeds = handler.getSpeeds();
  ArrayList<Double> gains = handler.getGains();
  ArrayList<Double> excitationWavelengths =
    handler.getExcitationWavelengths();
  ArrayList<Double> emissionWavelengths =
    handler.getEmissionWavelengths();

  if (backupHandler != null) {
    if (emissionWavelengths.isEmpty()) {
      emissionWavelengths = backupHandler.getEmissionWavelengths();
    }
    if (excitationWavelengths.isEmpty()) {
      excitationWavelengths = backupHandler.getExcitationWavelengths();
    }
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
      populateChannel(
        store, handler, channelNames, modalities, binnings, speeds, gains,
        excitationWavelengths, emissionWavelengths, detectorID,
        series, channel);
    }
  }
}

private void populateChannel(
  MetadataStore store,
  ND2Handler handler,
  ArrayList<String> channelNames,
  ArrayList<String> modalities,
  ArrayList<String> binnings,
  ArrayList<Double> speeds,
  ArrayList<Double> gains,
  ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths,
  String detectorID,
  int series,
  int channel)
{
  populatePinholeSize(store, handler, series, channel);
  setChannelName(store, channelNames, series, channel);
  setChannelModality(store, modalities, series, channel);
  setEmissionWavelength(
    store, emissionWavelengths, series, channel);
  setExcitationWavelength(
    store, excitationWavelengths, series, channel);
  setDetectorSettings(
    store, binnings, speeds, gains, detectorID, series, channel);
}

private void populatePinholeSize(
  MetadataStore store, ND2Handler handler, int series, int channel)
{
  Double pinholeSize = handler.getPinholeSize();
  if (pinholeSize != null) {
    store.setChannelPinholeSize(
      new Length(pinholeSize, UNITS.MICROMETER), series, channel);
  }
}

private void setChannelName(
  MetadataStore store, ArrayList<String> channelNames,
  int series, int channel)
{
  if (channel < channelNames.size()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
}

private void setChannelModality(
  MetadataStore store, ArrayList<String> modalities,
  int series, int channel)
{
  if (channel < modalities.size()) {
    store.setChannelAcquisitionMode(
      MetadataTools.getAcquisitionMode(modalities.get(channel)),
      series, channel);
  }
}

private void setEmissionWavelength(
  MetadataStore store, ArrayList<Double> emissionWavelengths,
  int series, int channel)
{
  Double value = null;
  if (channel < emissionWavelengths.size()) {
    value = emissionWavelengths.get(channel);
  }
  else if (channel < textEmissionWavelengths.size()) {
    value = textEmissionWavelengths.get(channel);
  }

  if (value != null) {
    Length emission = FormatTools.getEmissionWavelength(value);
    if (emission != null) {
      store.setChannelEmissionWavelength(emission, series, channel);
    }
    return;
  }

  if (!emissionWavelengths.isEmpty() ||
      !textEmissionWavelengths.isEmpty())
  {
    store.setChannelColor(
      new Color(255, 255, 255, 255), series, channel);
  }
}

private void setExcitationWavelength(
  MetadataStore store, ArrayList<Double> excitationWavelengths,
  int series, int channel)
{
  if (channel >= excitationWavelengths.size()) {
    return;
  }

  Length excitation = FormatTools.getExcitationWavelength(
    excitationWavelengths.get(channel));
  if (excitation != null) {
    store.setChannelExcitationWavelength(
      excitation, series, channel);
  }
}

private void setDetectorSettings(
  MetadataStore store,
  ArrayList<String> binnings,
  ArrayList<Double> speeds,
  ArrayList<Double> gains,
  String detectorID,
  int series,
  int channel)
{
  if (channel < binnings.size()) {
    store.setDetectorSettingsBinning(
      MetadataTools.getBinning(binnings.get(channel)), series, channel);
  }
  if (channel < gains.size()) {
    store.setDetectorSettingsGain(gains.get(channel), series, channel);
  }
  if (channel < speeds.size()) {
    store.setDetectorSettingsReadOutRate(
      new Frequency(speeds.get(channel), UNITS.HERTZ), series, channel);
  }
  store.setDetectorSettingsID(detectorID, series, channel);
}

private void populateTemperatures(
  MetadataStore store, ArrayList<Double> temperatures)
{
  for (int series = 0; series < getSeriesCount(); series++) {
    int index = series * getSizeC();
    if (index < temperatures.size()) {
      store.setImagingEnvironmentTemperature(
        new Temperature(temperatures.get(index), UNITS.CELSIUS), series);
    }
  }
}

private void populateDetectorVoltage(
  MetadataStore store, ND2Handler handler)
{
  Double voltage = handler.getVoltage();
  if (voltage != null) {
    store.setDetectorSettingsVoltage(
      new ElectricPotential(voltage, UNITS.VOLT), 0, 0);
  }
}

private void populateObjective(
  MetadataStore store, ND2Handler handler)
{
  populateObjectiveProperties(store, handler);

  String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
  store.setObjectiveID(objectiveID, 0, 0);

  if (refractiveIndex == null) {
    refractiveIndex = handler.getRefractiveIndex();
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setObjectiveSettingsID(objectiveID, series);
    if (refractiveIndex != null) {
      store.setObjectiveSettingsRefractiveIndex(
        refractiveIndex, series);
    }
  }
}

private void populateObjectiveProperties(
  MetadataStore store, ND2Handler handler)
{
  if (lensNA == null) {
    lensNA = handler.getNumericalAperture();
  }
  if (lensNA != null) {
    store.setObjectiveLensNA(lensNA, 0, 0);
  }

  if (objectiveMag == null) {
    objectiveMag = handler.getMagnification();
  }
  if (objectiveMag != null) {
    store.setObjectiveCalibratedMagnification(objectiveMag, 0, 0);
  }

  if (objectiveModel == null) {
    objectiveModel = handler.getObjectiveModel();
  }
  store.setObjectiveModel(objectiveModel, 0, 0);

  String immersion = handler.getImmersion();
  store.setObjectiveImmersion(
    MetadataTools.getImmersion(
      immersion == null ? "Other" : immersion), 0, 0);

  String correction = handler.getCorrection();
  store.setObjectiveCorrection(
    MetadataTools.getCorrection(
      correction == null || correction.isEmpty() ? "Other" : correction),
    0, 0);
}