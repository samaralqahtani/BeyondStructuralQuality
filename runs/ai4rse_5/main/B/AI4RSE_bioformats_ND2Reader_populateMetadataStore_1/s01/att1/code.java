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

  linkInstrumentAndSetChannelColors(store, instrumentID);
  populatePhysicalDimensions(store, handler);
  populatePlaneMetadata(store, handler);

  if (handler == null) {
    setSeries(0);
    return;
  }

  populateInstrumentMetadata(store, handler, channelNames);
  populateObjectiveMetadata(store, handler);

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
  return positionName.isEmpty() ? defaultName : positionName;
}

private ArrayList<String> initializeChannelColors(ND2Handler handler) {
  colors = new int[getEffectiveSizeC()];

  if (handler == null) {
    return null;
  }

  ArrayList<String> channelNames = handler.getChannelNames();
  if (channelNames.size() < getEffectiveSizeC() && backupHandler != null) {
    channelNames = backupHandler.getChannelNames();
  }
  if (channelNames.size() < getEffectiveSizeC()) {
    channelNames = textChannelNames;
  }

  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < channelNames.size()) {
      Integer color = channelColors.get(channelNames.get(channel));
      colors[channel] = color == null ? 0 : color;
    }
  }

  return channelNames;
}

private void linkInstrumentAndSetChannelColors(
  MetadataStore store, String instrumentID)
{
  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageInstrumentRef(instrumentID, series);

    for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
      Color color = createChannelColor(colors[channel]);
      if (color != null) {
        store.setChannelColor(color, series, channel);
      }
    }
  }
}

private Color createChannelColor(int encodedColor) {
  int red = encodedColor & 0xff;
  int green = (encodedColor & 0xff00) >> 8;
  int blue = (encodedColor & 0xff0000) >> 16;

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

private void populatePlaneMetadata(
  MetadataStore store, ND2Handler handler)
{
  selectExposureTimes(handler);

  int channelPlanes = split ? getSizeC() : 1;
  int zcPlanes = getImageCount() / (channelPlanes * getSizeT());

  for (int series = 0; series < getSeriesCount(); series++) {
    populatePlaneTiming(store, series, zcPlanes);
    initializeStagePositions(handler);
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

  ArrayList<Double> primaryExposureTimes = handler.getExposureTimes();
  for (Double time : primaryExposureTimes) {
    addGlobalMetaList("Exposure time (primary XML)", time);
  }

  ArrayList<Double> secondaryExposureTimes = null;
  if (backupHandler != null) {
    secondaryExposureTimes = backupHandler.getExposureTimes();
    for (Double time : secondaryExposureTimes) {
      addGlobalMetaList("Exposure time (secondary XML)", time);
    }
  }

  if (exposureTime.isEmpty() ||
      primaryExposureTimes.size() == 1 ||
      exposureTime.size() % getSizeC() != 0)
  {
    exposureTime = primaryExposureTimes;
    if (secondaryExposureTimes != null &&
        secondaryExposureTimes.size() > exposureTime.size())
    {
      exposureTime = secondaryExposureTimes;
    }
  }
  else if (secondaryExposureTimes == null || secondaryExposureTimes.isEmpty()) {
    exposureTime = primaryExposureTimes;
  }
  else if (secondaryExposureTimes.size() == exposureTime.size()) {
    exposureTime = secondaryExposureTimes;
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
  MetadataStore store,
  int series,
  int plane,
  int[] coordinates,
  int zcPlanes)
{
  int stampIndex = coordinates[0];

  if (!split || getSeriesCount() == 1) {
    int channel = split ? 0 : coordinates[1];
    stampIndex = getIndex(coordinates[0], channel, 0);
  }

  stampIndex +=
    (coordinates[2] * getSeriesCount() + series) * zcPlanes;

  if (tsT.size() == getImageCount()) {
    stampIndex = plane;
  }
  else if (tsT.size() == getSizeZ()) {
    stampIndex = coordinates[0];
  }
  else if (tsT.size() == getSizeZ() * getSizeT()) {
    stampIndex = plane / getEffectiveSizeC();
  }

  if (stampIndex < tsT.size()) {
    store.setPlaneDeltaT(
      new Time(tsT.get(stampIndex), UNITS.SECOND), series, plane);
  }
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

private void populateStagePositions(
  MetadataStore store, int series, int zcPlanes)
{
  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] coordinates = getZCTCoords(plane);
    int positionIndex = coordinates[0] +
      (coordinates[2] * getSeriesCount() + series) * zcPlanes;

    positionIndex =
      setPlanePositionX(store, series, plane, positionIndex);
    setPlanePositionY(store, series, plane, positionIndex);
    setPlanePositionZ(store, series, plane, positionIndex);
  }
}

private int setPlanePositionX(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posX == null) {
    return positionIndex;
  }

  if (positionIndex >= posX.size()) {
    positionIndex = series;
  }

  if (positionIndex < posX.size()) {
    String key = "X position ";
    Length position = posX.get(positionIndex);
    store.setPlanePositionX(position, series, plane);
    addSeriesMetaList(key, position);
    addGlobalMetaList(key + "for position", position);
  }

  return positionIndex;
}

private void setPlanePositionY(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posY == null || positionIndex >= posY.size()) {
    return;
  }

  String key = "Y position ";
  Length position = posY.get(positionIndex);
  store.setPlanePositionY(position, series, plane);
  addSeriesMetaList(key, position);
  addGlobalMetaList(key + "for position", position);
}

