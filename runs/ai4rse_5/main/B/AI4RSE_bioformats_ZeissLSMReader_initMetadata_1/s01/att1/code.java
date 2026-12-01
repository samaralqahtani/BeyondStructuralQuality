protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  reopenLSMStream(series);

  CoreMetadata metadata = initializeCoreMetadata(series, ifds, ifd);
  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);

  linkImageAndInstrument(store, series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    MetadataOffsets offsets = readCZMetadata(ras, metadata, series, store);
    initializeChannels(store, series);
    readReferencedMetadata(offsets, store, series);
    imageNames.add(imageName);
    populateFinalMetadata(store, series);
  }
  finally {
    ras.close();
  }
}

private void reopenLSMStream(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private CoreMetadata initializeCoreMetadata(
  int series, IFDList ifds, IFD ifd) throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  CoreMetadata metadata = core.get(series);
  metadata.sizeX = (int) ifd.getImageWidth();
  metadata.sizeY = (int) ifd.getImageLength();
  metadata.rgb = samples > 1 || photo == PhotoInterp.RGB;
  metadata.interleaved = false;
  metadata.sizeC = metadata.rgb ? samples : 1;
  metadata.pixelType = ifd.getPixelType();

  if (metadata.pixelType == FormatTools.UINT32) {
    metadata.pixelType = FormatTools.FLOAT;
  }

  metadata.imageCount = ifds.size();
  metadata.sizeZ = metadata.imageCount;
  metadata.sizeT = 1;

  LOGGER.info("Reading LSM metadata for series #{}", series);
  return metadata;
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

private MetadataOffsets readCZMetadata(
  RandomAccessInputStream ras,
  CoreMetadata metadata,
  int series,
  MetadataStore store) throws IOException
{
  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();

  addDataTypeMetadata(ras.readInt());

  boolean fullMetadata = hasFullMetadata();
  if (fullMetadata) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, metadata);
  normalizeDimensions(metadata, series);

  MetadataOffsets offsets = new MetadataOffsets();
  channelColor = new Color[getSizeC()];

  if (fullMetadata) {
    readExtendedOffsets(ras, offsets, series, store);
  }
  else {
    ras.skipBytes(182);
  }

  configureSplitPlanes(metadata);
  readModuloDimensions(ras, metadata);
  return offsets;
}

private boolean hasFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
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

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  ScanType scanType = getScanType(ras.readShort());
  addSeriesMeta("ScanType", scanType.description);
  metadata.dimensionOrder = scanType.dimensionOrder;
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

private void normalizeDimensions(CoreMetadata metadata, int series) {
  metadata.indexed = lut != null && lut[series] != null;
  if (metadata.indexed) {
    metadata.rgb = false;
  }

  if (getSizeC() == 0) {
    metadata.sizeC = 1;
  }

  if (isRGB()) {
    metadata.dimensionOrder = getDimensionOrder().replace("C", "");
    metadata.dimensionOrder = getDimensionOrder().replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  metadata.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC != 0) {
    metadata.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(metadata, ifdsList.get(series).size());

  if (getSizeZ() == 0) {
    metadata.sizeZ = getImageCount();
  }
  if (getSizeT() == 0) {
    metadata.sizeT = getImageCount() / getSizeZ();
  }
}

private void reconcileImageCount(CoreMetadata metadata, int ifdCount) {
  if (getImageCount() == ifdCount) {
    return;
  }

  int difference = getImageCount() - ifdCount;
  metadata.imageCount = ifdCount;

  if (difference % getSizeZ() == 0) {
    metadata.sizeT -= difference / getSizeZ();
  }
  else if (difference % getSizeT() == 0) {
    metadata.sizeZ -= difference / getSizeT();
  }
  else if (getSizeZ() > 1) {
    metadata.sizeZ = ifdCount;
    metadata.sizeT = 1;
  }
  else if (getSizeT() > 1) {
    metadata.sizeT = ifdCount;
    metadata.sizeZ = 1;
  }
}

private void readExtendedOffsets(
  RandomAccessInputStream ras,
  MetadataOffsets offsets,
  int series,
  MetadataStore store) throws IOException
{
  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSecondaryDataTypeMetadata(ras.readInt());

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

  readOverlays(offsets.overlayOffsets, series, store);

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);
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

private void readOverlays(
  long[] overlayOffsets, int series, MetadataStore store) throws IOException
{
  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
    return;
  }

  String[] overlayKeys = {
    "VectorOverlay",
    "InputLut",
    "OutputLut",
    "ROI",
    "BleachROI",
    "MeanOfRoisOverlay",
    "TopoIsolineOverlay",
    "TopoProfileOverlay",
    "LinescanOverlay"
  };

  for (int i = 0; i < overlayOffsets.length; i++) {
    parseOverlays(series, overlayOffsets[i], overlayKeys[i], store);
  }
}

