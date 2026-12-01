protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  initializeTiffReader(series);
  initializeCoreMetadata(series, ifds, ifd);

  LOGGER.info("Reading LSM metadata for series #{}", series);

  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);
  linkImageAndInstrument(store, series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    readCzMetadata(ras, series, ifds, store);
    imageNames.add(imageName);
    populateFinalMetadata(store, series);
  }
  finally {
    ras.close();
  }
}

private void initializeTiffReader(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(int series, IFDList ifds, IFD ifd)
  throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  CoreMetadata ms = core.get(series);
  ms.sizeX = (int) ifd.getImageWidth();
  ms.sizeY = (int) ifd.getImageLength();
  ms.rgb = samples > 1 || photo == PhotoInterp.RGB;
  ms.interleaved = false;
  ms.sizeC = ms.rgb ? samples : 1;
  ms.pixelType = ifd.getPixelType();

  if (ms.pixelType == FormatTools.UINT32) {
    ms.pixelType = FormatTools.FLOAT;
  }

  ms.imageCount = ifds.size();
  ms.sizeZ = ms.imageCount;
  ms.sizeT = 1;
}

private String createImageName(int series) {
  String imageName = getLSMFileFromSeries(series);
  int extension = imageName.lastIndexOf('.');
  if (extension >= 0) {
    imageName = imageName.substring(0, extension);
  }

  int separator = imageName.lastIndexOf(File.separator);
  if (separator >= 0) {
    imageName = imageName.substring(separator + 1);
  }

  if (lsmFilenames.length != getSeriesCount()) {
    imageName += " #" + (getPosition(series) + 1);
  }
  return imageName;
}

