private void populateMetadataStore(ND2Handler handler) throws FormatException
{
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateImageNames(store, handler);

  ArrayList<String> channelNames = initializeChannelColors(handler);

  if (isMinimumMetadata()) {
    return;
  }

  String instrumentID = populateInstrument(store);
  populatePhysicalDimensions(store, handler);
  populateExposureMetadata(handler);
  populatePlaneMetadata(store, handler);

  if (handler == null) {
    setSeries(0);
    return;
  }

  populateDetectorMetadata(store, handler, channelNames, instrumentID);
  populateObjectiveMetadata(store, handler);

  setSeries(0);

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
    handler.populateROIs(store);
  }
}

private void populateImageNames(MetadataStore store, ND2Handler handler)
{
  if (handler == null) {
    return;
  }

  String filename = new Location(getCurrentFile()).getName();
  ArrayList<String> positionNames = handler.getPositionNames();
  int seriesCount = getSeriesCount();
  int nameWidth = String.valueOf(seriesCount).length();

  for (int series = 0; series < seriesCount; series++) {
    String generatedSuffix = String.format(
      "(series %0" + nameWidth + "d)", series + 1);
    String suffix = getPositionName(positionNames, series, generatedSuffix);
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
  return positionName == null || positionName.length() == 0 ?
    defaultName : positionName;
}

private ArrayList<String> initializeChannelColors(ND2Handler handler)
{
  colors = new int[getEffectiveSizeC()];

  if (handler == null) {
    return null;
  }

  ArrayList<String> channelNames = selectChannelNames(handler);
  int channelCount = Math.min(getEffectiveSizeC(), channelNames.size());

  for (int channel = 0; channel < channelCount; channel++) {
    Integer color = channelColors.get(channelNames.get(channel));
    colors[channel] = color == null ? 0 : color.intValue();
  }

  return channelNames;
}

private ArrayList<String> selectChannelNames(ND2Handler handler)
{
  ArrayList<String> channelNames = handler.getChannelNames();

  if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
    channelNames = backupHandler.getChannelNames();
  }
  if (channelNames.size() < getEffectiveSizeC()) {
    channelNames = textChannelNames;
  }

  return channelNames;
}

private boolean isMinimumMetadata()
{
  return getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM;
}

private String populateInstrument(MetadataStore store)
{
  String instrumentID = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentID, 0);

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageInstrumentRef(instrumentID, series);
    populateChannelColors(store, series);
  }

  return instrumentID;
}

private void populateChannelColors(MetadataStore store, int series)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    Color color = toMetadataColor(colors[channel]);
    if (color != null) {
      store.setChannelColor(color, series, channel);
    }
  }
}

private Color toMetadataColor(int packedColor)
{
  int red = packedColor & 0xff;
  int green = packedColor >> 8 & 0xff;
  int blue = packedColor >> 16 & 0xff;

  if (red == 0 && green == 0 && blue == 0) {
    return null;
  }

  return new Color(red, green, blue, 255);
}