private void setPlanePositionZ(
  MetadataStore store, int series, int plane, int positionIndex)
{
  if (posZ == null || positionIndex >= posZ.size()) {
    return;
  }

  String key = "Z position for position, plane";
  Length position = posZ.get(positionIndex);
  store.setPlanePositionZ(position, series, plane);
  addSeriesMetaList(key, position);
  addGlobalMetaList(key, position);
}

private void populateInstrumentMetadata(
  MetadataStore store,
  ND2Handler handler,
  ArrayList<String> channelNames)
{
  String detectorID = MetadataTools.createLSID("Detector", 0, 0);
  store.setDetectorID(detectorID, 0, 0);
  store.setDetectorModel(handler.getCameraModel(), 0, 0);
  store.setDetectorType(MetadataTools.getDetectorType("Other"), 0, 0);

  ArrayList<Double> emissionWavelengths =
    getEmissionWavelengths(handler);
  ArrayList<Double> excitationWavelengths =
    getExcitationWavelengths(handler);

  populateChannelMetadata(
    store,
    handler,
    detectorID,
    channelNames,
    handler.getModalities(),
    handler.getBinnings(),
    handler.getSpeeds(),
    handler.getGains(),
    excitationWavelengths,
    emissionWavelengths);

  populateTemperatures(store, handler.getTemperatures());
  populateDetectorVoltage(store, handler);
}

private ArrayList<Double> getEmissionWavelengths(ND2Handler handler) {
  ArrayList<Double> wavelengths = handler.getEmissionWavelengths();
  if (wavelengths.isEmpty() && backupHandler != null) {
    return backupHandler.getEmissionWavelengths();
  }
  return wavelengths;
}

private ArrayList<Double> getExcitationWavelengths(ND2Handler handler) {
  ArrayList<Double> wavelengths = handler.getExcitationWavelengths();
  if (wavelengths.isEmpty() && backupHandler != null) {
    return backupHandler.getExcitationWavelengths();
  }
  return wavelengths;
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
  ArrayList<Double> emissionWavelengths)
{
  Double pinholeSize = handler.getPinholeSize();

  for (int series = 0; series < getSeriesCount(); series++) {
    for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
      populateChannel(
        store,
        detectorID,
        series,
        channel,
        pinholeSize,
        channelNames,
        modalities,
        binnings,
        speeds,
        gains,
        excitationWavelengths,
        emissionWavelengths);
    }
  }
}

private void populateChannel(
  MetadataStore store,
  String detectorID,
  int series,
  int channel,
  Double pinholeSize,
  ArrayList<String> channelNames,
  ArrayList<String> modalities,
  ArrayList<String> binnings,
  ArrayList<Double> speeds,
  ArrayList<Double> gains,
  ArrayList<Double> excitationWavelengths,
  ArrayList<Double> emissionWavelengths)
{
  if (pinholeSize != null) {
    store.setChannelPinholeSize(
      new Length(pinholeSize, UNITS.MICROMETER), series, channel);
  }

  if (channel < channelNames.size()) {
    store.setChannelName(channelNames.get(channel), series, channel);
  }

  if (channel < modalities.size()) {
    store.setChannelAcquisitionMode(
      MetadataTools.getAcquisitionMode(modalities.get(channel)),
      series,
      channel);
  }

  setChannelEmissionWavelength(
    store, series, channel, emissionWavelengths);
  setChannelExcitationWavelength(
    store, series, channel, excitationWavelengths);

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

private void setChannelEmissionWavelength(
  MetadataStore store,
  int series,
  int channel,
  ArrayList<Double> emissionWavelengths)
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
  }
  else if (!emissionWavelengths.isEmpty() ||
           !textEmissionWavelengths.isEmpty())
  {
    store.setChannelColor(
      new Color(255, 255, 255, 255), series, channel);
  }
}

private void setChannelExcitationWavelength(
  MetadataStore store,
  int series,
  int channel,
  ArrayList<Double> excitationWavelengths)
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
      store.setObjectiveSettingsRefractiveIndex(refractiveIndex, series);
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