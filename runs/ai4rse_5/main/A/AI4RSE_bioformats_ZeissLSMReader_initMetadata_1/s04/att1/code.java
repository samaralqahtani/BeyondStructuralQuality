protected void initMetadata(int series) throws FormatException, IOException {
  setSeries(series);

  IFDList ifds = ifdsList.get(series);
  IFD ifd = ifds.get(0);
  CoreMetadata metadata = core.get(series);

  initializeInput(series);
  initializeCoreMetadata(metadata, ifd, ifds);

  LOGGER.info("Reading LSM metadata for series #{}", series);

  MetadataStore store = makeFilterMetadata();
  String imageName = createImageName(series);
  linkImageAndInstrument(store, series);

  RandomAccessInputStream czTag = getCZTag(ifd);
  if (czTag == null) {
    imageNames.add(imageName);
    return;
  }

  try {
    MetadataOffsets offsets = readCzMetadata(czTag, metadata, series, store);
    initializeChannels(store, series);

    if (isFullMetadata()) {
      readReferencedMetadata(offsets, series, store);
    }

    imageNames.add(imageName);

    if (isFullMetadata()) {
      populateFinalMetadata(store, series);
    }
  }
  finally {
    czTag.close();
  }
}

private void initializeInput(int series) throws IOException {
  in.close();
  in = new RandomAccessInputStream(getLSMFileFromSeries(series), 16);
  in.order(isLittleEndian());
  tiffParser = new TiffParser(in);
}

private void initializeCoreMetadata(
  CoreMetadata metadata, IFD ifd, IFDList ifds)
  throws FormatException
{
  PhotoInterp photo = ifd.getPhotometricInterpretation();
  int samples = ifd.getSamplesPerPixel();

  metadata.sizeX = (int) ifd.getImageWidth();
  metadata.sizeY = (int) ifd.getImageLength();
  metadata.rgb = samples > 1 || photo == PhotoInterp.RGB;
  metadata.interleaved = false;
  metadata.sizeC = metadata.rgb ? samples : 1;
  metadata.pixelType = ifd.getPixelType();

  // A UINT32 value generally indicates a missing SampleFormat tag in LSM.
  if (metadata.pixelType == FormatTools.UINT32) {
    metadata.pixelType = FormatTools.FLOAT;
  }

  metadata.imageCount = ifds.size();
  metadata.sizeZ = metadata.imageCount;
  metadata.sizeT = 1;
}

private String createImageName(int series) {
  String imageName = getLSMFileFromSeries(series);

  int extensionIndex = imageName.lastIndexOf('.');
  if (extensionIndex >= 0) {
    imageName = imageName.substring(0, extensionIndex);
  }

  int separatorIndex = imageName.lastIndexOf(File.separator);
  if (separatorIndex >= 0) {
    imageName = imageName.substring(separatorIndex + 1);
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

private MetadataOffsets readCzMetadata(
  RandomAccessInputStream ras, CoreMetadata metadata, int series,
  MetadataStore store)
  throws IOException, FormatException
{
  MetadataOffsets offsets = new MetadataOffsets();

  readDimensionsAndDataType(ras, metadata);

  if (isFullMetadata()) {
    readSpatialMetadata(ras);
  }
  else {
    ras.seek(88);
  }

  readScanType(ras, metadata);
  normalizeDimensions(metadata, ifdsList.get(series).size());

  channelColor = new Color[getSizeC()];

  if (isFullMetadata()) {
    readOptionalHeaderMetadata(ras, offsets, series, store);
  }
  else {
    ras.skipBytes(182);
  }

  configureSplitPlanes(metadata);
  readModuloDimensions(ras, metadata);

  if (isFullMetadata()) {
    readReferencedStructureOffsets(ras, offsets);
  }

  return offsets;
}

private void readDimensionsAndDataType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  ras.seek(16);
  metadata.sizeZ = ras.readInt();
  ras.skipBytes(4);
  metadata.sizeT = ras.readInt();

  int dataType = ras.readInt();
  addSeriesMeta("DataType", getDataTypeDescription(dataType));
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
  return stream.readDouble() * 1_000_000;
}

private void readScanType(
  RandomAccessInputStream ras, CoreMetadata metadata) throws IOException
{
  ScanType scanType = ScanType.fromCode(ras.readShort());
  addSeriesMeta("ScanType", scanType.description);
  metadata.dimensionOrder = scanType.dimensionOrder;
}

private void normalizeDimensions(CoreMetadata metadata, int ifdCount) {
  metadata.indexed = lut != null && lut[getSeries()] != null;
  if (metadata.indexed) {
    metadata.rgb = false;
  }

  if (getSizeC() == 0) {
    metadata.sizeC = 1;
  }

  if (isRGB()) {
    metadata.dimensionOrder =
      metadata.dimensionOrder.replace("C", "").replace("XY", "XYC");
  }

  int effectiveChannels = getEffectiveSizeC();
  metadata.imageCount = getSizeZ() * getSizeT();
  if (effectiveChannels > 0) {
    metadata.imageCount *= effectiveChannels;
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

private void readOptionalHeaderMetadata(
  RandomAccessInputStream ras, MetadataOffsets offsets, int series,
  MetadataStore store)
  throws IOException, FormatException
{
  addSeriesMeta(
    "SpectralScan",
    ras.readShort() == 1
      ? "acquired with spectral scan"
      : "no spectral scan");

  addSeriesMeta("DataType2", getSecondaryDataTypeDescription(ras.readInt()));

  long[] overlayOffsets = new long[OVERLAY_KEYS.length];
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
      parseOverlays(series, overlayOffsets[i], OVERLAY_KEYS[i], store);
    }
  }

  addSeriesMeta("ToolbarFlags", ras.readInt());
  offsets.channelWavelength = ras.readInt();
  ras.skipBytes(64);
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
  // The LSM 6.0 layout contains 16 integers before the tile offset.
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
    String channelID =
      MetadataTools.createLSID("Channel", series, channel);
    store.setChannelID(channelID, series, channel);
  }
}