private void populatePhysicalDimensions(
  MetadataStore store, ND2Handler handler)
{
  if (handler == null) {
    return;
  }

  Length physicalSizeX = resolvePhysicalSizeX(handler.getPixelSizeX());
  Length physicalSizeY = resolvePhysicalSizeY(
    handler.getPixelSizeX(), handler.getPixelSizeY());
  Length physicalSizeZ = resolvePhysicalSizeZ(handler.getPixelSizeZ());

  for (int series = 0; series < getSeriesCount(); series++) {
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
}

private Length resolvePhysicalSizeX(double handlerSizeX)
{
  return trueSizeX > 0 ?
    FormatTools.getPhysicalSizeX(trueSizeX) :
    FormatTools.getPhysicalSizeX(handlerSizeX);
}

private Length resolvePhysicalSizeY(double handlerSizeX, double handlerSizeY)
{
  if (trueSizeY > 0) {
    return FormatTools.getPhysicalSizeY(trueSizeY);
  }
  if (trueSizeX > 0) {
    return FormatTools.getPhysicalSizeY(trueSizeX);
  }

  Length size = FormatTools.getPhysicalSizeY(handlerSizeY);
  return size == null ? FormatTools.getPhysicalSizeY(handlerSizeX) : size;
}

private Length resolvePhysicalSizeZ(double handlerSizeZ)
{
  return trueSizeZ != null && trueSizeZ > 0 ?
    FormatTools.getPhysicalSizeZ(trueSizeZ) :
    FormatTools.getPhysicalSizeZ(handlerSizeZ);
}

private void populateExposureMetadata(ND2Handler handler)
{
  addExposureMetadata("Exposure time (text)", exposureTime);

  if (handler == null || handler.getExposureTimes().isEmpty()) {
    return;
  }

  ArrayList<Double> primaryExposureTimes = handler.getExposureTimes();
  addExposureMetadata("Exposure time (primary XML)", primaryExposureTimes);

  ArrayList<Double> secondaryExposureTimes = null;
  if (backupHandler != null) {
    secondaryExposureTimes = backupHandler.getExposureTimes();
    addExposureMetadata(
      "Exposure time (secondary XML)", secondaryExposureTimes);
  }

  exposureTime = selectExposureTimes(
    exposureTime, primaryExposureTimes, secondaryExposureTimes);
}

private void addExposureMetadata(String key, ArrayList<Double> values)
{
  for (Double value : values) {
    addGlobalMetaList(key, value);
  }
}

private ArrayList<Double> selectExposureTimes(
  ArrayList<Double> textTimes,
  ArrayList<Double> primaryTimes,
  ArrayList<Double> secondaryTimes)
{
  if (textTimes.isEmpty() ||
      primaryTimes.size() == 1 ||
      textTimes.size() % getSizeC() != 0)
  {
    if (secondaryTimes != null &&
        secondaryTimes.size() > primaryTimes.size())
    {
      return secondaryTimes;
    }
    return primaryTimes;
  }

  if (secondaryTimes == null || secondaryTimes.isEmpty()) {
    return primaryTimes;
  }

  if (secondaryTimes.size() == textTimes.size()) {
    return secondaryTimes;
  }

  return textTimes;
}

private void populatePlaneMetadata(
  MetadataStore store, ND2Handler handler)
{
  int zcPlanes =
    getImageCount() / ((split ? getSizeC() : 1) * getSizeT());

  initializeStagePositions(handler);

  for (int series = 0; series < getSeriesCount(); series++) {
    setSeries(series);
    populatePlaneTiming(store, series, zcPlanes);
    populatePlanePositions(store, series, zcPlanes);
  }
}

private void initializeStagePositions(ND2Handler handler)
{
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

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    populatePlaneDeltaT(store, series, plane, coordinates, zcPlanes);
    populatePlaneExposureTime(store, series, plane, coordinates);
  }
}

private void populatePlaneDeltaT(
  MetadataStore store,
  int series,
  int plane,
  int[] coordinates,
  int zcPlanes)
{
  int stampIndex =
    getTimestampIndex(series, plane, coordinates, zcPlanes);

  if (stampIndex < tsT.size()) {
    store.setPlaneDeltaT(
      new Time(tsT.get(stampIndex), UNITS.SECOND), series, plane);
  }
}

private int getTimestampIndex(
  int series, int plane, int[] coordinates, int zcPlanes)
{
  int stampIndex = coordinates[0];

  if (!split || getSeriesCount() == 1) {
    stampIndex = getIndex(
      coordinates[0], split ? 0 : coordinates[1], 0);
  }

  stampIndex +=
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

  return stampIndex;
}

private void populatePlaneExposureTime(
  MetadataStore store, int series, int plane, int[] coordinates)
{
  int index = getExposureTimeIndex(series, coordinates[1]);

  if (index < exposureTime.size() && exposureTime.get(index) != null) {
    store.setPlaneExposureTime(
      new Time(exposureTime.get(index), UNITS.SECOND), series, plane);
  }
}

private int getExposureTimeIndex(int series, int channel)
{
  if (exposureTime.size() == 1) {
    return 0;
  }

  if (exposureTime.size() >= getSizeC() &&
      exposureTime.size() < getSizeC() * getSeriesCount())
  {
    return channel;
  }

  return series * getSizeC() + channel;
}

private void populatePlanePositions(
  MetadataStore store, int series, int zcPlanes)
{
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    int positionIndex = coordinates[0] +
      (coordinates[2] * getSeriesCount() + series) * zcPlanes;

    populateXPosition(store, series, plane, positionIndex);
    populateYPosition(store, series, plane, positionIndex);
    populateZPosition(store, series, plane, positionIndex);
  }
}

private void populateXPosition(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posX == null) {
    return;
  }

  int index = positionIndex < posX.size() ? positionIndex : series;
  if (index >= posX.size()) {
    return;
  }

  Length position = posX.get(index);
  String key = "X position ";
  store.setPlanePositionX(position, series, plane);
  addSeriesMetaList(key, position);
  addGlobalMetaList(key + "for position", position);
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

