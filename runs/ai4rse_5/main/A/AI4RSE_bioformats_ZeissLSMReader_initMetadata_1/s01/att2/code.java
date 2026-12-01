protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  reopenSeriesStream(series);

  CoreMetadata ms = initializeCoreMetadata(series, ifds, ifd);
  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);

  linkImageAndInstrument(store, series, getEffectiveSeries(series));

  LOGGER.info("Reading LSM metadata for series #{}", series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    readDimensionsAndDataType(ras, ms);

    boolean fullMetadata = isFullMetadata();
    if (fullMetadata) {
      readSpatialMetadata(ras);
    }
    else {
      ras.seek(88);
    }

    readScanType(ras, ms);
    normalizeDimensions(ms, ifds.size());

    MetadataOffsets offsets = fullMetadata
      ? readMetadataOffsets(ras, series, store)
      : skipMetadataOffsets(ras);

    configureChannels(ms);
    readModuloDimensions(ras, ms);
    initializeChannelIds(store, series);

    if (fullMetadata) {
      readReferencedMetadata(ras, offsets, store, series);
    }

    imageNames.add(imageName);

    if (fullMetadata) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    ras.close();
  }
}

private void reopenSeriesStream(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private CoreMetadata initializeCoreMetadata(
  int series, IFDList ifds, IFD ifd)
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
  return ms;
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

private void linkImageAndInstrument(
  MetadataStore store, int series, int instrument)
{
  store.setImageID(MetadataTools.createLSID("Image", series), series);

  String instrumentID =
    MetadataTools.createLSID("Instrument", instrument);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readDimensionsAndDataType(
  RandomAccessInputStream ras, CoreMetadata ms)
  throws IOException
{
  ras.seek(16);
  ms.sizeZ = ras.readInt();
  ras.skipBytes(4);
  ms.sizeT = ras.readInt();

  addSeriesMeta("DataType", getDataTypeDescription(ras.readInt()));
}

private String getDataTypeDescription(int dataType) {
  switch (dataType) {
    case 0:
      return "varying data types";
    case 2:
      return "12 bit unsigned integer";
    case 5:
      return "32 bit float";
    default:
      return "8 bit unsigned integer";
  }
}

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void readSpatialMetadata(RandomAccessInputStream ras)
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

  pixelSizeX = readMicrons(ras);
  pixelSizeY = readMicrons(ras);
  pixelSizeZ = readMicrons(ras);

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = readMicrons(ras);
  originY = readMicrons(ras);
  originZ = readMicrons(ras);

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double readMicrons(RandomAccessInputStream stream)
  throws IOException
{
  return stream.readDouble() * 1000000;
}

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata ms)
  throws IOException
{
  ScanTypeInfo scanType = getScanTypeInfo(ras.readShort());
  addSeriesMeta("ScanType", scanType.description);
  ms.dimensionOrder = scanType.dimensionOrder;
}

private ScanTypeInfo getScanTypeInfo(int scanType) {
  switch (scanType) {
    case 1:
      return new ScanTypeInfo("z scan (x-z plane)", "XYZCT");
    case 2:
      return new ScanTypeInfo("line scan", "XYZCT");
    case 3:
      return new ScanTypeInfo("time series x-y", "XYTCZ");
    case 4:
      return new ScanTypeInfo("time series x-z", "XYZTC");
    case 5:
      return new ScanTypeInfo("time series 'Mean of ROIs'", "XYTCZ");
    case 6:
      return new ScanTypeInfo("time series x-y-z", "XYZTC");
    case 7:
      return new ScanTypeInfo("spline scan", "XYCTZ");
    case 8:
      return new ScanTypeInfo("spline scan x-z", "XYCZT");
    case 9:
      return new ScanTypeInfo(
        "time series spline plane x-z", "XYTCZ");
    case 10:
      return new ScanTypeInfo("point mode", "XYZCT");
    case 0:
    default:
      return new ScanTypeInfo("x-y-z scan", "XYZCT");
  }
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
    ms.dimensionOrder =
      ms.dimensionOrder.replace("C", "").replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  ms.imageCount = effectiveSizeC == 0
    ? ms.sizeZ * ms.sizeT
    : ms.sizeZ * ms.sizeT * effectiveSizeC;

  reconcileImageCount(ms, ifdCount);

  if (ms.sizeZ == 0) {
    ms.sizeZ = ms.imageCount;
  }
  if (ms.sizeT == 0) {
    ms.sizeT = ms.imageCount / ms.sizeZ;
  }

  channelColor = new Color[ms.sizeC];
}

private void reconcileImageCount(CoreMetadata ms, int ifdCount) {
  if (ms.imageCount == ifdCount) {
    return;
  }

  int diff = ms.imageCount - ifdCount;
  ms.imageCount = ifdCount;

  if (ms.sizeZ != 0 && diff % ms.sizeZ == 0) {
    ms.sizeT -= diff / ms.sizeZ;
  }
  else if (ms.sizeT != 0 && diff % ms.sizeT == 0) {
    ms.sizeZ -= diff / ms.sizeT;
  }
  else if (ms.sizeZ > 1) {
    ms.sizeZ = ifdCount;
    ms.sizeT = 1;
  }
  else if (ms.sizeT > 1) {
    ms.sizeT = ifdCount;
    ms.sizeZ = 1;
  }
}

private MetadataOffsets readMetadataOffsets(
  RandomAccessInputStream ras, int series, MetadataStore store)
  throws FormatException, IOException
{
  MetadataOffsets offsets = new MetadataOffsets();

  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSeriesMeta("DataType2", getSecondaryDataTypeDescription(ras.readInt()));

  long[] overlayOffsets = new long[9];
  String[] overlayKeys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  for (int i = 0; i < 3; i++) {
    overlayOffsets[i] = ras.readInt();
  }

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

  for (int i = 5; i < overlayOffsets.length; i++) {
    overlayOffsets[i] = ras.readInt();
  }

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

private String getSecondaryDataTypeDescription(int dataType) {
  switch (dataType) {
    case 1:
      return "calculated data";
    case 2:
      return "animation";
    default:
      return "original scan data";
  }
}

private MetadataOffsets skipMetadataOffsets(
  RandomAccessInputStream ras) throws IOException
{
  ras.skipBytes(182);
  return new MetadataOffsets();
}

private void configureChannels(CoreMetadata ms) {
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
  RandomAccessInputStream ras, CoreMetadata ms)
  throws IOException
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
  RandomAccessInputStream ras, MetadataOffsets offsets,
  MetadataStore store, int series)
  throws FormatException, IOException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();
  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addDimensionMetadata();
  prepareCoordinates();

  readPositions(positionOffset);
  readTilePositions(tilePositionOffset);
  readApplicationTags(offsets.applicationTag);
  readChannelColorsAndNames(offsets.channelColors, series);
  readTimeStamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void addDimensionMetadata() {
  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void prepareCoordinates() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositions(long positionOffset) throws IOException {
  if (positionOffset == 0) {
    return;
  }

  in.seek(positionOffset);
  int positionCount = in.readInt();

  for (int i = 0; i < positionCount; i++) {
    double x = originX + readMicrons(in);
    double y = originY + readMicrons(in);
    double z = originZ + readMicrons(in);

    xCoordinates.add(x);
    yCoordinates.add(y);
    zCoordinates.add(z);
    addPositionMetadata(x, y, z);
  }
}

private void readTilePositions(long tilePositionOffset) throws IOException {
  if (tilePositionOffset == 0) {
    return;
  }

  in.seek(tilePositionOffset);
  int tileCount = in.readInt();

  for (int i = 0; i < tileCount; i++) {
    double x = mergeCoordinate(xCoordinates, i, originX + readMicrons(in));
    double y = mergeCoordinate(yCoordinates, i, originY + readMicrons(in));
    double z = mergeCoordinate(zCoordinates, i, originZ + readMicrons(in));
    addPositionMetadata(x, y, z);
  }
}

private double mergeCoordinate(
  List<Double> coordinates, int index, double value)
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

private void addPositionMetadata(double x, double y, double z) {
  addGlobalMetaList("X position for position", x);
  addGlobalMetaList("Y position for position", y);
  addGlobalMetaList("Z position for position", z);
}

private void readApplicationTags(long applicationTagOffset)
  throws IOException
{
  if (applicationTagOffset == 0) {
    return;
  }

  in.seek(applicationTagOffset);
  parseApplicationTags();
}

private void readChannelColorsAndNames(
  long channelColorsOffset, int series)
  throws IOException
{
  if (channelColorsOffset == 0) {
    return;
  }

  in.seek(channelColorsOffset + 12);
  int colorsOffset = in.readInt();
  int namesOffset = in.readInt();

  if (colorsOffset > 0) {
    readChannelColors(channelColorsOffset + colorsOffset);
  }
  if (namesOffset > 0) {
    readChannelNames(channelColorsOffset + namesOffset, series);
  }
}

private void readChannelColors(long colorsOffset) throws IOException {
  in.seek(colorsOffset);

  int series = getSeries();
  lut[series] = new byte[getSizeC() * 3][256];
  core.get(series).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (channel >= channelColor.length) {
      continue;
    }

    int packedColor = in.readInt();
    int red = packedColor & 0xff;
    int green = packedColor >> 8 & 0xff;
    int blue = packedColor >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      Color fallback = getFallbackChannelColor(channel);
      red = fallback.getRed();
      green = fallback.getGreen();
      blue = fallback.getBlue();
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(series, channel, red, green, blue);
  }
}

private Color getFallbackChannelColor(int channel) {
  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    return channelColor[channel - 1];
  }
  return new Color(255, 255, 255, 255);
}