private void linkImageAndInstrument(MetadataStore store, int series) {
  int instrument = getEffectiveSeries(series);
  String instrumentID = MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readCzMetadata(
  RandomAccessInputStream ras,
  int series,
  IFDList ifds,
  MetadataStore store) throws FormatException, IOException
{
  CoreMetadata ms = core.get(series);
  boolean fullMetadata =
    getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;

  ras.seek(16);
  ms.sizeZ = ras.readInt();
  ras.skipBytes(4);
  ms.sizeT = ras.readInt();
  addDataTypeMetadata(ras.readInt());

  if (fullMetadata) {
    readDimensionsAndPhysicalMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, ms);
  normalizeDimensions(ms, ifds.size());

  CzOffsets offsets = fullMetadata
    ? readExtendedHeader(ras, series, store)
    : skipExtendedHeader(ras);

  configureSplitPlanes(ms);
  readModuloDimensions(ras, ms);
  initializeChannelIds(store, series);

  if (fullMetadata) {
    readReferencedMetadata(ras, series, store, offsets);
  }
}

private void addDataTypeMetadata(int dataType) {
  switch (dataType) {
    case 2:
      addSeriesMeta("DataType", "12 bit unsigned integer");
      break;
    case 5:
      addSeriesMeta("DataType", "32 bit float");
      break;
    case 0:
      addSeriesMeta("DataType", "varying data types");
      break;
    default:
      addSeriesMeta("DataType", "8 bit unsigned integer");
  }
}

private void readDimensionsAndPhysicalMetadata(RandomAccessInputStream ras)
  throws IOException
{
  ras.seek(0);
  addSeriesMeta("MagicNumber ", ras.readInt());
  addSeriesMeta("StructureSize", ras.readInt());
  addSeriesMeta("DimensionX", ras.readInt());
  addSeriesMeta("DimensionY", ras.readInt());

  ras.seek(32);
  addSeriesMeta("ThumbnailX", ras.readInt());
  addSeriesMeta("ThumbnailY", ras.readInt());

  pixelSizeX = toMicrometers(ras.readDouble());
  pixelSizeY = toMicrometers(ras.readDouble());
  pixelSizeZ = toMicrometers(ras.readDouble());

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = toMicrometers(ras.readDouble());
  originY = toMicrometers(ras.readDouble());
  originZ = toMicrometers(ras.readDouble());

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double toMicrometers(double meters) {
  return meters * 1_000_000;
}

private void readScanType(RandomAccessInputStream ras, CoreMetadata ms)
  throws IOException
{
  int scanType = ras.readShort();
  String description;
  String order;

  switch (scanType) {
    case 1:
      description = "z scan (x-z plane)";
      order = "XYZCT";
      break;
    case 2:
      description = "line scan";
      order = "XYZCT";
      break;
    case 3:
      description = "time series x-y";
      order = "XYTCZ";
      break;
    case 4:
      description = "time series x-z";
      order = "XYZTC";
      break;
    case 5:
      description = "time series 'Mean of ROIs'";
      order = "XYTCZ";
      break;
    case 6:
      description = "time series x-y-z";
      order = "XYZTC";
      break;
    case 7:
      description = "spline scan";
      order = "XYCTZ";
      break;
    case 8:
      description = "spline scan x-z";
      order = "XYCZT";
      break;
    case 9:
      description = "time series spline plane x-z";
      order = "XYTCZ";
      break;
    case 10:
      description = "point mode";
      order = "XYZCT";
      break;
    case 0:
    default:
      description = "x-y-z scan";
      order = "XYZCT";
  }

  addSeriesMeta("ScanType", description);
  ms.dimensionOrder = order;
}

private void normalizeDimensions(CoreMetadata ms, int ifdCount) {
  ms.indexed = lut != null && lut[getSeries()] != null;
  if (ms.indexed) {
    ms.rgb = false;
  }
  if (ms.sizeC == 0) {
    ms.sizeC = 1;
  }

  if (ms.rgb) {
    ms.dimensionOrder = ms.dimensionOrder.replace("C", "");
    ms.dimensionOrder = ms.dimensionOrder.replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  ms.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    ms.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(ms, ifdCount);

  if (ms.sizeZ == 0) {
    ms.sizeZ = ms.imageCount;
  }
  if (ms.sizeT == 0) {
    ms.sizeT = ms.imageCount / ms.sizeZ;
  }
}

private void reconcileImageCount(CoreMetadata ms, int ifdCount) {
  if (ms.imageCount == ifdCount) {
    return;
  }

  int difference = ms.imageCount - ifdCount;
  ms.imageCount = ifdCount;

  if (difference % getSizeZ() == 0) {
    ms.sizeT -= difference / getSizeZ();
  }
  else if (difference % getSizeT() == 0) {
    ms.sizeZ -= difference / getSizeT();
  }
  else if (getSizeZ() > 1) {
    ms.sizeZ = ifdCount;
    ms.sizeT = 1;
  }
  else if (getSizeT() > 1) {
    ms.sizeT = ifdCount;
    ms.sizeZ = 1;
  }
}

private CzOffsets readExtendedHeader(
  RandomAccessInputStream ras,
  int series,
  MetadataStore store) throws IOException
{
  CzOffsets offsets = new CzOffsets();
  channelColor = new Color[getSizeC()];

  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSecondaryDataTypeMetadata(ras.readInt());

  long[] overlayOffsets = new long[9];
  String[] overlayKeys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  overlayOffsets[0] = ras.readInt();
  overlayOffsets[1] = ras.readInt();
  overlayOffsets[2] = ras.readInt();
  offsets.channelColors = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformation = ras.readInt();
  offsets.applicationTag = ras.readInt();
  offsets.timeStamp = ras.readInt();
  offsets.eventList = ras.readInt();
  overlayOffsets[3] = ras.readInt();
  overlayOffsets[4] = ras.readInt();

  ras.skipBytes(4);
  addSeriesMeta("DisplayAspectX", ras.readDouble());
  addSeriesMeta("DisplayAspectY", ras.readDouble());
  addSeriesMeta("DisplayAspectZ", ras.readDouble());
  addSeriesMeta("DisplayAspectTime", ras.readDouble());

  overlayOffsets[5] = ras.readInt();
  overlayOffsets[6] = ras.readInt();
  overlayOffsets[7] = ras.readInt();
  overlayOffsets[8] = ras.readInt();

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.NO_OVERLAYS) {
    for (int i = 0; i < overlayOffsets.length; i++) {
      parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
    }
  }

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);
  return offsets;
}

private CzOffsets skipExtendedHeader(RandomAccessInputStream ras)
  throws IOException
{
  channelColor = new Color[getSizeC()];
  ras.skipBytes(182);
  return new CzOffsets();
}

private void addSecondaryDataTypeMetadata(int type) {
  switch (type) {
    case 1:
      addSeriesMeta("DataType2", "calculated data");
      break;
    case 2:
      addSeriesMeta("DataType2", "animation");
      break;
    default:
      addSeriesMeta("DataType2", "original scan data");
  }
}

private void configureSplitPlanes(CoreMetadata ms) {
  if (getSizeC() <= 1) {
    return;
  }

  if (!splitPlanes) {
    splitPlanes = isRGB();
  }

  ms.rgb = false;
  if (splitPlanes) {
    ms.imageCount *= getSizeC();
  }
}

private void readModuloDimensions(
  RandomAccessInputStream ras,
  CoreMetadata ms) throws IOException
{
  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  if (rotations > 1) {
    ms.moduloZ.step = ms.sizeZ;
    ms.moduloZ.end = ms.sizeZ * (rotations - 1);
    ms.moduloZ.type = FormatTools.ROTATION;
    ms.sizeZ *= rotations;
  }

  if (illuminations > 1) {
    ms.moduloC.step = ms.sizeC;
    ms.moduloC.end = ms.sizeC * (illuminations - 1);
    ms.moduloC.type = FormatTools.ILLUMINATION;
    ms.moduloC.parentType = FormatTools.CHANNEL;
    ms.sizeC *= illuminations;
  }

  if (phases > 1) {
    ms.moduloT.step = ms.sizeT;
    ms.moduloT.end = ms.sizeT * (phases - 1);
    ms.moduloT.type = FormatTools.PHASE;
    ms.sizeT *= phases;
  }
}

private void initializeChannelIds(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    store.setChannelID(
      MetadataTools.createLSID("Channel", series, channel),
      series,
      channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras,
  int series,
  MetadataStore store,
  CzOffsets offsets) throws FormatException, IOException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();
  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);

  prepareCoordinateLists();
  readPositions(positionOffset, false);
  readPositions(tilePositionOffset, true);
  readApplicationTags(offsets.applicationTag);
  readChannelColorsAndNames(offsets.channelColors, series);
  readTimestamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void prepareCoordinateLists() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositions(long offset, boolean tilePositions)
  throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double x = originX + toMicrometers(in.readDouble());
    double y = originY + toMicrometers(in.readDouble());
    double z = originZ + toMicrometers(in.readDouble());

    if (tilePositions) {
      x = mergeCoordinate(xCoordinates, i, x);
      y = mergeCoordinate(yCoordinates, i, y);
      z = mergeCoordinate(zCoordinates, i, z);
    }
    else {
      xCoordinates.add(x);
      yCoordinates.add(y);
      zCoordinates.add(z);
    }

    addGlobalMetaList("X position for position", x);
    addGlobalMetaList("Y position for position", y);
    addGlobalMetaList("Z position for position", z);
  }
}