private void populateDetectorMetadata(
  MetadataStore store,
  ND2Handler handler,
  ArrayList<String> channelNames,
  String instrumentID)
{
  String detectorID = MetadataTools.createLSID("Detector", 0, 0);
  store.setDetectorID(detectorID, 0, 0);
  store.setDetectorModel(handler.getCameraModel(), 0, 0);
  store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

  ArrayList<String> modalities = handler.getModalities();
  ArrayList<String> binnings = handler.getBinnings();
  ArrayList<Double> speeds = handler.getSpeeds();
  ArrayList<Double> gains = handler.getGains();
  ArrayList<Double> temperatures = handler.getTemperatures();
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
      populateChannelMetadata(
        store, handler, detectorID, series, channel, channelNames,
        modalities, binnings, speeds, gains,
        excitationWavelengths, emissionWavelengths);
    }
  }

  populateTemperatures(store, temperatures);
  populateDetectorVoltage(store, handler);
}

private void populateChannelMetadata(
  MetadataStore store,
  ND2Handler handler,
  String detectorID,
  int series,
  int channel,
  ArrayList<String> channelNames,
  ArrayList<String> modalities,
  ArrayList<String> binnings,
  ArrayList<Double> speeds,
  ArrayList<Double> gains,
  ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths)
{
  populatePinholeSize(store, handler, series, channel);
  populateChannelName(store, channelNames, series, channel);
  populateAcquisitionMode(store, modalities, series, channel);
  populateEmissionWavelength(
    store, emissionWavelengths, series, channel);
  populateExcitationWavelength(
    store, excitationWavelengths, series, channel);
  populateBinning(store, binnings, series, channel);
  populateGain(store, gains, series, channel);
  populateReadoutRate(store, speeds, series, channel);
  store.setDetectorSettingsID(detectorID, series, channel);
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

private void populateChannelName(
  MetadataStore store,
  ArrayList<String> channelNames,
  int series,
  int channel)
{
  if (channelNames != null && channel < channelNames.size()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
}

private void populateAcquisitionMode(
  MetadataStore store,
  ArrayList<String> modalities,
  int series,
  int channel)
{
  if (channel < modalities.size()) {
    store.setChannelAcquisitionMode(
      MetadataTools.getAcquisitionMode(modalities.get(channel)),
      series, channel);
  }
}

private void populateEmissionWavelength(
  MetadataStore store,
  ArrayList<Double> emissionWavelengths,
  int series,
  int channel)
{
  Double value = getEmissionWavelength(emissionWavelengths, channel);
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

private Double getEmissionWavelength(
  ArrayList<Double> emissionWavelengths, int channel)
{
  if (channel < emissionWavelengths.size()) {
    return emissionWavelengths.get(channel);
  }
  if (channel < textEmissionWavelengths.size()) {
    return textEmissionWavelengths.get(channel);
  }
  return null;
}

private void populateExcitationWavelength(
  MetadataStore store,
  ArrayList<Double> excitationWavelengths,
  int series,
  int channel)
{
  if (channel >= excitationWavelengths.size()) {
    return;
  }

  Length excitation = FormatTools.getExcitationWavelength(
    excitationWavelengths.get(channel));
  if (excitation != null) {
    store.setChannelExcitationWavelength(excitation, series, channel);
  }
}

private void populateBinning(
  MetadataStore store,
  ArrayList<String> binnings,
  int series,
  int channel)
{
  if (channel < binnings.size()) {
    store.setDetectorSettingsBinning(
      MetadataTools.getBinning(binnings.get(channel)), series, channel);
  }
}

private void populateGain(
  MetadataStore store,
  ArrayList<Double> gains,
  int series,
  int channel)
{
  if (channel < gains.size()) {
    store.setDetectorSettingsGain(gains.get(channel), series, channel);
  }
}

private void populateReadoutRate(
  MetadataStore store,
  ArrayList<Double> speeds,
  int series,
  int channel)
{
  if (channel < speeds.size()) {
    store.setDetectorSettingsReadOutRate(
      new Frequency(speeds.get(channel), UNITS.HERTZ), series, channel);
  }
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

private void populateObjectiveMetadata(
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
  if (immersion == null) {
    immersion = "Other";
  }
  store.setObjectiveImmersion(
    MetadataTools.getImmersion(immersion), 0, 0);

  String correction = handler.getCorrection();
  if (correction == null || correction.length() == 0) {
    correction = "Other";
  }
  store.setObjectiveCorrection(
    MetadataTools.getCorrection(correction), 0, 0);
}