private void configureSplitPlanes(CoreMetadata metadata) {
  if (getSizeC() <= 1) {
    return;
  }

  if (!splitPlanes) {
    splitPlanes = isRGB();
  }

  metadata.rgb = false;
  if (splitPlanes) {
    metadata.imageCount *= getSizeC();
  }
}

private void readModuloDimensions(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  if (rotations > 1) {
    metadata.moduloZ.step = metadata.sizeZ;
    metadata.moduloZ.end = metadata.sizeZ * (rotations - 1);
    metadata.moduloZ.type = FormatTools.ROTATION;
    metadata.sizeZ *= rotations;
  }

  if (illuminations > 1) {
    metadata.moduloC.step = metadata.sizeC;
    metadata.moduloC.end = metadata.sizeC * (illuminations - 1);
    metadata.moduloC.type = FormatTools.ILLUMINATION;
    metadata.moduloC.parentType = FormatTools.CHANNEL;
    metadata.sizeC *= illuminations;
  }

  if (phases > 1) {
    metadata.moduloT.step = metadata.sizeT;
    metadata.moduloT.end = metadata.sizeT * (phases - 1);
    metadata.moduloT.type = FormatTools.PHASE;
    metadata.sizeT *= phases;
  }
}

private void initializeChannels(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    String channelID = MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(channelID, series, channel);
  }
}

private void readReferencedMetadata(
  MetadataOffsets offsets,
  MetadataStore store,
  int series) throws IOException, FormatException
{
  if (!hasFullMetadata()) {
    return;
  }

  in.skipBytes(52);
  int tilePositionOffset = in.readInt();
  in.skipBytes(36);
  int positionOffset = in.readInt();

  addDimensionMetadata();
  prepareCoordinateLists();

  readPositions(positionOffset);
  readTilePositions(tilePositionOffset);
  readApplicationTags(offsets.applicationTag);
  readChannelMetadata(offsets.channelColors, series);
  readTimestamps(offsets.timeStamp);
  readEvents(offsets.eventList);
  readScanInformation(offsets.scanInformation, store, series);
}

private void addDimensionMetadata() {
  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void prepareCoordinateLists() {
  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }
}

private void readPositions(int offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int positionCount = in.readInt();
  for (int i = 0; i < positionCount; i++) {
    double x = originX + toMicrometers(in.readDouble());
    double y = originY + toMicrometers(in.readDouble());
    double z = originZ + toMicrometers(in.readDouble());

    xCoordinates.add(x);
    yCoordinates.add(y);
    zCoordinates.add(z);
    addPositionMetadata(x, y, z);
  }
}

private void readTilePositions(int offset) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  int tileCount = in.readInt();
  for (int i = 0; i < tileCount; i++) {
    double x = originX + toMicrometers(in.readDouble());
    double y = originY + toMicrometers(in.readDouble());
    double z = originZ + toMicrometers(in.readDouble());

    x = mergeCoordinate(xCoordinates, i, x);
    y = mergeCoordinate(yCoordinates, i, y);
    z = mergeCoordinate(zCoordinates, i, z);
    addPositionMetadata(x, y, z);
  }
}