private double mergeCoordinate(
  List<Double> coordinates,
  int index,
  double value)
{
  if (coordinates.size() > index) {
    value += coordinates.get(index);
    coordinates.set(index, value);
  }
  else if (coordinates.size() == index) {
    coordinates.add(value);
  }
  return value;
}

private void readApplicationTags(long offset) throws IOException {
  if (offset != 0) {
    in.seek(offset);
    parseApplicationTags();
  }
}

private void readChannelColorsAndNames(long offset, int series)
  throws IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset + 12);
  int colorsOffset = in.readInt();
  int namesOffset = in.readInt();

  if (colorsOffset > 0) {
    readChannelColors(offset + colorsOffset);
  }
  if (namesOffset > 0) {
    readChannelNames(offset + namesOffset, series);
  }
}

private void readChannelColors(long offset) throws IOException {
  in.seek(offset);
  lut[getSeries()] = new byte[getSizeC() * 3][256];
  core.get(getSeries()).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    int color = in.readInt();
    int red = color & 0xff;
    int green = color >> 8 & 0xff;
    int blue = color >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      if (channel > 0 && isSIM) {
        Color previous = channelColor[channel - 1];
        red = previous.getRed();
        green = previous.getGreen();
        blue = previous.getBlue();
      }
      else {
        red = 255;
        green = 255;
        blue = 255;
      }
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateLookupTable(channel, red, green, blue);
  }
}

private void populateLookupTable(
  int channel,
  int red,
  int green,
  int blue)
{
  byte[][] seriesLut = lut[getSeries()];
  int base = channel * 3;

  for (int value = 0; value < 256; value++) {
    seriesLut[base][value] = scaleColor(red, value);
    seriesLut[base + 1][value] = scaleColor(green, value);
    seriesLut[base + 2][value] = scaleColor(blue, value);
  }
}

private byte scaleColor(int color, int value) {
  return (byte) ((color / 255.0) * value);
}

private void readChannelNames(long offset, int series) throws IOException {
  in.seek(offset);
  channelNames[series] = new String[getSizeC()];

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (in.getFilePointer() >= in.length() - 1) {
      break;
    }

    int length = in.readInt();
    String name = trimTrailingNulls(in.readString(length));

    if (name.length() <= 128) {
      addSeriesMetaList("ChannelName", name);
    }
    channelNames[series][channel] = name;
  }
}