private void populateChannelLut(
  int series, int channel, int red, int green, int blue)
{
  for (int value = 0; value < 256; value++) {
    lut[series][channel * 3][value] =
      (byte) ((red / 255.0) * value);
    lut[series][channel * 3 + 1][value] =
      (byte) ((green / 255.0) * value);
    lut[series][channel * 3 + 2][value] =
      (byte) ((blue / 255.0) * value);
  }
}

private void readChannelNames(long namesOffset, int series)
  throws IOException
{
  in.seek(namesOffset);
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
  return end == value.length() ? value : value.substring(0, end);
}

private void readTimeStamps(long timeStampOffset) throws IOException {
  if (timeStampOffset == 0) {
    return;
  }

  in.seek(timeStampOffset + 4);
  int stampCount = in.readInt();

  for (int i = 0; i < stampCount; i++) {
    double stamp = in.readDouble();
    addSeriesMetaList("TimeStamp", stamp);
    timestamps.add(stamp);
  }
}

private void readEvents(long eventListOffset) throws IOException {
  if (eventListOffset == 0) {
    return;
  }

  in.seek(eventListOffset + 4);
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
  int swappedEventCount = in.readInt();
  in.order(!in.isLittleEndian());

  eventCount = eventCount < 0
    ? swappedEventCount
    : (int) Math.min(eventCount, swappedEventCount);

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
    "Event Description", in.readString(descriptionLength));

  in.seek(descriptionStart + size - 16);
  return in.getFilePointer() >= 0;
}