private void readReferencedStructureOffsets(
  RandomAccessInputStream ras, MetadataOffsets offsets) throws IOException
{
  ras.skipBytes(52);
  offsets.tilePosition = ras.readInt();

  ras.skipBytes(36);
  offsets.position = ras.readInt();

  addSeriesMeta("DimensionZ", getSizeZ());
  addSeriesMeta("DimensionChannels", getSizeC());
  addSeriesMeta("DimensionM", dimensionM);
  addSeriesMeta("DimensionP", dimensionP);
}

private void readReferencedMetadata(
  MetadataOffsets offsets, int series, MetadataStore store)
  throws IOException, FormatException
{
  prepareCoordinateLists();
  readPositions(offsets.position, false);
  readPositions(offsets.tilePosition, true);
  readApplicationTags(offsets.applicationTag);
  readChannelMetadata(offsets.channelColors, series);
  readTimeStamps(offsets.timeStamp);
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
    double x = originX + readMicrons(in);
    double y = originY + readMicrons(in);
    double z = originZ + readMicrons(in);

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

private void readApplicationTags(long offset) throws IOException {
  if (offset != 0) {
    in.seek(offset);
    parseApplicationTags();
  }
}

private void readChannelMetadata(long offset, int series)
  throws IOException
{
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
  lut[getSeries()] = new byte[getSizeC() * 3][256];
  core.get(getSeries()).indexed = true;

  for (int channel = 0; channel < getSizeC(); channel++) {
    if (channel >= channelColor.length) {
      continue;
    }

    int colorValue = in.readInt();
    int red = colorValue & 0xff;
    int green = colorValue >> 8 & 0xff;
    int blue = colorValue >> 16 & 0xff;

    if (red == 0 && green == 0 && blue == 0) {
      Color fallback = getFallbackChannelColor(channel);
      red = fallback.getRed();
      green = fallback.getGreen();
      blue = fallback.getBlue();
    }

    channelColor[channel] = new Color(red, green, blue, 255);
    populateChannelLut(channel, red, green, blue);
  }
}

private Color getFallbackChannelColor(int channel) {
  if (channel > 0 && isSIM && channelColor[channel - 1] != null) {
    return channelColor[channel - 1];
  }
  return Color.WHITE;
}

private void populateChannelLut(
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
  int eventCount = readSafeEventCount();

  for (int i = 0; i < eventCount; i++) {
    if (in.getFilePointer() + 16 > in.length()) {
      break;
    }
    if (!readEvent()) {
      break;
    }
  }
}

private int readSafeEventCount() throws IOException {
  int firstCount = in.readInt();
  in.seek(in.getFilePointer() - 4);

  in.order(!in.isLittleEndian());
  int secondCount = in.readInt();
  in.order(!in.isLittleEndian());

  int count = firstCount < 0
    ? secondCount
    : (int) Math.min(firstCount, secondCount);

  return count > 65_535 ? 0 : count;
}

private boolean readEvent() throws IOException {
  int size = in.readInt();
  double eventTime = in.readDouble();
  int eventType = in.readInt();

  addSeriesMetaList("Event Time", eventTime);
  addSeriesMetaList("Event Type", eventType);

  long descriptionStart = in.getFilePointer();
  int descriptionLength = Math.max(0, Math.min(size - 16, 65_536));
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
  resetMetadataBlockCounters();

  List<SubBlock> blocks = readMetadataBlocks();
  List<SubBlock> nonAcquiredBlocks = filterAcquiredBlocks(blocks);

  validateBlockRelationships(blocks, nonAcquiredBlocks);

  for (SubBlock block : blocks) {
    if (block.acquire) {
      populateMetadataStore(block, store, series);
    }
  }
  for (SubBlock block : nonAcquiredBlocks) {
    populateMetadataStore(block, store, series);
  }
}

private void resetMetadataBlockCounters() {
  nextLaser = 0;
  nextDetector = 0;
  nextFilter = 0;
  nextDichroicChannel = 0;
  nextDichroic = 0;
  nextDetectChannel = 0;
  nextIllumChannel = 0;
}

private List<SubBlock> readMetadataBlocks() throws IOException {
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
      validateDetectionChannel(
        blocks, nonAcquiredBlocks, i, block);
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
  List<SubBlock> blocks, List<SubBlock> nonAcquiredBlocks,
  int index, SubBlock block)
{
  if (index == 0) {
    return;
  }

  SubBlock previous = blocks.get(index - 1);
  if (!(previous instanceof Track) &&
    !(previous instanceof DetectionChannel))
  {
    block.acquire = false;
    nonAcquiredBlocks.add(block);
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
    populatePlaneTime(
      store, series, plane, zct[2], stampIndex, firstStamp);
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
  MetadataStore store, int series, int plane, int time,
  int stampIndex, double firstStamp)
{
  if (getSizeT() <= 1 ||
    time >= timestamps.size() - stampIndex)
  {
    return;
  }

  double timestamp = timestamps.get(stampIndex + time);
  store.setPlaneDeltaT(
    new Time(timestamp - firstStamp, UNITS.SECOND),
    series, plane);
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
  MetadataStore store, Double value, int series, int plane)
{
  Length position = value == null
    ? null
    : new Length(value, UNITS.REFERENCEFRAME);
  store.setPlanePositionX(position, series, plane);
}

private void setPlanePositionY(
  MetadataStore store, Double value, int series, int plane)
{
  Length position = value == null
    ? null
    : new Length(value, UNITS.REFERENCEFRAME);
  store.setPlanePositionY(position, series, plane);
}

private void setPlanePositionZ(
  MetadataStore store, Double value, int series, int plane)
{
  Length position = value == null
    ? null
    : new Length(value, UNITS.REFERENCEFRAME);
  store.setPlanePositionZ(position, series, plane);
}

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private static final String[] OVERLAY_KEYS = {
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

private static final class MetadataOffsets {
  private long channelColors;
  private long timeStamp;
  private long eventList;
  private long scanInformation;
  private long channelWavelength;
  private long applicationTag;
  private long tilePosition;
  private long position;
}

private enum ScanType {
  XYZ(0, "x-y-z scan", "XYZCT"),
  Z_SCAN(1, "z scan (x-z plane)", "XYZCT"),
  LINE_SCAN(2, "line scan", "XYZCT"),
  TIME_SERIES_XY(3, "time series x-y", "XYTCZ"),
  TIME_SERIES_XZ(4, "time series x-z", "XYZTC"),
  MEAN_OF_ROIS(5, "time series 'Mean of ROIs'", "XYTCZ"),
  TIME_SERIES_XYZ(6, "time series x-y-z", "XYZTC"),
  SPLINE(7, "spline scan", "XYCTZ"),
  SPLINE_XZ(8, "spline scan x-z", "XYCZT"),
  TIME_SERIES_SPLINE_XZ(
    9, "time series spline plane x-z", "XYTCZ"),
  POINT_MODE(10, "point mode", "XYZCT");

  private final int code;
  private final String description;
  private final String dimensionOrder;

  ScanType(int code, String description, String dimensionOrder) {
    this.code = code;
    this.description = description;
    this.dimensionOrder = dimensionOrder;
  }

  private static ScanType fromCode(int code) {
    for (ScanType scanType : values()) {
      if (scanType.code == code) {
        return scanType;
      }
    }
    return XYZ;
  }
}