private String trimTrailingNulls(String value) {
  int end = value.length();
  while (end > 0 && value.codePointAt(end - 1) == 0) {
    end--;
  }
  return value.substring(0, end);
}

private void readTimestamps(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int count = in.readInt();
  for (int i = 0; i < count; i++) {
    double stamp = in.readDouble();
    addSeriesMetaList("TimeStamp", stamp);
    timestamps.add(stamp);
  }
}

private void readEvents(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int eventCount = readValidatedEventCount();
  for (int i = 0; i < eventCount; i++) {
    if (in.getFilePointer() + 16 > in.length()) {
      break;
    }
    if (!readEvent()) {
      break;
    }
  }
}

private int readValidatedEventCount() throws IOException {
  int eventCount = in.readInt();
  in.seek(in.getFilePointer() - 4);

  in.order(!in.isLittleEndian());
  int reversedCount = in.readInt();
  in.order(!in.isLittleEndian());

  eventCount = eventCount < 0
    ? reversedCount
    : (int) Math.min(eventCount, reversedCount);

  return eventCount > 65535 ? 0 : eventCount;
}

private boolean readEvent() throws IOException {
  int size = in.readInt();
  double eventTime = in.readDouble();
  int eventType = in.readInt();

  addSeriesMetaList("Event Time", eventTime);
  addSeriesMetaList("Event Type", eventType);

  long descriptionStart = in.getFilePointer();
  int descriptionLength = Math.max(0, Math.min(size - 16, 65536));
  addSeriesMetaList(
    "Event Description",
    in.readString(descriptionLength));

  in.seek(descriptionStart + size - 16);
  return in.getFilePointer() >= 0;
}

private void readScanInformation(
  long offset,
  MetadataStore store,
  int series) throws FormatException, IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  resetMetadataIndexes();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = removeNonAcquiredBlocks(blocks);

  validateSubBlocks(blocks, nonAcquiredBlocks);
  populateSubBlocks(blocks, store, series);
  populateSubBlocks(nonAcquiredBlocks, store, series);
}

private void resetMetadataIndexes() {
  nextLaser = 0;
  nextDetector = 0;
  nextFilter = 0;
  nextDichroicChannel = 0;
  nextDichroic = 0;
  nextDetectChannel = 0;
  nextIllumChannel = 0;
}

private List<SubBlock> readSubBlocks() throws IOException {
  List<SubBlock> blocks = new ArrayList<SubBlock>();

  while (in.getFilePointer() >= 0 &&
    in.getFilePointer() < in.length() - 12)
  {
    int entry = in.readInt();
    int blockType = in.readInt();
    int dataSize = in.readInt();

    if (blockType == TYPE_SUBBLOCK) {
      SubBlock block = createSubBlock(entry);
      if (block != null) {
        blocks.add(block);
      }
    }
    else if (dataSize > 0 &&
      dataSize + in.getFilePointer() <= in.length())
    {
      in.skipBytes(dataSize);
    }
    else {
      break;
    }
  }
  return blocks;
}

private SubBlock createSubBlock(int entry) {
  switch (entry) {
    case SUBBLOCK_RECORDING:
      return new Recording();
    case SUBBLOCK_LASER:
      return new Laser();
    case SUBBLOCK_TRACK:
      return new Track();
    case SUBBLOCK_DETECTION_CHANNEL:
      return new DetectionChannel();
    case SUBBLOCK_ILLUMINATION_CHANNEL:
      return new IlluminationChannel();
    case SUBBLOCK_BEAM_SPLITTER:
      return new BeamSplitter();
    case SUBBLOCK_DATA_CHANNEL:
      return new DataChannel();
    case SUBBLOCK_TIMER:
      return new Timer();
    case SUBBLOCK_MARKER:
      return new Marker();
    default:
      return null;
  }
}

private List<SubBlock> removeNonAcquiredBlocks(List<SubBlock> blocks) {
  List<SubBlock> nonAcquired = new ArrayList<SubBlock>();

  for (SubBlock block : new ArrayList<SubBlock>(blocks)) {
    block.addToHashtable();
    if (!block.acquire) {
      nonAcquired.add(block);
      blocks.remove(block);
    }
  }
  return nonAcquired;
}

