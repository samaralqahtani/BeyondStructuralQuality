protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata metadata = initializeCoreMetadata(series, ifds, ifd);
  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);

  initializeImageAndInstrument(store, series);

  RandomAccessInputStream ras = getCZTag(ifd);
  if (ras == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    MetadataOffsets offsets = readCZMetadata(ras, metadata, store, series);
    configureChannelsAndDimensions(ras, metadata, store, series);

    if (isFullMetadata()) {
      readReferencedMetadata(offsets, store, series);
    }

    imageNames.add(imageName);

    if (isFullMetadata()) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    ras.close();
  }
}

private CoreMetadata initializeCoreMetadata(
  int series, IFDList ifds, IFD ifd) throws FormatException, IOException
{
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);

  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  CoreMetadata metadata = core.get(series);
  metadata.sizeX = (int) ifd.getImageWidth();
  metadata.sizeY = (int) ifd.getImageLength();
  metadata.rgb = samples > 1 || photo == PhotoInterp.RGB;
  metadata.interleaved = false;
  metadata.sizeC = isRGB() ? samples : 1;
  metadata.pixelType = ifd.getPixelType();

  if (metadata.pixelType == FormatTools.UINT32) {
    metadata.pixelType = FormatTools.FLOAT;
  }

  metadata.imageCount = ifds.size();
  metadata.sizeZ = getImageCount();
  metadata.sizeT = 1;

  LOGGER.info("Reading LSM metadata for series #{}", series);
  return metadata;
}