private void readScanInformation(
  long scanInformationOffset, MetadataStore store, int series)
  throws FormatException, IOException
{
  if (scanInformationOffset == 0) {
    return;
  }

  in.seek(scanInformationOffset);
  resetMetadataIndexes();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = filterAcquiredBlocks(blocks);

  validateBlockRelationships(blocks, nonAcquiredBlocks);
  populateBlocks(blocks, store, series);
  populateBlocks(nonAcquiredBlocks, store, series);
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

private List<SubBlock> filterAcquiredBlocks(List<SubBlock> blocks) {
  List<SubBlock> nonAcquiredBlocks = new ArrayList<SubBlock>();

  for (SubBlock block : new ArrayList<SubBlock>(blocks)) {
    block.addToHashtable();
    if (!block.acquire) {
      nonAcquiredBlocks.add(block);
      blocks.remove(block);
    }
  }

  return nonAcquiredBlocks;
}

private void validateBlockRelationships(
  List<SubBlock> blocks, List<SubBlock> nonAcquiredBlocks)
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);

    if (block instanceof IlluminationChannel) {
      validateIlluminationChannel(blocks, i);
    }
    else if (block instanceof DetectionChannel) {
      validateDetectionChannel(blocks, nonAcquiredBlocks, i);
    }
  }
}