private double mergeCoordinate(
  List<Double> coordinates, int index, double coordinate)
{
  if (coordinates.size() > index) {
    coordinate += coordinates.get(index);
    coordinates.set(index, coordinate);
  }
  else if (coordinates.size() == index) {
    coordinates.add(coordinate);
  }
  return coordinate;
}

private void addPositionMetadata(double x, double y, double z) {
  addGlobalMetaList("X position for position", x);
  addGlobalMetaList("Y position for position", y);
  addGlobalMetaList("Z position for position", z);
}

private void readApplicationTags(long offset) throws IOException {
  if (offset != 0) {
    in.seek(offset);
    parseApplicationTags();
  }
}

private void readChannelMetadata(long offset, int series) throws IOException {
  if (offset == 0) {
    return;
  }

  in.seek(offset + 12);
  int colorsOffset = in.readInt();
  int namesOffset = in.readInt();

  readChannelColors(offset, colorsOffset);
  readChannelNames(offset, namesOffset, series);
}

private void readChannelColors(long baseOffset, int colorsOffset)
  throws IOException
{
  if (colorsOffset <= 0) {
    return;
  }

  in.seek(baseOffset + colorsOffset);
  int series = getSeries();
  lut[series] = new byte[getSizeC() * 3][256];
  core.get(series).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    int color = in.readInt();
    if (channel >= channelColor.length) {
      continue;
    }

    int red = color & 0xff;
    int green = color >> 8 & 0xff;
    int blue = color >> 16 & 0xff;
    int[] normalized = normalizeChannelColor(channel, red, green, blue);

    channelColor[channel] =
      new Color(normalized[0], normalized[1], normalized[2], 255);
    populateLookupTable(series, channel, normalized);
  }
}

private int[] normalizeChannelColor(
  int channel, int red, int green, int blue)
{
  if (red != 0 || green != 0 || blue != 0) {
    return new int[] {red, green, blue};
  }

  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    Color previous = channelColor[channel - 1];
    return new int[] {
      previous.getRed(), previous.getGreen(), previous.getBlue()
    };
  }

  return new int[] {255, 255, 255};
}

private void populateLookupTable(
  int series, int channel, int[] color)
{
  for (int value = 0; value < 256; value++) {
    lut[series][channel * 3][value] =
      (byte) ((color[0] / 255.0) * value);
    lut[series][channel * 3 + 1][value] =
      (byte) ((color[1] / 255.0) * value);
    lut[series][channel * 3 + 2][value] =
      (byte) ((color[2] / 255.0) * value);
  }
}

private void readChannelNames(
  long baseOffset, int namesOffset, int series) throws IOException
{
  if (namesOffset <= 0) {
    return;
  }

  in.seek(baseOffset + namesOffset);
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

  eventCount = eventCount < 0
    ? alternateCount
    : (int) Math.min(eventCount, alternateCount);

  return eventCount > 65535 ? 0 : eventCount;
}

private boolean readEvent() throws IOException {
  if (in.getFilePointer() + 16 > in.length()) {
    return false;
  }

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
  throws IOException, FormatException
{
  if (offset == 0) {
    return;
  }

  in.seek(offset);
  resetMetadataIndices();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = removeNonAcquiredBlocks(blocks);

  validateAcquiredBlocks(blocks, nonAcquiredBlocks);
  populateBlocks(blocks, store, series, true);
  populateBlocks(nonAcquiredBlocks, store, series, false);
}

private void resetMetadataIndices() {
  nextLaser = 0;
  nextDetector = 0;
  nextFilter = 0;
  nextDichroicChannel = 0;
  nextDichroic = 0;
  nextDetectChannel = 0;
  nextIllumChannel = 0;
}

private List<SubBlock> readSubBlocks() throws IOException {
  List<SubBlock> blocks = new ArrayList<>();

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
    else if (!skipSubBlockData(dataSize)) {
      break;
    }
  }
  return blocks;
}