private String createImageName(int series) throws FormatException, IOException {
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

private void initializeImageAndInstrument(MetadataStore store, int series) {
  int instrument = getEffectiveSeries(series);
  String instrumentID = MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private MetadataOffsets readCZMetadata(
  RandomAccessInputStream ras, CoreMetadata metadata, MetadataStore store,
  int series) throws IOException
{
  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();

  addDataTypeMetadata(ras.readInt());

  if (isFullMetadata()) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  configureScanType(metadata, ras.readShort());
  normalizeCoreDimensions(metadata, ifdsList.get(series).size());

  MetadataOffsets offsets = new MetadataOffsets();
  channelColor = new Color[getSizeC()];

  if (isFullMetadata()) {
    readExtendedHeader(ras, offsets, store, series);
  }
  else {
    ras.skipBytes(182);
  }

  return offsets;
}

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void addDataTypeMetadata(int dataType) {
  switch (dataType) {
    case 0:
      addSeriesMeta("DataType", "varying data types");
      break;
    case 2:
      addSeriesMeta("DataType", "12 bit unsigned integer");
      break;
    case 5:
      addSeriesMeta("DataType", "32 bit float");
      break;
    default:
      addSeriesMeta("DataType", "8 bit unsigned integer");
      break;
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

private void configureScanType(CoreMetadata metadata, int scanType) {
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
      break;
  }

  addSeriesMeta("ScanType", description);
  metadata.dimensionOrder = order;
}

private void normalizeCoreDimensions(CoreMetadata metadata, int ifdCount) {
  metadata.indexed = lut != null && lut[getSeries()] != null;
  if (isIndexed()) {
    metadata.rgb = false;
  }

  if (getSizeC() == 0) {
    metadata.sizeC = 1;
  }

  if (isRGB()) {
    metadata.dimensionOrder =
      metadata.dimensionOrder.replace("C", "").replace("XY", "XYC");
  }

  int effectiveSizeC = getEffectiveSizeC();
  metadata.imageCount = getSizeZ() * getSizeT();
  if (effectiveSizeC > 0) {
    metadata.imageCount *= effectiveSizeC;
  }

  reconcileImageCount(metadata, ifdCount);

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

private void readExtendedHeader(
  RandomAccessInputStream ras, MetadataOffsets offsets, MetadataStore store,
  int series) throws IOException
{
  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSecondaryDataTypeMetadata(ras.readInt());

  offsets.overlays[0] = ras.readInt();
  offsets.overlays[1] = ras.readInt();
  offsets.overlays[2] = ras.readInt();
  offsets.channelColors = ras.readInt();

  addSeriesMeta("TimeInterval", ras.readDouble());
  ras.skipBytes(4);

  offsets.scanInformation = ras.readInt();
  offsets.applicationTag = ras.readInt();
  offsets.timestamps = ras.readInt();
  offsets.events = ras.readInt();
  offsets.overlays[3] = ras.readInt();
  offsets.overlays[4] = ras.readInt();

  ras.skipBytes(4);
  addSeriesMeta("DisplayAspectX", ras.readDouble());
  addSeriesMeta("DisplayAspectY", ras.readDouble());
  addSeriesMeta("DisplayAspectZ", ras.readDouble());
  addSeriesMeta("DisplayAspectTime", ras.readDouble());

  offsets.overlays[5] = ras.readInt();
  offsets.overlays[6] = ras.readInt();
  offsets.overlays[7] = ras.readInt();
  offsets.overlays[8] = ras.readInt();

  readOverlays(offsets.overlays, store, series);

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);
}

private void addSecondaryDataTypeMetadata(int type) {
  String value;
  switch (type) {
    case 1:
      value = "calculated data";
      break;
    case 2:
      value = "animation";
      break;
    default:
      value = "original scan data";
      break;
  }
  addSeriesMeta("DataType2", value);
}

private void readOverlays(
  long[] offsets, MetadataStore store, int series) throws IOException
{
  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
    return;
  }

  String[] keys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  for (int i = 0; i < offsets.length; i++) {
    parseOverlays(series, offsets[i], keys[i], store);
  }
}

private void configureChannelsAndDimensions(
  RandomAccessInputStream ras, CoreMetadata metadata, MetadataStore store,
  int series) throws IOException
{
  if (getSizeC() > 1) {
    if (!splitPlanes) {
      splitPlanes = isRGB();
    }
    metadata.rgb = false;
    if (splitPlanes) {
      metadata.imageCount *= getSizeC();
    }
  }

  rotations = ras.readInt();
  phases = ras.readInt();
  illuminations = ras.readInt();

  configureModuloDimensions(metadata);
  initializeChannelIDs(store, series);
}

private void configureModuloDimensions(CoreMetadata metadata) {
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

private void initializeChannelIDs(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    String id = MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(id, series, channel);
  }
}

private void readReferencedMetadata(
  MetadataOffsets offsets, MetadataStore store, int series)
  throws FormatException, IOException
{
  in.skipBytes(52);
  int tilePositionOffset = in.readInt();
  in.skipBytes(36);
  int positionOffset = in.readInt();

  addDimensionMetadata();
  prepareCoordinateLists();

  readPositions(positionOffset, false);
  readPositions(tilePositionOffset, true);
  readApplicationTags(offsets.applicationTag);
  readChannelColorsAndNames(offsets.channelColors, series);
  readTimestamps(offsets.timestamps);
  readEvents(offsets.events);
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

private void readPositions(int offset, boolean tilePositions)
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

private double mergeCoordinate(List<Double> coordinates, int index, double value) {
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
    if (channel >= channelColor.length) {
      continue;
    }

    int color = in.readInt();
    int red = color & 0xff;
    int green = color >> 8 & 0xff;
    int blue = color >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      int[] replacement = getReplacementColor(channel);
      red = replacement[0];
      green = replacement[1];
      blue = replacement[2];
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateLookupTable(channel, red, green, blue);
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

private void populateLookupTable(
  int channel, int red, int green, int blue)
{
  byte[][] seriesLut = lut[getSeries()];
  for (int value = 0; value < 256; value++) {
    seriesLut[channel * 3][value] =
      (byte) ((red / 255.0) * value);
    seriesLut[channel * 3 + 1][value] =
      (byte) ((green / 255.0) * value);
    seriesLut[channel * 3 + 2][value] =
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
  int length = value.length();
  while (length > 0 && value.codePointAt(length - 1) == 0) {
    length--;
  }
  return length == value.length() ? value : value.substring(0, length);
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

  eventCount = eventCount < 0
    ? alternateCount
    : (int) Math.min(eventCount, alternateCount);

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

  in.seek(descriptionStart + size - 16L);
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
  resetMetadataIndices();

  List<SubBlock> blocks = readSubBlocks();
  List<SubBlock> nonAcquiredBlocks = removeNonAcquiredBlocks(blocks);

  validateAcquiredBlocks(blocks, nonAcquiredBlocks);
  populateBlocks(blocks, store, series);
  populateBlocks(nonAcquiredBlocks, store, series);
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
  List<SubBlock> acquired = new ArrayList<SubBlock>();

  for (SubBlock block : blocks) {
    block.addToHashtable();
    if (block.acquire) {
      acquired.add(block);
    }
    else {
      nonAcquired.add(block);
    }
  }

  blocks.clear();
  blocks.addAll(acquired);
  return nonAcquired;
}

private void validateAcquiredBlocks(
  List<SubBlock> blocks, List<SubBlock> nonAcquired)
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
  List<SubBlock> blocks, List<SubBlock> nonAcquired, int index)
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

private void populateBlocks(
  List<SubBlock> blocks, MetadataStore store, int series)
  throws FormatException
{
  for (SubBlock block : blocks) {
    if (block.acquire || !isDuplicateNonAcquiredBlock(blocks, block)) {
      populateMetadataStore(block, store, series);
    }
  }
}

private boolean isDuplicateNonAcquiredBlock(
  List<SubBlock> blocks, SubBlock block)
{
  return false;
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

  String experimenterID = MetadataTools.createLSID("Experimenter", 0);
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

private void populateChannelMetadata(MetadataStore store, int series) {
  for (int channel = 0; channel < getSizeC(); channel++) {
    store.setChannelColor(channelColor[channel], series, channel);

    if (channelNames[series] != null) {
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
  int index = 0;
  for (int i = 0; i < series; i++) {
    index += core.get(i).sizeT;
  }
  return index;
}

private double getFirstTimestamp(int index) {
  return index < timestamps.size() ? timestamps.get(index) : 0;
}

private void populatePlaneTimestamp(
  MetadataStore store, int series, int plane, int time,
  int timestampIndex, double firstTimestamp)
{
  if (getSizeT() <= 1 ||
    time >= timestamps.size() - timestampIndex)
  {
    return;
  }

  double timestamp = timestamps.get(timestampIndex + time);
  store.setPlaneDeltaT(
    new Time(timestamp - firstTimestamp, UNITS.SECOND), series, plane);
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
  Length value = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(value, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(value, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double coordinate, int series, int plane)
{
  Length value = coordinate == null
    ? null
    : new Length(coordinate, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(value, series, plane);
}

private static final class MetadataOffsets {
  private final long[] overlays = new long[9];
  private long channelColors;
  private long timestamps;
  private long events;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
}