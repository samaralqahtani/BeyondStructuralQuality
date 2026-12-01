protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  reopenTiffStream(series);

  CoreMetadata metadata = core.get(series);
  initializeCoreMetadata(metadata, ifd, ifds);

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
    readCzMetadata(ras, metadata, store, series);
    imageNames.add(imageName);
    populateFinalMetadata(store, series);
  }
  finally {
    ras.close();
  }
}

private void reopenTiffStream(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(
  CoreMetadata metadata, IFD ifd, IFDList ifds) throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  metadata.sizeX = (int) ifd.getImageWidth();
  metadata.sizeY = (int) ifd.getImageLength();
  metadata.rgb = samples > 1 || photo == PhotoInterp.RGB;
  metadata.interleaved = false;
  metadata.sizeC = metadata.rgb ? samples : 1;
  metadata.pixelType = ifd.getPixelType();

  // A missing SampleFormat tag can cause 32-bit floating-point data to be
  // reported as unsigned integer data.
  if (metadata.pixelType == FormatTools.UINT32) {
    metadata.pixelType = FormatTools.FLOAT;
  }

  metadata.imageCount = ifds.size();
  metadata.sizeZ = metadata.imageCount;
  metadata.sizeT = 1;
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

private void linkImageAndInstrument(MetadataStore store, int series) {
  int instrument = getEffectiveSeries(series);
  String instrumentID = MetadataTools.createLSID("Instrument", instrument);

  store.setImageID(MetadataTools.createLSID("Image", series), series);
  store.setInstrumentID(instrumentID, instrument);
  store.setImageInstrumentRef(instrumentID, series);
}

private void readCzMetadata(
  RandomAccessInputStream ras, CoreMetadata metadata, MetadataStore store,
  int series) throws FormatException, IOException
{
  boolean fullMetadata =
    getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;

  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();
  addDataTypeMetadata(ras.readInt());

  if (fullMetadata) {
    readDimensionsAndOrigins(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, metadata);
  normalizeDimensions(metadata, ifdsList.get(series).size());

  CzOffsets offsets = fullMetadata
    ? readExtendedOffsets(ras, store, series)
    : skipExtendedMetadata(ras);

  configureSplitPlanes(metadata);
  readModuloDimensions(ras, metadata);
  createChannelIds(store, series);

  if (fullMetadata) {
    readReferencedMetadata(ras, offsets, store, series);
  }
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

private void readDimensionsAndOrigins(RandomAccessInputStream ras)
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

  pixelSizeX = metersToMicrons(ras.readDouble());
  pixelSizeY = metersToMicrons(ras.readDouble());
  pixelSizeZ = metersToMicrons(ras.readDouble());

  addSeriesMeta("VoxelSizeX", pixelSizeX);
  addSeriesMeta("VoxelSizeY", pixelSizeY);
  addSeriesMeta("VoxelSizeZ", pixelSizeZ);

  originX = metersToMicrons(ras.readDouble());
  originY = metersToMicrons(ras.readDouble());
  originZ = metersToMicrons(ras.readDouble());

  addSeriesMeta("OriginX", originX);
  addSeriesMeta("OriginY", originY);
  addSeriesMeta("OriginZ", originZ);
}

private double metersToMicrons(double value) {
  return value * 1_000_000;
}

private void readScanType(RandomAccessInputStream ras, CoreMetadata metadata)
  throws IOException
{
  int scanType = ras.readShort();
  String description;
  String dimensionOrder;

  switch (scanType) {
    case 1:
      description = "z scan (x-z plane)";
      dimensionOrder = "XYZCT";
      break;
    case 2:
      description = "line scan";
      dimensionOrder = "XYZCT";
      break;
    case 3:
      description = "time series x-y";
      dimensionOrder = "XYTCZ";
      break;
    case 4:
      description = "time series x-z";
      dimensionOrder = "XYZTC";
      break;
    case 5:
      description = "time series 'Mean of ROIs'";
      dimensionOrder = "XYTCZ";
      break;
    case 6:
      description = "time series x-y-z";
      dimensionOrder = "XYZTC";
      break;
    case 7:
      description = "spline scan";
      dimensionOrder = "XYCTZ";
      break;
    case 8:
      description = "spline scan x-z";
      dimensionOrder = "XYCZT";
      break;
    case 9:
      description = "time series spline plane x-z";
      dimensionOrder = "XYTCZ";
      break;
    case 10:
      description = "point mode";
      dimensionOrder = "XYZCT";
      break;
    case 0:
    default:
      description = "x-y-z scan";
      dimensionOrder = "XYZCT";
      break;
  }

  addSeriesMeta("ScanType", description);
  metadata.dimensionOrder = dimensionOrder;
}

private void normalizeDimensions(CoreMetadata metadata, int ifdCount) {
  metadata.indexed = lut != null && lut[getSeries()] != null;
  if (metadata.indexed) {
    metadata.rgb = false;
  }
  if (metadata.sizeC == 0) {
    metadata.sizeC = 1;
  }

  if (metadata.rgb) {
    metadata.dimensionOrder =
      metadata.dimensionOrder.replace("C", "").replace("XY", "XYC");
  }

  int effectiveChannels = getEffectiveSizeC();
  metadata.imageCount = effectiveChannels == 0
    ? getSizeZ() * getSizeT()
    : getSizeZ() * getSizeT() * effectiveChannels;

  reconcileImageCount(metadata, ifdCount);

  if (metadata.sizeZ == 0) {
    metadata.sizeZ = metadata.imageCount;
  }
  if (metadata.sizeT == 0) {
    metadata.sizeT = metadata.imageCount / metadata.sizeZ;
  }

  channelColor = new Color[getSizeC()];
}

private void reconcileImageCount(CoreMetadata metadata, int ifdCount) {
  if (metadata.imageCount == ifdCount) {
    return;
  }

  int difference = metadata.imageCount - ifdCount;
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

private CzOffsets readExtendedOffsets(
  RandomAccessInputStream ras, MetadataStore store, int series)
  throws IOException
{
  CzOffsets offsets = new CzOffsets();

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
  offsets.applicationTags = ras.readInt();
  offsets.timeStamps = ras.readInt();
  offsets.events = ras.readInt();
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

  readOverlays(store, series, offsets.overlayOffsets);

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);
  return offsets;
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
      break;
  }
}

private void readOverlays(
  MetadataStore store, int series, long[] overlayOffsets) throws IOException
{
  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.NO_OVERLAYS) {
    return;
  }

  String[] keys = {
    "VectorOverlay", "InputLut", "OutputLut", "ROI", "BleachROI",
    "MeanOfRoisOverlay", "TopoIsolineOverlay", "TopoProfileOverlay",
    "LinescanOverlay"
  };

  for (int i = 0; i < overlayOffsets.length; i++) {
    parseOverlays(series, overlayOffsets[i], keys[i], store);
  }
}

