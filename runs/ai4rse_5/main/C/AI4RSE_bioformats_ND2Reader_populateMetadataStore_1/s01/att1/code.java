private void populateMetadataStore(ND2Handler handler) throws FormatException {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  ArrayList<String> channelNames = initializeImageMetadata(store, handler);
  initializeChannelColors(handler, channelNames);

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

private ArrayList<String> initializeImageMetadata(
    MetadataStore store, ND2Handler handler)
{
  if (handler == null) {
    return new ArrayList<String>();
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

  return selectChannelNames(handler);
}

private String getPositionName(
    ArrayList<String> positionNames, int series, String defaultName)
{
  if (series >= positionNames.size()) {
    return defaultName;
  }

  String positionName = positionNames.get(series);
  return positionName == null || positionName.isEmpty()
    ? defaultName : positionName;
}

private ArrayList<String> selectChannelNames(ND2Handler handler) {
  ArrayList<String> channelNames = handler.getChannelNames();

  if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
    channelNames = backupHandler.getChannelNames();
  }
  if (channelNames.size() < getEffectiveSizeC() && textChannelNames != null) {
    channelNames = textChannelNames;
  }

  return channelNames;
}

private void initializeChannelColors(
    ND2Handler handler, ArrayList<String> channelNames)
{
  colors = new int[getEffectiveSizeC()];
  if (handler == null) {
    return;
  }

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel >= channelNames.size()) {
      continue;
    }

    Integer color = channelColors.get(channelNames.get(channel));
    colors[channel] = color == null ? 0 : color.intValue();
  }
}

private String populateInstrumentMetadata(MetadataStore store) {
  String instrumentID = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentID, 0);

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageInstrumentRef(instrumentID, series);
    populateRecordedChannelColors(store, series);
  }

  return instrumentID;
}

private void populateRecordedChannelColors(
    MetadataStore store, int series)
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
  Length size = trueSizeX > 0
    ? FormatTools.getPhysicalSizeX(trueSizeX)
    : FormatTools.getPhysicalSizeX(handlerSizeX);

  if (size != null) {
    store.setPixelsPhysicalSizeX(size, series);
  }
}

private void setPhysicalSizeY(
    MetadataStore store, int series,
    double handlerSizeX, double handlerSizeY)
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

private void populateExposureMetadata(ND2Handler handler) {
  for (Double time : exposureTime) {
    addGlobalMetaList("Exposure time (text)", time);
  }

  if (handler == null || handler.getExposureTimes().isEmpty()) {
    return;
  }

  ArrayList<Double> primaryExposureTimes = handler.getExposureTimes();
  addExposureMetadata("Exposure time (primary XML)", primaryExposureTimes);

  if (backupHandler != null) {
    addExposureMetadata(
      "Exposure time (secondary XML)", backupHandler.getExposureTimes());
  }

  exposureTime = selectExposureTimes(primaryExposureTimes);
}

private void addExposureMetadata(
    String key, ArrayList<Double> exposureTimes)
{
  for (Double time : exposureTimes) {
    addGlobalMetaList(key, time);
  }
}

private ArrayList<Double> selectExposureTimes(
    ArrayList<Double> primaryExposureTimes)
{
  ArrayList<Double> secondaryExposureTimes = backupHandler == null
    ? null : backupHandler.getExposureTimes();

  if (exposureTime.isEmpty() ||
      primaryExposureTimes.size() == 1 ||
      exposureTime.size() % getSizeC() != 0)
  {
    if (secondaryExposureTimes != null &&
        secondaryExposureTimes.size() > primaryExposureTimes.size())
    {
      return secondaryExposureTimes;
    }
    return primaryExposureTimes;
  }

  if (secondaryExposureTimes == null || secondaryExposureTimes.isEmpty()) {
    return primaryExposureTimes;
  }

  if (secondaryExposureTimes.size() == exposureTime.size()) {
    return secondaryExposureTimes;
  }

  return exposureTime;
}

private void populatePlaneMetadata(
    MetadataStore store, ND2Handler handler)
{
  initializeStagePositions(handler);

  int channelPlaneCount = split ? getSizeC() : 1;
  int zcPlanes = getImageCount() / (channelPlaneCount * getSizeT());

  for (int series = 0; series < getSeriesCount(); series++) {
    populatePlaneTiming(store, series, zcPlanes);
    populatePlanePositions(store, series, zcPlanes);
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
    setPlaneDeltaT(store, series, plane, coordinates, zcPlanes);
    setPlaneExposureTime(store, series, plane, coordinates[1]);
  }
}