private void validateSubBlocks(
  List<SubBlock> blocks,
  List<SubBlock> nonAcquired)
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);

    if (block instanceof IlluminationChannel) {
      validateIlluminationChannel(blocks, i);
    }
    else if (block instanceof DetectionChannel) {
      validateDetectionChannel(blocks, nonAcquired, i);
    }
  }
}

private void validateIlluminationChannel(List<SubBlock> blocks, int index) {
  if (index >= blocks.size() - 1) {
    return;
  }

  SubBlock next = blocks.get(index + 1);
  if (!(next instanceof DataChannel) &&
    !(next instanceof IlluminationChannel))
  {
    ((IlluminationChannel) blocks.get(index)).wavelength = null;
  }
}

private void validateDetectionChannel(
  List<SubBlock> blocks,
  List<SubBlock> nonAcquired,
  int index)
{
  if (index == 0) {
    return;
  }

  SubBlock previous = blocks.get(index - 1);
  if (!(previous instanceof Track) &&
    !(previous instanceof DetectionChannel))
  {
    SubBlock block = blocks.get(index);
    block.acquire = false;
    nonAcquired.add(block);
  }
}

private void populateSubBlocks(
  List<SubBlock> blocks,
  MetadataStore store,
  int series) throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire || blocks != null) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateFinalMetadata(MetadataStore store, int series) {
  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  populateExperimenter(store);
  populatePhysicalPixelSizes(store, series);
  populateChannelMetadata(store, series);
  populatePlaneMetadata(store, series);
}

private void populateExperimenter(MetadataStore store) {
  if (userName == null) {
    return;
  }

  String experimenterID = MetadataTools.createLSID("Experimenter", 0);
  store.setExperimenterID(experimenterID, 0);
  store.setExperimenterUserName(userName, 0);
}

private void populatePhysicalPixelSizes(MetadataStore store, int series) {
  Length pixelX = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length pixelY = FormatTools.getPhysicalSizeY(pixelSizeY);
  Length pixelZ = FormatTools.getPhysicalSizeZ(pixelSizeZ);

  if (pixelX != null) {
    store.setPixelsPhysicalSizeX(pixelX, series);
  }
  if (pixelY != null) {
    store.setPixelsPhysicalSizeY(pixelY, series);
  }
  if (pixelZ != null) {
    store.setPixelsPhysicalSizeZ(pixelZ, series);
  }
}

private void populateChannelMetadata(MetadataStore store, int series) {
  for (int channel = 0; channel < getSizeC(); channel++) {
    store.setChannelColor(channelColor[channel], series, channel);

    if (channelNames[series] != null) {
      store.setChannelName(
        channelNames[series][channel],
        series,
        channel);
    }
  }
}

private void populatePlaneMetadata(MetadataStore store, int series) {
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp = getFirstTimestamp(stampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    setPlaneTimestamp(store, series, plane, stampIndex, firstStamp);
    setPlanePosition(store, series, plane);
  }
}

private int getTimestampStartIndex(int series) {
  int stampIndex = 0;
  for (int i = 0; i < series; i++) {
    stampIndex += core.get(i).sizeT;
  }
  return stampIndex;
}

private double getFirstTimestamp(int stampIndex) {
  if (stampIndex < timestamps.size()) {
    return timestamps.get(stampIndex);
  }
  return 0;
}

private void setPlaneTimestamp(
  MetadataStore store,
  int series,
  int plane,
  int stampIndex,
  double firstStamp)
{
  int[] zct = FormatTools.getZCTCoords(this, plane);
  int timestampIndex = stampIndex + zct[2];

  if (getSizeT() > 1 && timestampIndex < timestamps.size()) {
    double delta = timestamps.get(timestampIndex) - firstStamp;
    store.setPlaneDeltaT(
      new Time(delta, UNITS.SECOND),
      series,
      plane);
  }
}

private void setPlanePosition(
  MetadataStore store,
  int series,
  int plane)
{
  if (xCoordinates.size() <= series) {
    return;
  }

  setPlanePositionX(store, xCoordinates.get(series), series, plane);
  setPlanePositionY(store, yCoordinates.get(series), series, plane);
  setPlanePositionZ(store, zCoordinates.get(series), series, plane);
}

private void setPlanePositionX(
  MetadataStore store,
  Double coordinate,
  int series,
  int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(position, series, plane);
}

private void setPlanePositionY(
  MetadataStore store,
  Double coordinate,
  int series,
  int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(position, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store,
  Double coordinate,
  int series,
  int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(position, series, plane);
}

private static final class CzOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}