private CzOffsets skipExtendedMetadata(RandomAccessInputStream ras)
  throws IOException
{
  ras.skipBytes(182);
  return new CzOffsets();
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
  // The LSM 5.5 specification says that 15 integers occur here, but files
  // actually contain 16. This was corrected in the 6.0 specification.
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

private void createChannelIds(MetadataStore store, int series) {
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    store.setChannelID(
      MetadataTools.createLSID("Channel", series, channel),
      series,
      channel);
  }
}

private void readReferencedMetadata(
  RandomAccessInputStream ras, CzOffsets offsets, MetadataStore store,
  int series) throws FormatException, IOException
{
  ras.skipBytes(52);
  int tilePositionOffset = ras.readInt();

  ras.skipBytes(36);
  int positionOffset = ras.readInt();

  addDimensionMetadata();

  if (lsmFilenames.length == 1) {
    xCoordinates.clear();
    yCoordinates.clear();
    zCoordinates.clear();
  }

  readPositions(positionOffset);
  readTilePositions(tilePositionOffset);

  if (offsets.applicationTags != 0) {
    in.seek(offsets.applicationTags);
    parseApplicationTags();
  }

  readChannelColorsAndNames(offsets.channelColors, series);
  readTimeStamps(offsets.timeStamps);
  readEvents(offsets.events);
  readScanInformation(offsets.scanInformation, store, series);
}

private void addDimensionMetadata() {
  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void readPositions(long positionOffset) throws IOException {
  if (positionOffset == 0) {
    return;
  }

  in.seek(positionOffset);
  int positionCount = in.readInt();
  for (int i = 0; i < positionCount; i++) {
    double x = originX + metersToMicrons(in.readDouble());
    double y = originY + metersToMicrons(in.readDouble());
    double z = originZ + metersToMicrons(in.readDouble());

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
    double x = originX + metersToMicrons(in.readDouble());
    double y = originY + metersToMicrons(in.readDouble());
    double z = originZ + metersToMicrons(in.readDouble());

    x = mergeCoordinate(xCoordinates, i, x);
    y = mergeCoordinate(yCoordinates, i, y);
    z = mergeCoordinate(zCoordinates, i, z);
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

  int series = getSeries();
  lut[series] = new byte[getSizeC() * 3][256];
  core.get(series).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (channel >= channelColor.length) {
      continue;
    }

    int color = in.readInt();
    int red = color & 0xff;
    int green = color >> 8 & 0xff;
    int blue = color >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      if (channel > 0 && isSIM) {
        red = channelColor[channel - 1].getRed();
        green = channelColor[channel - 1].getGreen();
        blue = channelColor[channel - 1].getBlue();
      }
      else {
        red = 255;
        green = 255;
        blue = 255;
      }
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateLookupTable(series, channel, red, green, blue);
  }
}

private void populateLookupTable(
  int series, int channel, int red, int green, int blue)
{
  int base = channel * 3;
  for (int value = 0; value < 256; value++) {
    lut[series][base][value] = scaleColor(red, value);
    lut[series][base + 1][value] = scaleColor(green, value);
    lut[series][base + 2][value] = scaleColor(blue, value);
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

private void readTimeStamps(long offset) throws IOException {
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

  long dataStart = in.getFilePointer();
  int descriptionLength = Math.max(0, Math.min(size - 16, 65536));
  addSeriesMetaList(
    "Event Description", in.readString(descriptionLength));

  in.seek(dataStart + size - 16);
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
  List<SubBlock> nonAcquiredBlocks = filterAcquiredBlocks(blocks);

  validateSubBlockSequence(blocks, nonAcquiredBlocks);
  populateSubBlocks(blocks, store, series, true);
  populateSubBlocks(nonAcquiredBlocks, store, series, false);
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

private List<SubBlock> filterAcquiredBlocks(List<SubBlock> blocks) {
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

private void populateSubBlocks(
  List<SubBlock> blocks, MetadataStore store, int series,
  boolean acquiredOnly) throws FormatException
{
  for (SubBlock block : blocks) {
    if (!acquiredOnly || block.acquire) {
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
      store.setChannelName(channelNames[series][channel], series, channel);
    }
  }
}

private void populatePlaneMetadata(MetadataStore store, int series) {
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
  if (getSizeT() <= 1 || timepoint >= timestamps.size() - stampIndex) {
    return;
  }

  double timestamp = timestamps.get(stampIndex + timepoint);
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

private static final class CzOffsets {
  private final long[] overlayOffsets = new long[9];
  private long channelColors;
  private long timeStamps;
  private long events;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTags;
}