private void setPlaneDeltaT(
    MetadataStore store, int series, int plane,
    int[] coordinates, int zcPlanes)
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
    int channel = split ? 0 : coordinates[1];
    timestampIndex = getIndex(coordinates[0], channel, 0);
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

private void populatePlanePositions(
    MetadataStore store, int series, int zcPlanes)
{
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    int positionIndex = coordinates[0] +
      (coordinates[2] * getSeriesCount() + series) * zcPlanes;

    positionIndex = setPlanePositionX(
      store, series, plane, positionIndex);
    setPlanePositionY(store, series, plane, positionIndex);
    setPlanePositionZ(store, series, plane, positionIndex);
  }
}

private int setPlanePositionX(
    MetadataStore store, int series, int plane, int index)
{
  if (posX == null) {
    return index;
  }

  if (index >= posX.size()) {
    index = series;
  }
  if (index < posX.size()) {
    Length position = posX.get(index);
    String key = "X position ";
    store.setPlanePositionX(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key + "for position", position);
  }

  return index;
}

private void setPlanePositionY(
    MetadataStore store, int series, int plane, int index)
{
  if (posY != null && index < posY.size()) {
    Length position = posY.get(index);
    String key = "Y position ";
    store.setPlanePositionY(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key + "for position", position);
  }
}

private void setPlanePositionZ(
    MetadataStore store, int series, int plane, int index)
{
  if (posZ != null && index < posZ.size()) {
    Length position = posZ.get(index);
    String key = "Z position for position, plane";
    store.setPlanePositionZ(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key, position);
  }
}

private void populateDetectorMetadata(
    MetadataStore store, ND2Handler handler,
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
        store, handler, detectorID, series, channel, channelNames,
        modalities, binnings, speeds, gains,
        excitationWavelengths, emissionWavelengths);
    }
  }

  populateTemperatureMetadata(store, temperatures);
  populateDetectorVoltage(store, handler);
}

private void populateChannelMetadata(
    MetadataStore store, ND2Handler handler, String detectorID,
    int series, int channel, ArrayList<String> channelNames,
    ArrayList<String> modalities, ArrayList<String> binnings,
    ArrayList<Double> speeds, ArrayList<Double> gains,
    ArrayList<Double> excitationWavelengths,
    ArrayList<Double> emissionWavelengths)
{
  Double pinholeSize = handler.getPinholeSize();
  if (pinholeSize != null) {
    store.setChannelPinholeSize(
      new Length(pinholeSize, UNITS.MICROMETER), series, channel);
  }

  setChannelName(store, series, channel, channelNames);
  setChannelModality(store, series, channel, modalities);
  setChannelEmission(
    store, series, channel, emissionWavelengths);
  setChannelExcitation(
    store, series, channel, excitationWavelengths);
  setDetectorSettings(
    store, detectorID, series, channel, binnings, speeds, gains);
}

private void setChannelName(
    MetadataStore store, int series, int channel,
    ArrayList<String> channelNames)
{
  if (channel < channelNames.size()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
  else if (channelNames.size() >= getEffectiveSizeC()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }
}

private void setChannelModality(
    MetadataStore store, int series, int channel,
    ArrayList<String> modalities)
{
  if (channel < modalities.size()) {
    store.setChannelAcquisitionMode(
      MetadataTools.getAcquisitionMode(modalities.get(channel)),
      series, channel);
  }
}

private void setChannelEmission(
    MetadataStore store, int series, int channel,
    ArrayList<Double> emissionWavelengths)
{
  boolean hasXmlValue = channel < emissionWavelengths.size();
  boolean hasTextValue =
    textEmissionWavelengths != null &&
    channel < textEmissionWavelengths.size();

  if (hasXmlValue || hasTextValue) {
    Double value = hasXmlValue
      ? emissionWavelengths.get(channel)
      : textEmissionWavelengths.get(channel);
    Length emission = FormatTools.getEmissionWavelength(value);
    if (emission != null) {
      store.setChannelEmissionWavelength(emission, series, channel);
    }
  }
  else if (!emissionWavelengths.isEmpty() ||
           (textEmissionWavelengths != null &&
            !textEmissionWavelengths.isEmpty()))
  {
    store.setChannelColor(
      new Color(255, 255, 255, 255), series, channel);
  }
}

private void setChannelExcitation(
    MetadataStore store, int series, int channel,
    ArrayList<Double> excitationWavelengths)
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
    MetadataStore store, String detectorID, int series, int channel,
    ArrayList<String> binnings, ArrayList<Double> speeds,
    ArrayList<Double> gains)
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

private void populateTemperatureMetadata(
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
  if (correction == null || correction.isEmpty()) {
    correction = "Other";
  }
  store.setObjectiveCorrection(
    MetadataTools.getCorrection(correction), 0, 0);
}