private void validateIlluminationChannel(
  List<SubBlock> blocks, int index)
{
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
  List<SubBlock> blocks, List<SubBlock> nonAcquiredBlocks, int index)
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
    nonAcquiredBlocks.add(block);
  }
}

private void populateBlocks(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire || blocks != null) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateFinalMetadata(MetadataStore store, int series) {
  populateExperimenter(store);
  populatePhysicalPixelSizes(store, series);
  populateChannelMetadata(store, series);
  populatePlaneMetadata(store, series);
}

private void populateExperimenter(MetadataStore store) {
  if (userName == null) {
    return;
  }

  String experimenterID =
    MetadataTools.createLSID("Experimenter", 0);
  store.setExperimenterID(experimenterID, 0);
  store.setExperimenterUserName(userName, 0);
}

private void populatePhysicalPixelSizes(
  MetadataStore store, int series)
{
  Length pixelWidth = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length pixelHeight = FormatTools.getPhysicalSizeY(pixelSizeY);
  Length pixelDepth = FormatTools.getPhysicalSizeZ(pixelSizeZ);

  if (pixelWidth != null) {
    store.setPixelsPhysicalSizeX(pixelWidth, series);
  }
  if (pixelHeight != null) {
    store.setPixelsPhysicalSizeY(pixelHeight, series);
  }
  if (pixelDepth != null) {
    store.setPixelsPhysicalSizeZ(pixelDepth, series);
  }
}

private void populateChannelMetadata(
  MetadataStore store, int series)
{
  for (int channel = 0; channel < getSizeC(); channel++) {
    store.setChannelColor(channelColor[channel], series, channel);

    if (channelNames[series] != null) {
      store.setChannelName(
        channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(
  MetadataStore store, int series)
{
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp = getFirstTimestamp(stampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTime(store, series, plane, zct[2], stampIndex, firstStamp);
    populatePlanePosition(store, series, plane);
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

private void populatePlaneTime(
  MetadataStore store, int series, int plane, int timepoint,
  int stampIndex, double firstStamp)
{
  int timestampIndex = stampIndex + timepoint;
  if (getSizeT() > 1 && timestampIndex < timestamps.size()) {
    double delta = timestamps.get(timestampIndex) - firstStamp;
    store.setPlaneDeltaT(
      new Time(delta, UNITS.SECOND), series, plane);
  }
}

private void populatePlanePosition(
  MetadataStore store, int series, int plane)
{
  if (xCoordinates.size() <= series) {
    return;
  }

  setPlanePositionX(store, xCoordinates.get(series), series, plane);
  setPlanePositionY(store, yCoordinates.get(series), series, plane);
  setPlanePositionZ(store, zCoordinates.get(series), series, plane);
}

private void setPlanePositionX(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(position, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(position, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length position = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(position, series, plane);
}

private static final class ScanTypeInfo {
  private final String description;
  private final String dimensionOrder;

  private ScanTypeInfo(String description, String dimensionOrder) {
    this.description = description;
    this.dimensionOrder = dimensionOrder;
  }
}

private static final class MetadataOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}