private boolean skipSubBlockData(int dataSize) throws IOException {
  if (dataSize <= 0 || dataSize + in.getFilePointer() > in.length()) {
    return false;
  }

  in.skipBytes(dataSize);
  return true;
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
  List<SubBlock> nonAcquiredBlocks = new ArrayList<>();
  List<SubBlock> acquiredBlocks = new ArrayList<>();

  for (SubBlock block : blocks) {
    block.addToHashtable();
    if (block.acquire) {
      acquiredBlocks.add(block);
    }
    else {
      nonAcquiredBlocks.add(block);
    }
  }

  blocks.clear();
  blocks.addAll(acquiredBlocks);
  return nonAcquiredBlocks;
}

private void validateAcquiredBlocks(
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
  List<SubBlock> blocks,
  List<SubBlock> nonAcquiredBlocks,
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
    nonAcquiredBlocks.add(block);
  }
}

private void populateBlocks(
  List<SubBlock> blocks,
  MetadataStore store,
  int series,
  boolean acquiredOnly) throws FormatException
{
  for (SubBlock block : blocks) {
    if (!acquiredOnly || block.acquire) {
      populateMetadataStore(block, store, series);
    }
  }
}

private void populateFinalMetadata(MetadataStore store, int series) {
  if (!hasFullMetadata()) {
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
    if (channel < channelColor.length) {
      store.setChannelColor(channelColor[channel], series, channel);
    }

    if (channelNames[series] != null &&
      channel < channelNames[series].length)
    {
      store.setChannelName(
        channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(MetadataStore store, int series) {
  int timestampIndex = getTimestampIndex(series);
  double firstTimestamp = getFirstTimestamp(timestampIndex);

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = FormatTools.getZCTCoords(this, plane);
    populatePlaneTimestamp(
      store, series, plane, zct[2], timestampIndex, firstTimestamp);
    populatePlanePosition(store, series, plane);
  }
}

private int getTimestampIndex(int series) {
  int timestampIndex = 0;
  for (int i = 0; i < series; i++) {
    timestampIndex += core.get(i).sizeT;
  }
  return timestampIndex;
}

private double getFirstTimestamp(int timestampIndex) {
  if (timestampIndex < timestamps.size()) {
    return timestamps.get(timestampIndex);
  }
  return 0;
}

private void populatePlaneTimestamp(
  MetadataStore store,
  int series,
  int plane,
  int time,
  int timestampIndex,
  double firstTimestamp)
{
  int index = timestampIndex + time;
  if (getSizeT() > 1 && index < timestamps.size()) {
    double delta = timestamps.get(index) - firstTimestamp;
    store.setPlaneDeltaT(
      new Time(delta, UNITS.SECOND), series, plane);
  }
}

private void populatePlanePosition(
  MetadataStore store, int series, int plane)
{
  if (series >= xCoordinates.size() ||
    series >= yCoordinates.size() ||
    series >= zCoordinates.size())
  {
    return;
  }

  store.setPlanePositionX(
    createPosition(xCoordinates.get(series)), series, plane);
  store.setPlanePositionY(
    createPosition(yCoordinates.get(series)), series, plane);
  store.setPlanePositionZ(
    createPosition(zCoordinates.get(series)), series, plane);
}

private Length createPosition(Double coordinate) {
  return coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
}

private static final class MetadataOffsets {
  private final long[] overlayOffsets = new long[9];
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}

private static final class ScanType {
  private final String description;
  private final String dimensionOrder;

  private ScanType(String description, String dimensionOrder) {
    this.description = description;
    this.dimensionOrder = dimensionOrder;
  }
}