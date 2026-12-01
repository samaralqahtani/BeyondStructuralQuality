private void populateMetadataStore(ND2Handler handler) throws FormatException
{
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateImageNames(store, handler);
  ArrayList<String> channelNames = initializeChannelColors(handler);

  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  String instrumentID = populateInstrumentMetadata(store);
  populatePhysicalDimensions(store, handler);
  populateExposureMetadata(handler);
  populatePlaneMetadata(store, handler);

  if (handler == null) {
    setSeries(0);
    return;
  }

  populateDetectorMetadata(store, handler, channelNames);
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
    String defaultSuffix = String.format(
      "(series %0" + nameWidth + "d)", series + 1);
    String positionName = getNonEmptyValue(positionNames, series);
    String suffix = positionName == null ? defaultSuffix : positionName;
    store.setImageName((filename + " " + suffix).trim(), series);
  }
}

private String getNonEmptyValue(ArrayList<String> values, int index)
{
  if (values == null || index >= values.size()) {
    return null;
  }

  String value = values.get(index);
  return value == null || value.isEmpty() ? null : value;
}

private ArrayList<String> initializeChannelColors(ND2Handler handler)
{
  int channelCount = getEffectiveSizeC();
  colors = new int[channelCount];

  if (handler == null) {
    return null;
  }

  ArrayList<String> channelNames = handler.getChannelNames();
  if (channelNames.size() < channelCount && backupHandler != null) {
    channelNames = backupHandler.getChannelNames();
  }
  if (channelNames.size() < channelCount) {
    channelNames = textChannelNames;
  }

  for (int channel = 0; channel < channelCount; channel++) {
    if (channel < channelNames.size()) {
      Integer color = channelColors.get(channelNames.get(channel));
      colors[channel] = color == null ? 0 : color.intValue();
    }
  }

  return channelNames;
}

private String populateInstrumentMetadata(MetadataStore store)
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
    int color = colors[channel];
    int red = color & 0xff;
    int green = (color & 0xff00) >> 8;
    int blue = (color & 0xff0000) >> 16;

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

  double handlerSizeX = handler.getPixelSizeX();
  double handlerSizeY = handler.getPixelSizeY();
  double handlerSizeZ = handler.getPixelSizeZ();

  for (int series = 0; series < getSeriesCount(); series++) {
    setPhysicalSizeX(store, series, handlerSizeX);
    setPhysicalSizeY(store, series, handlerSizeX, handlerSizeY);
    setPhysicalSizeZ(store, series, handlerSizeZ);
  }
}

private void setPhysicalSizeX(
  MetadataStore store, int series, double handlerSizeX)
{
  Length size = FormatTools.getPhysicalSizeX(
    trueSizeX > 0 ? trueSizeX : handlerSizeX);
  if (size != null) {
    store.setPixelsPhysicalSizeX(size, series);
  }
}

private void setPhysicalSizeY(
  MetadataStore store, int series, double handlerSizeX, double handlerSizeY)
{
  Length size;
  if (trueSizeY > 0) {
    size = FormatTools.getPhysicalSizeY(trueSizeY);
  }
  else if (trueSizeX > 0) {
    size = FormatTools.getPhysicalSizeY(trueSizeX);
  }
  else {
    size = FormatTools.getPhysicalSizeY(handlerSizeY);
    if (size == null) {
      size = FormatTools.getPhysicalSizeY(handlerSizeX);
    }
  }

  if (size != null) {
    store.setPixelsPhysicalSizeY(size, series);
  }
}

private void setPhysicalSizeZ(
  MetadataStore store, int series, double handlerSizeZ)
{
  Length size = trueSizeZ != null && trueSizeZ > 0
    ? FormatTools.getPhysicalSizeZ(trueSizeZ)
    : FormatTools.getPhysicalSizeZ(handlerSizeZ);

  if (size != null) {
    store.setPixelsPhysicalSizeZ(size, series);
  }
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

  selectExposureTimes(primaryExposureTimes, secondaryExposureTimes);
}

private void addExposureMetadata(String key, ArrayList<Double> values)
{
  for (Double value : values) {
    addGlobalMetaList(key, value);
  }
}

private void selectExposureTimes(
  ArrayList<Double> primary, ArrayList<Double> secondary)
{
  boolean textTimesAreInvalid =
    exposureTime.isEmpty() ||
    primary.size() == 1 ||
    exposureTime.size() % getSizeC() != 0;

  if (textTimesAreInvalid) {
    exposureTime = primary;
    if (secondary != null && secondary.size() > exposureTime.size()) {
      exposureTime = secondary;
    }
  }
  else if (secondary == null || secondary.isEmpty()) {
    exposureTime = primary;
  }
  else if (secondary.size() == exposureTime.size()) {
    exposureTime = secondary;
  }
}

private void populatePlaneMetadata(
  MetadataStore store, ND2Handler handler)
{
  int zcPlanes =
    getImageCount() / ((split ? getSizeC() : 1) * getSizeT());

  initializeStagePositions(handler);

  for (int series = 0; series < getSeriesCount(); series++) {
    populatePlaneTiming(store, series, zcPlanes);
    populateStagePositions(store, series, zcPlanes);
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

  setSeries(series);
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    setPlaneDeltaT(store, series, plane, coordinates, zcPlanes);
    setPlaneExposureTime(store, series, plane, coordinates[1]);
  }
}

