protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata ms = core.get(series);

  initializeInput(series);
  initializeCoreMetadata(ifd, ifds, ms);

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

    channelColor = new Color[getSizeC()];

    LsmOffsets offsets;
    if (fullMetadata) {
      offsets = readMetadataOffsets(ras, series, store);
    }
    else {
      ras.skipBytes(182);
      offsets = new LsmOffsets();
    }

    configureSplitPlanes(ms);
    readModuloDimensions(ras, ms);
    initializeChannelIds(store, series);

    if (fullMetadata) {
      readReferencedMetadata(ras, offsets, series, store);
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

private void initializeInput(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(IFD ifd, IFDList ifds, CoreMetadata ms)
  throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  ms.sizeX = (int) ifd.getImageWidth();
  ms.sizeY = (int) ifd.getImageLength();
  ms.rgb = samples > 1 || photo == PhotoInterp.RGB;
  ms.interleaved = false;
  ms.sizeC = isRGB() ? samples : 1;
  ms.pixelType = ifd.getPixelType();

  // A 32-bit integer type generally indicates a missing SampleFormat tag.
  if (ms.pixelType == FormatTools.UINT32) {
    ms.pixelType = FormatTools.FLOAT;
  }

  ms.imageCount = ifds.size();
  ms.sizeZ = getImageCount();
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
  String instrumentID =
    MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readDimensionsAndDataType(
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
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

private double readMicrons(RandomAccessInputStream stream) throws IOException {
  return stream.readDouble() * 1000000;
}

private void readScanType(RandomAccessInputStream ras, CoreMetadata ms)
  throws IOException
{
  ScanType scanType = getScanType(ras.readShort());
  addSeriesMeta("ScanType", scanType.description);
  ms.dimensionOrder = scanType.dimensionOrder;
}

private ScanType getScanType(int value) {
  switch (value) {
    case 1:
      return new ScanType("z scan (x-z plane)", "XYZCT");
    case 2:
      return new ScanType("line scan", "XYZCT");
    case 3:
      return new ScanType("time series x-y", "XYTCZ");
    case 4:
      return new ScanType("time series x-z", "XYZTC");
    case 5:
      return new ScanType("time series 'Mean of ROIs'", "XYTCZ");
    case 6:
      return new ScanType("time series x-y-z", "XYZTC");
    case 7:
      return new ScanType("spline scan", "XYCTZ");
    case 8:
      return new ScanType("spline scan x-z", "XYCZT");
    case 9:
      return new ScanType("time series spline plane x-z", "XYTCZ");
    case 10:
      return new ScanType("point mode", "XYZCT");
    case 0:
    default:
      return new ScanType("x-y-z scan", "XYZCT");
  }
}

private void normalizeDimensions(CoreMetadata ms, int ifdCount) {
  ms.indexed = lut != null && lut[getSeries()] != null;
  if (isIndexed()) {
    ms.rgb = false;
  }

  if (getSizeC() == 0) {
    ms.sizeC = 1;
  }

  if (isRGB()) {
    ms.dimensionOrder = ms.dimensionOrder.replace("C", "");
    ms.dimensionOrder = ms.dimensionOrder.replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  ms.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    ms.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(ms, ifdCount);

  if (getSizeZ() == 0) {
    ms.sizeZ = getImageCount();
  }
  if (getSizeT() == 0) {
    ms.sizeT = getImageCount() / getSizeZ();
  }
}

private void reconcileImageCount(CoreMetadata ms, int ifdCount) {
  if (getImageCount() == ifdCount) {
    return;
  }

  int difference = getImageCount() - ifdCount;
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

private LsmOffsets readMetadataOffsets(
  RandomAccessInputStream ras, int series, MetadataStore store)
  throws FormatException, IOException
{
  readSpectralScan(ras);
  addSeriesMeta("DataType2", getSecondaryDataTypeDescription(ras.readInt()));

  LsmOffsets offsets = new LsmOffsets();
  offsets.overlayOffsets[0] = ras.readInt();
  offsets.overlayOffsets[1] = ras.readInt();
  offsets.overlayOffsets[2] = ras.readInt();
  offsets.channelColors = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformation = ras.readInt();
  offsets.applicationTag = ras.readInt();
  offsets.timeStamp = ras.readInt();
  offsets.eventList = ras.readInt();
  offsets.overlayOffsets[3] = ras.readInt();
  offsets.overlayOffsets[4] = ras.readInt();

  ras.skipBytes(4);

  addSeriesMeta("DisplayAspectX", ras.readDouble());
  addSeriesMeta("DisplayAspectY", ras.readDouble());
  addSeriesMeta("DisplayAspectZ", ras.readDouble());
  addSeriesMeta("DisplayAspectTime", ras.readDouble());

  offsets.overlayOffsets[5] = ras.readInt();
  offsets.overlayOffsets[6] = ras.readInt();
  offsets.overlayOffsets[7] = ras.readInt();
  offsets.overlayOffsets[8] = ras.readInt();

  parseOverlayMetadata(offsets, series, store);

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);

  return offsets;
}

private void readSpectralScan(RandomAccessInputStream ras) throws IOException {
  String description = ras.readShort() == 1 ?
    "acquired with spectral scan" : "no spectral scan";
  addSeriesMeta("SpectralScan", description);
}

private String getSecondaryDataTypeDescription(int type) {
  switch (type) {
    case 1:
      return "calculated data";
    case 2:
      return "animation";
    default:
      return "original scan data";
  }
}

private void parseOverlayMetadata(
  LsmOffsets offsets, int series, MetadataStore store)
  throws FormatException, IOException
{
  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
    return;
  }

  String[] keys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  for (int i = 0; i < offsets.overlayOffsets.length; i++) {
    parseOverlays(series, offsets.overlayOffsets[i], keys[i], store);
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
  RandomAccessInputStream ras, CoreMetadata ms) throws IOException
{
  // The specification historically listed 15 integers here, but the
  // structure actually contains 16 before the tile-position offset.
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
    String channelID =
      MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(channelID, series, channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras, LsmOffsets offsets, int series,
  MetadataStore store) throws FormatException, IOException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();

  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);

  resetCoordinatesIfNecessary();
  readPositions(positionOffset, false);
  readPositions(tilePositionOffset, true);

  if (offsets.applicationTag != 0) {
    in.seek(offsets.applicationTag);
    parseApplicationTags();
  }

  readChannelMetadata(offsets.channelColors, series);
  readTimestamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void resetCoordinatesIfNecessary() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositions(long offset, boolean tile) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double x = originX + readMicrons(in);
    double y = originY + readMicrons(in);
    double z = originZ + readMicrons(in);

    if (tile) {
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

private void readChannelMetadata(long offset, int series) throws IOException {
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

  int series = getSeries();
  int channelCount = getSizeC();
  lut[series] = new byte[channelCount * 3][256];
  core.get(series).indexed = true;

  for (int channel = 0; channel < channelCount; channel++) {
    if (channel >= channelColor.length) {
      continue;
    }

    int packedColor = in.readInt();
    int red = packedColor & 0xff;
    int green = (packedColor & 0xff00) >> 8;
    int blue = (packedColor & 0xff0000) >> 16;

    if (red == 0 && green == 0 && blue == 0) {
      int[] replacement = getReplacementColor(channel);
      red = replacement[0];
      green = replacement[1];
      blue = replacement[2];
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(series, channel, red, green, blue);
  }
}

private int[] getReplacementColor(int channel) {
  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    Color previous = channelColor[channel - 1];
    return new int[] {
      previous.getRed(), previous.getGreen(), previous.getBlue()
    };
  }
  return new int[] {255, 255, 255};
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
  return end == value.length() ? value : value.substring(0, end);
}

private void readTimestamps(long offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 4);
  int count = in.readInt();

  for (int i = 0; i < count; i++) {
    double timestamp = in.readDouble();
    addSeriesMetaList("TimeStamp", timestamp);
    timestamps.add(timestamp);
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
  int alternateCount = in.readInt();
  in.order(!in.isLittleEndian());

  if (eventCount < 0) {
    eventCount = alternateCount;
  }
  else {
    eventCount = (int) Math.min(eventCount, alternateCount);
  }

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
  long offset, MetadataStore store, int series)
  throws FormatException, IOException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  resetScanInformationCounters();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = removeNonAcquiredBlocks(blocks);

  validateSubBlockSequence(blocks, nonAcquiredBlocks);
  populateSubBlockMetadata(blocks, store, series);
  populateSubBlockMetadata(nonAcquiredBlocks, store, series);
}

private void resetScanInformationCounters() {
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

private SubBlock createSubBlock(int entry) throws IOException {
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

private void validateSubBlockSequence(
  List<SubBlock> blocks, List<SubBlock> nonAcquired)
{
  for (int i = 0; i < blocks.size(); i++) {
    SubBlock block = blocks.get(i);

    if (block instanceof IlluminationChannel && i < blocks.size() - 1) {
      SubBlock next = blocks.get(i + 1);
      if (!(next instanceof DataChannel) &&
        !(next instanceof IlluminationChannel))
      {
        ((IlluminationChannel) block).wavelength = null;
      }
    }
    else if (block instanceof DetectionChannel && i > 0) {
      SubBlock previous = blocks.get(i - 1);
      if (!(previous instanceof Track) &&
        !(previous instanceof DetectionChannel))
      {
        block.acquire = false;
        nonAcquired.add(block);
      }
    }
  }
}

private void populateSubBlockMetadata(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire || blocks.size() > 0) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateFinalMetadata(MetadataStore store, int series) {
  populateExperimenter(store);
  populatePhysicalPixelSizes(store, series);
  populateChannelMetadataStore(store, series);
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

private void populatePhysicalPixelSizes(MetadataStore store, int series) {
  Length x = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length y = FormatTools.getPhysicalSizeY(pixelSizeY);
  Length z = FormatTools.getPhysicalSizeZ(pixelSizeZ);

  if (x != null) {
    store.setPixelsPhysicalSizeX(x, series);
  }
  if (y != null) {
    store.setPixelsPhysicalSizeY(y, series);
  }
  if (z != null) {
    store.setPixelsPhysicalSizeZ(z, series);
  }
}

private void populateChannelMetadataStore(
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

private void populatePlaneMetadata(MetadataStore store, int series) {
  int stampIndex = getTimestampStartIndex(series);
  double firstStamp = getFirstTimestamp(stampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTimestamp(
      store, series, plane, zct[2], stampIndex, firstStamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampStartIndex(int series) {
  int index = 0;
  for (int i = 0; i < series; i++) {
    index += core.get(i).sizeT;
  }
  return index;
}

private double getFirstTimestamp(int stampIndex) {
  if (!timestamps.isEmpty() && stampIndex < timestamps.size()) {
    return timestamps.get(stampIndex).doubleValue();
  }
  return 0;
}

private void populatePlaneTimestamp(
  MetadataStore store, int series, int plane, int time,
  int stampIndex, double firstStamp)
{
  if (getSizeT() <= 1 ||
    time >= timestamps.size() - stampIndex)
  {
    return;
  }

  double timestamp =
    timestamps.get(stampIndex + time).doubleValue();
  store.setPlaneDeltaT(
    new Time(timestamp - firstStamp, UNITS.SECOND), series, plane);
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
  Length value = coordinate == null ? null :
    new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(value, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null ? null :
    new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(value, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null ? null :
    new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(value, series, plane);
}

private static final class ScanType {
  private final String description;
  private final String dimensionOrder;

  private ScanType(String description, String dimensionOrder) {
    this.description = description;
    this.dimensionOrder = dimensionOrder;
  }
}

private static final class LsmOffsets {
  private final long[] overlayOffsets = new long[9];
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}