private void setPlaneDeltaT(
  MetadataStore store, int series, int plane, int[] coordinates, int zcPlanes)
{
  int timestampIndex = calculateTimestampIndex(
    series, plane, coordinates, zcPlanes);

  if (timestampIndex < tsT.size()) {
    store.setPlaneDeltaT(
      new Time(tsT.get(timestampIndex), UNITS.SECOND), series, plane);
  }
}

private int calculateTimestampIndex(
  int series, int plane, int[] coordinates, int zcPlanes)
{
  int timestampIndex = coordinates[0];

  if (!split || getSeriesCount() == 1) {
    timestampIndex = getIndex(
      coordinates[0], split ? 0 : coordinates[1], 0);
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

private void setPlaneExposureTime(
  MetadataStore store, int series, int plane, int channel)
{
  int index = series * getSizeC() + channel;

  if (exposureTime.size() >= getSizeC() &&
      exposureTime.size() < getSizeC() * getSeriesCount())
  {
    index = channel;
  }
  else if (exposureTime.size() == 1) {
    index = 0;
  }

  if (index < exposureTime.size() && exposureTime.get(index) != null) {
    store.setPlaneExposureTime(
      new Time(exposureTime.get(index), UNITS.SECOND), series, plane);
  }
}

private void populateStagePositions(
  MetadataStore store, int series, int zcPlanes)
{
  String positionSuffix = "for position";

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    int positionIndex = coordinates[0] +
      (coordinates[2] * getSeriesCount() + series) * zcPlanes;

    if (posX != null) {
      if (positionIndex >= posX.size()) {
        positionIndex = series;
      }
      if (positionIndex < posX.size()) {
        String key = "X position ";
        store.setPlanePositionX(posX.get(positionIndex), series, plane);
        addSeriesMetaList(key, posX.get(positionIndex));
        addGlobalMetaList(key + positionSuffix, posX.get(positionIndex));
      }
    }

    if (posY != null && positionIndex < posY.size()) {
      String key = "Y position ";
      store.setPlanePositionY(posY.get(positionIndex), series, plane);
      addSeriesMetaList(key, posY.get(positionIndex));
      addGlobalMetaList(key + positionSuffix, posY.get(positionIndex));
    }

    if (posZ != null && positionIndex < posZ.size()) {
      String key = "Z position " + positionSuffix + ", plane";
      store.setPlanePositionZ(posZ.get(positionIndex), series, plane);
      addSeriesMetaList(key, posZ.get(positionIndex));
      addGlobalMetaList(key, posZ.get(positionIndex));
    }
  }
}

private void populateDetectorMetadata(
  MetadataStore store,
  ND2Handler handler,
  ArrayList<String> channelNames)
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
        store, handler, detectorID, channelNames, modalities, binnings,
        speeds, gains, excitationWavelengths, emissionWavelengths,
        series, channel);
    }
  }

  populateTemperatures(store, temperatures);
  populateDetectorVoltage(store, handler);
}

private void populateChannelMetadata(
  MetadataStore store,
  ND2Handler handler,
  String detectorID,
  ArrayList<String> channelNames,
  ArrayList<String> modalities,
  ArrayList<String> binnings,
  ArrayList<Double> speeds,
  ArrayList<Double> gains,
  ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths,
  int series,
  int channel)
{
  Double pinholeSize = handler.getPinholeSize();
  if (pinholeSize != null) {
    store.setChannelPinholeSize(
      new Length(pinholeSize, UNITS.MICROMETER), series, channel);
  }

  setChannelName(store, channelNames, series, channel);
  setChannelModality(store, modalities, series, channel);
  setEmissionWavelength(
    store, emissionWavelengths, series, channel);
  setExcitationWavelength(
    store, excitationWavelengths, series, channel);
  setDetectorSettings(
    store, binnings, speeds, gains, detectorID, series, channel);
}

private void setChannelName(
  MetadataStore store,
  ArrayList<String> channelNames,
  int series,
  int channel)
{
  if (channel < channelNames.size()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
  else if (channelNames.size() >= getEffectiveSizeC()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
}

private void setChannelModality(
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

private void setEmissionWavelength(
  MetadataStore store,
  ArrayList<Double> emissionWavelengths,
  int series,
  int channel)
{
  if (channel < emissionWavelengths.size() ||
      channel < textEmissionWavelengths.size())
  {
    Double value = channel < emissionWavelengths.size()
      ? emissionWavelengths.get(channel)
      : textEmissionWavelengths.get(channel);
    Length emission = FormatTools.getEmissionWavelength(value);

    if (emission != null) {
      store.setChannelEmissionWavelength(emission, series, channel);
    }
  }
  else if (!emissionWavelengths.isEmpty() ||
           !textEmissionWavelengths.isEmpty())
  {
    store.setChannelColor(
      new Color(255, 255, 255, 255), series, channel);
  }
}

private void setExcitationWavelength(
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

private void populateObjectiveMetadata(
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
  if (correction == null || correction.isEmpty()) {
    correction = "Other";
  }
  store.setObjectiveCorrection(
    MetadataTools.getCorrection(correction), 0, 0);

  String objectiveID = MetadataTools.createLSID("Objective", 0, 0);
  store.setObjectiveID(objectiveID, 0, 0);

  if (refractiveIndex == null) {
    refractiveIndex = handler.getRefractiveIndex();
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setObjectiveSettingsID(objectiveID, series);
    if (refractiveIndex != null) {
      store.setObjectiveSettingsRefractiveIndex(refractiveIndex, series);
    }
  }
}