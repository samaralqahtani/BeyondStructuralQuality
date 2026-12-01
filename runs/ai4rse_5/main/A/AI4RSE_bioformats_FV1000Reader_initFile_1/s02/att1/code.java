protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  parser.setCommentDelimiter(null);
  isOIB = checkSuffix(id, OIB_SUFFIX);

  if (isOIB) {
    initPOIService();
  }
  else if (!checkSuffix(id, OIF_SUFFIX)) {
    currentId = findOIFFile(id);
    initFile(currentId);
    return;
  }

  final boolean mappedOIF =
    !isOIB && !new File(id).getAbsoluteFile().exists();

  initializeCollections();

  String oifName = isOIB ? mapOIBFiles() : currentId;
  String oifPath = getOifPath(oifName, mappedOIF);
  String path = isOIB ? "" : getParentPath(oifPath);

  oifName = resolveOifName(oifName);

  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];

  IniList oif = getIniFile(oifName);
  parseSaveInfo(oif, path);

  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseAxisParameters(oif);
  parseReferenceImageParameters(oif);
  parseLaserParameters(oif);

  if (isFullMetadata()) {
    parseChannelMetadata(oif);
    metadata.putAll(oif.flattenIntoHashMap());
  }

  LOGGER.info("Initializing helper readers");

  initializePreviewSeries();

  CoreMetadata primary = core.get(0);
  primary.imageCount = filenames.size();
  primary.dimensionOrder = "XY";

  tiffs = new ArrayList<String>(getImageCount());
  thumbReader = new BMPReader();
  initializeThumbnailPath(path);

  LOGGER.info("Reading additional metadata");

  PtyResult ptyResult = readPtyFiles(path, mappedOIF, primary);
  addPtyMetadata(ptyResult.values, ptyResult.baseKeys);

  if (tiffs.size() != getImageCount()) {
    primary.imageCount = tiffs.size();
  }

  collectUsedFiles(id, oifName, ptyResult.tiffPath, mappedOIF);

  LOGGER.info("Populating metadata");

  populateCoreDimensions(primary);
  initializeThumbnailMetadata();
  initializeLookupTable();
  initializeTiffMetadata();

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateImageMetadata(store);

  if (isFullMetadata()) {
    populateMetadataStore(store, path);
  }
}

private void initializeCollections() {
  wavelengths = new ArrayList<Double>();
  illuminations = new ArrayList<String>();
  channels = new ArrayList<ChannelData>();
  planes = new ArrayList<PlaneData>();
  previewNames = new ArrayList<String>();
}

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private String getOifPath(String oifName, boolean mappedOIF) {
  if (mappedOIF) {
    return getParentPath(oifName);
  }
  return new Location(oifName).getAbsoluteFile().getAbsolutePath();
}

private String getParentPath(String file) {
  int separator = file.lastIndexOf(File.separator);
  return separator < 0 ? "" : file.substring(0, separator + 1);
}

private String resolveOifName(String oifName) {
  try {
    RandomAccessInputStream stream = getFile(oifName);
    if (stream != null) {
      stream.close();
    }
    return oifName;
  }
  catch (IOException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
  catch (FormatException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
}

private void parseSaveInfo(IniList ini, String path)
  throws FormatException, IOException
{
  IniTable saveInfo = ini.getTable("ProfileSaveInfo");
  if (saveInfo == null) {
    return;
  }

  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  String[] keys =
    saveInfo.keySet().toArray(new String[saveInfo.size()]);

  for (String key : keys) {
    String value = sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isImageIniFile(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiFile(key, value)) {
      addRoiFile(key, value);
    }
    else if ("PtyFileNameS".equals(key)) {
      ptyStart = value;
    }
    else if ("PtyFileNameE".equals(key)) {
      ptyEnd = value;
    }
    else if ("PtyFileNameT2".equals(key)) {
      ptyPattern = value;
    }
    else if (key.indexOf("Thumb") >= 0) {
      if (thumbId == null) {
        thumbId = value.trim();
      }
    }
    else if (key.startsWith("LutFileName")) {
      lutNames.add(path + value);
    }
    else if (isPreviewName(value)) {
      addPreviewFile(key, path + value.trim(), sortedPreviews);
    }
  }

  previewNames.addAll(sortedPreviews.values());
}

private boolean isImageIniFile(String key, String value) {
  return key.startsWith("IniFileName") &&
    key.indexOf("Thumb") < 0 &&
    !isPreviewName(value);
}

private boolean isRoiFile(String key, String value) {
  return key.startsWith("RoiFileName") &&
    key.indexOf("Thumb") < 0 &&
    !isPreviewName(value);
}

private void addRoiFile(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Invalid ROI file index: {}", key);
  }
}

private void addPreviewFile(
  String key,
  String file,
  SortedMap<Integer, String> sortedPreviews)
{
  try {
    RandomAccessInputStream stream = getFile(file);
    if (stream == null) {
      return;
    }
    stream.close();

    Integer index = getPreviewNameIndex(key);
    if (index == null) {
      previewNames.add(file);
    }
    else {
      sortedPreviews.put(index, file);
    }
  }
  catch (FormatException e) {
    LOGGER.debug("Preview file not found", e);
  }
  catch (IOException e) {
    LOGGER.debug("Preview file not found", e);
  }
}

private void parseAxisParameters(IniList ini) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    IniTable parameters =
      ini.getTable("Axis " + i + " Parameters Common");

    code[i] = parameters.get("AxisCode");
    size[i] = parameters.get("MaxSize");

    double end = DataTools.parseDouble(parameters.get("EndPosition"));
    double start = DataTools.parseDouble(parameters.get("StartPosition"));
    pixelSize[i] = end - start;
  }
}

private void parseReferenceImageParameters(IniList ini) {
  IniTable parameters = ini.getTable("Reference Image Parameter");

  imageDepth = Integer.parseInt(parameters.get("ImageDepth"));
  pixelSizeX = parameters.get("WidthConvertValue");
  pixelSizeY = parameters.get("HeightConvertValue");

  String bitCount = parameters.get("ValidBitCounts");
  if (bitCount != null) {
    validBits = Integer.parseInt(bitCount);
  }
}

private void parseLaserParameters(IniList ini) {
  for (int index = 0; ; index++) {
    IniTable laser = ini.getTable("Laser " + index + " Parameters");
    if (laser == null) {
      return;
    }

    if ("1".equals(laser.get("Laser Enable"))) {
      wavelengths.add(
        DataTools.parseDouble(laser.get("LaserWavelength")));
    }

    creationDate = laser.get("ImageCaputreDate");
    if (creationDate == null) {
      creationDate = laser.get("ImageCaptureDate");
    }
  }
}

private void parseChannelMetadata(IniList ini) {
  parseGuiChannels(ini);
  parseIlluminations(ini);
}

private void parseGuiChannels(IniList ini) {
  for (int index = 1; ; index++) {
    IniTable parameters =
      ini.getTable("GUI Channel " + index + " Parameters");

    if (parameters == null) {
      return;
    }

    ChannelData channel = new ChannelData();
    channel.gain =
      DataTools.parseDouble(parameters.get("AnalogPMTGain"));
    channel.voltage =
      DataTools.parseDouble(parameters.get("AnalogPMTVoltage"));
    channel.barrierFilter =
      channel.getFilter(parameters.get("BF Name"));
    channel.active =
      Integer.parseInt(parameters.get("CH Activate")) != 0;
    channel.name = parameters.get("CH Name");
    channel.dyeName = parameters.get("DyeName");
    channel.emissionFilter =
      channel.getFilter(parameters.get("EmissionDM Name"));
    channel.emWave =
      DataTools.parseDouble(parameters.get("EmissionWavelength"));
    channel.excitationFilter =
      channel.getFilter(parameters.get("ExcitationDM Name"));
    channel.exWave =
      DataTools.parseDouble(parameters.get("ExcitationWavelength"));

    channels.add(channel);
  }
}

private void parseIlluminations(IniList ini) {
  for (int index = 1; ; index++) {
    IniTable parameters =
      ini.getTable("Channel " + index + " Parameters");

    if (parameters == null) {
      return;
    }

    illuminations.add(
      normalizeIllumination(parameters.get("LightType")));
  }
}

private String normalizeIllumination(String illumination) {
  if (illumination == null) {
    return null;
  }

  illumination = illumination.toLowerCase();
  if (illumination.indexOf("fluorescence") >= 0) {
    return "Epifluorescence";
  }
  if (illumination.indexOf("transmitted") >= 0) {
    return "Transmitted";
  }
  return null;
}

private void initializePreviewSeries()
  throws FormatException, IOException
{
  List<String> tiffPreviews = new ArrayList<String>();
  for (String preview : previewNames) {
    String converted = replaceExtension(preview, "pty", "tif");
    if (converted.endsWith(".tif")) {
      tiffPreviews.add(converted);
    }
  }

  previewNames = tiffPreviews;
  if (previewNames.isEmpty()) {
    return;
  }

  core.clear();
  core.add(new CoreMetadata());
  core.add(new CoreMetadata());

  CoreMetadata previewMetadata = core.get(1);
  IFDList lastIfds = null;

  for (String previewName : previewNames) {
    RandomAccessInputStream stream = getFile(previewName);
    try {
      TiffParser parser = new TiffParser(stream);
      lastIfds = parser.getMainIFDs();
      previewMetadata.imageCount += lastIfds.size();
    }
    finally {
      stream.close();
    }
  }

  if (lastIfds == null || lastIfds.isEmpty()) {
    return;
  }

  IFD first = lastIfds.get(0);
  previewMetadata.sizeX = (int) first.getImageWidth();
  previewMetadata.sizeY = (int) first.getImageLength();
  previewMetadata.sizeZ = 1;
  previewMetadata.sizeT = 1;
  previewMetadata.sizeC = previewMetadata.imageCount;
  previewMetadata.rgb = false;
  previewMetadata.pixelType =
    FormatTools.pixelTypeFromBytes(
      bytesPerPixel(first.getBitsPerSample()[0]), false, false);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private int bytesPerPixel(int bits) {
  return (bits + 7) / 8;
}

private void initializeThumbnailPath(String path) {
  if (thumbId == null) {
    return;
  }

  thumbId = replaceExtension(thumbId, "pty", "bmp");
  thumbId = sanitizeFile(thumbId, path);
}

private PtyResult readPtyFiles(
  String path,
  boolean mappedOIF,
  CoreMetadata metadata)
  throws FormatException, IOException
{
  PtyResult result = new PtyResult();
  int fileIndex = 0;

  for (int image = 0; image < getImageCount(); image++, fileIndex++) {
    String file = getIndexedFilename(fileIndex);
    while (file == null) {
      file = getIndexedFilename(++fileIndex);
    }

    file = sanitizeFile(file, path);
    result.tiffPath = getTiffPath(file);

    PtyLocation location =
      resolvePtyLocation(file, result.tiffPath, mappedOIF);
    result.tiffPath = location.tiffPath;

    if (location.directTiff != null) {
      tiffs.add(image, location.directTiff);
      continue;
    }

    IniList pty = getIniFile(location.ptyFile);
    addTiffFile(pty, result.tiffPath, image);

    PlaneData plane = parsePlaneData(pty, metadata);
    metadata.bitsPerPixel = validBits;
    planes.add(plane);

    parseAcquisitionParameters(pty, metadata);

    if (isFullMetadata()) {
      collectPtyMetadata(pty, image, result);
    }
  }

  return result;
}

private String getIndexedFilename(int index) {
  return filenames.get(index);
}

private String getTiffPath(String file) {
  int separator = file.lastIndexOf(File.separator);
  return separator < 0 ? file : file.substring(0, separator);
}

private PtyLocation resolvePtyLocation(
  String file,
  String tiffPath,
  boolean mappedOIF)
{
  Location ptyFile = new Location(file);

  if (isOIB || ptyFile.exists()) {
    return new PtyLocation(
      isOIB ? file : ptyFile.getAbsolutePath(), tiffPath, null);
  }

  LOGGER.warn(
    "Could not find .pty file ({}); guessing at the corresponding TIFF file.",
    file);

  Location tiffFile =
    new Location(replaceExtension(file, "pty", "tif"));

  if (tiffFile.exists()) {
    return new PtyLocation(
      file, tiffPath, tiffFile.getAbsolutePath());
  }

  if (tiffFile.getParentFile().exists()) {
    return new PtyLocation(file, tiffPath, null);
  }

  String realOifName = new Location(currentId).getName();
  String basePath = tiffFile.getParentFile().getParent();

  if (mappedOIF) {
    String mappedPath =
      basePath + File.separator + realOifName + ".files";
    Location relocated =
      new Location(mappedPath, ptyFile.getName());
    return new PtyLocation(
      relocated.getAbsolutePath(), mappedPath, null);
  }

  Location directory =
    new Location(basePath, realOifName + ".files");
  Location relocated =
    new Location(directory, ptyFile.getName());

  return new PtyLocation(
    relocated.getAbsolutePath(), directory.getAbsolutePath(), null);
}

private void addTiffFile(IniList pty, String tiffPath, int image) {
  IniTable fileInfo = pty.getTable("File Info");
  String dataName = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(dataName)) {
    return;
  }

  while (dataName.indexOf("GST") >= 0) {
    dataName = removeGST(dataName);
  }

  String tiff;
  if (isOIB) {
    tiff = tiffPath + File.separator + dataName;
  }
  else {
    tiff = new Location(tiffPath, dataName).getAbsolutePath();
  }

  tiffs.add(image, replaceExtension(tiff, "pty", "tif"));
}

private PlaneData parsePlaneData(IniList pty, CoreMetadata metadata) {
  PlaneData plane = new PlaneData();

  for (int dimension = 0; dimension < NUM_DIMENSIONS; dimension++) {
    IniTable axis =
      pty.getTable("Axis " + dimension + " Parameters");

    if (axis == null) {
      break;
    }

    boolean active = Integer.parseInt(axis.get("Number")) > 1;
    addDimensionOrder(metadata, dimension, active);
    setPlanePosition(plane, axis, dimension);
  }

  return plane;
}

private void addDimensionOrder(
  CoreMetadata metadata,
  int dimension,
  boolean active)
{
  if (!active) {
    return;
  }

  if (dimension == 2) {
    appendDimension(metadata, 'C');
  }
  else if (dimension == 3) {
    appendDimension(metadata, 'Z');
  }
  else if (dimension == 4) {
    appendDimension(metadata, 'T');
  }
}

private void appendDimension(CoreMetadata metadata, char dimension) {
  if (metadata.dimensionOrder.indexOf(dimension) < 0) {
    metadata.dimensionOrder += dimension;
  }
}

private void setPlanePosition(
  PlaneData plane,
  IniTable axis,
  int dimension)
{
  if (dimension == 3) {
    plane.positionZ = referenceFrameLength(
      axis.get("AbsPositionValue"));
  }
  else if (dimension == 4) {
    plane.deltaT =
      Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
  }
  else if (dimension == 7) {
    plane.positionX =
      optionalReferenceFrameLength(axis.get("AbsPositionValueX"));
    plane.positionY =
      optionalReferenceFrameLength(axis.get("AbsPositionValueY"));
  }
}

private Length referenceFrameLength(String value) {
  return new Length(Double.valueOf(value), UNITS.REFERENCEFRAME);
}

private Length optionalReferenceFrameLength(String value) {
  if (value == null) {
    return null;
  }

  try {
    return referenceFrameLength(value);
  }
  catch (NumberFormatException e) {
    return null;
  }
}

private void parseAcquisitionParameters(
  IniList pty,
  CoreMetadata metadata)
{
  IniTable acquisition =
    pty.getTable("Acquisition Parameters Common");

  if (acquisition == null) {
    return;
  }

  magnification = acquisition.get("Magnification");
  lensNA = acquisition.get("ObjectiveLens NAValue");
  objectiveName = acquisition.get("ObjectiveLens Name");
  workingDistance = acquisition.get("ObjectiveLens WDValue");
  pinholeSize = acquisition.get("PinholeDiameter");

  String bitCount = acquisition.get("ValidBitCounts");
  if (bitCount != null) {
    metadata.bitsPerPixel = Integer.parseInt(bitCount);
  }
}

private void collectPtyMetadata(
  IniList pty,
  int image,
  PtyResult result)
{
  for (IniTable table : pty) {
    String[] keys =
      table.keySet().toArray(new String[table.size()]);

    for (String key : keys) {
      result.values.put(
        imageMetadataKey(image, key), table.get(key));

      if (!result.baseKeys.contains(key)) {
        result.baseKeys.add(key);
      }
    }
  }
}

private String imageMetadataKey(int image, String key) {
  return "Image " + image + " : " + key;
}

private void addPtyMetadata(
  Map<String, String> values,
  List<String> baseKeys)
{
  for (String key : baseKeys) {
    if ("DataName".equals(key) || key.indexOf("FileName") >= 0) {
      break;
    }

    String first = values.get(imageMetadataKey(0, key));
    if (isCommonMetadataValue(values, key, first)) {
      addGlobalMeta(key, first);
    }
    else {
      for (int image = 0; image < getImageCount(); image++) {
        String imageKey = imageMetadataKey(image, key);
        addGlobalMeta(imageKey, values.get(imageKey));
      }
    }
  }
}

private boolean isCommonMetadataValue(
  Map<String, String> values,
  String key,
  String first)
{
  for (int image = 1; image < getImageCount(); image++) {
    String value = values.get(imageMetadataKey(image, key));
    if (first == null ? value != null : !first.equals(value)) {
      return false;
    }
  }
  return true;
}

private void collectUsedFiles(
  String id,
  String oifName,
  String tiffPath,
  boolean mappedOIF)
  throws FormatException
{
  usedFiles = new ArrayList<String>();
  if (tiffPath == null) {
    return;
  }

  usedFiles.add(isOIB ? id : oifName);
  if (isOIB) {
    return;
  }

  Location directory = new Location(tiffPath);
  if (!mappedOIF && !directory.exists()) {
    throw new FormatException(
      "Required directory " + tiffPath + " was not found.");
  }

  String[] files = mappedOIF ?
    Location.getIdMap().keySet().toArray(new String[0]) :
    directory.list(true);

  if (files == null) {
    return;
  }

  for (String file : files) {
    if (mappedOIF) {
      usedFiles.add(file);
    }
    else {
      addUsedFile(tiffPath, file);
    }
  }
}

private void addUsedFile(String directory, String file) {
  String path = new Location(directory, file).getAbsolutePath();
  String lowerCasePath = path.toLowerCase();

  if (hasAssociatedFileExtension(lowerCasePath)) {
    usedFiles.add(path);
  }
}

private boolean hasAssociatedFileExtension(String path) {
  return path.endsWith(".tif") ||
    path.endsWith(".pty") ||
    path.endsWith(".roi") ||
    path.endsWith(".lut") ||
    path.endsWith(".bmp");
}

private void populateCoreDimensions(CoreMetadata metadata) {
  int realChannels = 0;

  for (int dimension = 0; dimension < NUM_DIMENSIONS; dimension++) {
    int axisSize = Integer.parseInt(size[dimension]);
    if (pixelSize[dimension] == null) {
      pixelSize[dimension] = 1.0;
    }

    realChannels =
      applyAxisDimension(metadata, dimension, axisSize, realChannels);
  }

  defaultMissingDimensions(metadata);
  reconcileImageCount(metadata);
  completeDimensionOrder(metadata);

  metadata.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private int applyAxisDimension(
  CoreMetadata metadata,
  int dimension,
  int axisSize,
  int realChannels)
{
  String axisCode = code[dimension];

  if ("X".equals(axisCode)) {
    metadata.sizeX = axisSize;
  }
  else if ("Y".equals(axisCode) && axisSize > 1) {
    metadata.sizeY = axisSize;
  }
  else if ("Z".equals(axisCode)) {
    applyZDimension(metadata, dimension, axisSize);
  }
  else if ("T".equals(axisCode)) {
    applyTDimension(metadata, dimension, axisSize);
  }
  else if (axisSize > 0) {
    metadata.sizeC =
      metadata.sizeC == 0 ? axisSize : metadata.sizeC * axisSize;

    if ("C".equals(axisCode)) {
      realChannels = axisSize;
    }
  }

  return realChannels;
}

private void applyZDimension(
  CoreMetadata metadata,
  int dimension,
  int axisSize)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeZ = axisSize;
  if (getSizeZ() > 1) {
    pixelSizeZ = Math.abs(
      (pixelSize[dimension].doubleValue() / (getSizeZ() - 1)) / 1000);
  }
}

private void applyTDimension(
  CoreMetadata metadata,
  int dimension,
  int axisSize)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeT = axisSize;
  if (getSizeT() > 1) {
    pixelSizeT = Math.abs(
      (pixelSize[dimension].doubleValue() / (getSizeT() - 1)) / 1000);
  }
}

private void defaultMissingDimensions(CoreMetadata metadata) {
  if (getSizeZ() == 0) {
    metadata.sizeZ = 1;
  }
  if (getSizeC() == 0) {
    metadata.sizeC = 1;
  }
  if (getSizeT() == 0) {
    metadata.sizeT = 1;
  }
}

private void reconcileImageCount(CoreMetadata metadata) {
  if (getImageCount() == getSizeC() && getSizeY() == 1) {
    metadata.imageCount *= getSizeZ() * getSizeT();
  }
  else if (getImageCount() == getSizeC()) {
    metadata.sizeZ = 1;
    metadata.sizeT = 1;
  }

  int expected = getSizeZ() * getSizeT() * getSizeC();
  if (expected != getImageCount()) {
    int difference = expected - getImageCount();

    if (difference == previewNames.size() || difference < 0) {
      difference /= getSizeC();
      if (getSizeT() > 1 && getSizeZ() == 1) {
        metadata.sizeT -= difference;
      }
      else if (getSizeZ() > 1 && getSizeT() == 1) {
        metadata.sizeZ -= difference;
      }
    }
    else {
      metadata.imageCount += difference;
    }
  }
}

private void completeDimensionOrder(CoreMetadata metadata) {
  if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
    appendDimension(metadata, 'C');
  }

  appendDimension(metadata, 'Z');
  appendDimension(metadata, 'C');
  appendDimension(metadata, 'T');
}

private void initializeThumbnailMetadata() {
  if (thumbId == null) {
    return;
  }

  RandomAccessInputStream stream = null;
  boolean mapped = false;

  try {
    stream = getFile(thumbId);
    if (stream == null) {
      return;
    }

    byte[] bytes = new byte[(int) stream.length()];
    stream.read(bytes);

    Location.mapFile("thumbnail.bmp", new ByteArrayHandle(bytes));
    mapped = true;
    thumbReader.setId("thumbnail.bmp");

    for (int series = 0; series < getSeriesCount(); series++) {
      core.get(series).thumbSizeX = thumbReader.getSizeX();
      core.get(series).thumbSizeY = thumbReader.getSizeY();
    }
  }
  catch (IOException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
  catch (FormatException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
  finally {
    closeQuietly(stream);

    try {
      thumbReader.close();
    }
    catch (IOException e) {
      LOGGER.debug("Could not close thumbnail reader", e);
    }

    if (mapped) {
      Location.mapFile("thumbnail.bmp", null);
    }
  }
}

private void initializeLookupTable() {
  lut = new short[getSizeC()][3][65536];

  int count = (int) Math.min(getSizeC(), lutNames.size());
  for (int channel = 0; channel < count; channel++) {
    if (!readLookupTable(channel, lutNames.get(channel))) {
      lut = null;
      return;
    }
  }
}

private boolean readLookupTable(int channel, String file) {
  RandomAccessInputStream stream = null;

  try {
    stream = getFile(file);
    byte[] buffer = new byte[65536 * 4];

    stream.seek(stream.length() - buffer.length);
    stream.read(buffer);

    for (int offset = 0; offset < buffer.length; offset += 4) {
      int index = offset / 4;
      lut[channel][0][index] =
        (short) ((buffer[offset + 2] & 0xff) * 257);
      lut[channel][1][index] =
        (short) ((buffer[offset + 1] & 0xff) * 257);
      lut[channel][2][index] =
        (short) ((buffer[offset] & 0xff) * 257);
    }

    return true;
  }
  catch (IOException e) {
    LOGGER.debug("Could not read LUT", e);
    return false;
  }
  catch (FormatException e) {
    LOGGER.debug("Could not read LUT", e);
    return false;
  }
  finally {
    closeQuietly(stream);
  }
}

private void initializeTiffMetadata()
  throws FormatException, IOException
{
  for (int series = 0; series < getSeriesCount(); series++) {
    CoreMetadata metadata = core.get(series);
    metadata.rgb = false;
    metadata.littleEndian = true;
    metadata.interleaved = false;
    metadata.metadataComplete = true;
    metadata.indexed = lut != null;
    metadata.falseColor = true;

    List<String> files = series == 0 ? tiffs : previewNames;
    for (String file : files) {
      addTiffIfds(file);
    }
  }
}

private void addTiffIfds(String file)
  throws FormatException, IOException
{
  RandomAccessInputStream stream = getFile(file);
  if (stream == null) {
    ifds.add(null);
    return;
  }

  try {
    TiffParser parser = new TiffParser(stream);
    ifds.add(parser.getMainIFDs());
  }
  finally {
    stream.close();
  }
}

private void populateImageMetadata(MetadataStore store) {
  if (creationDate != null) {
    creationDate = creationDate.replaceAll("'", "");
    creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageName("Series " + (series + 1), series);

    if (creationDate != null) {
      store.setImageAcquisitionDate(
        new Timestamp(creationDate), series);
    }
  }
}

private void closeQuietly(RandomAccessInputStream stream) {
  if (stream == null) {
    return;
  }

  try {
    stream.close();
  }
  catch (IOException e) {
    LOGGER.debug("Could not close stream", e);
  }
}

private static final class PtyResult {
  private String tiffPath;
  private final Map<String, String> values =
    new HashMap<String, String>();
  private final List<String> baseKeys =
    new ArrayList<String>();
}

private static final class PtyLocation {
  private final String ptyFile;
  private final String tiffPath;
  private final String directTiff;

  private PtyLocation(
    String ptyFile,
    String tiffPath,
    String directTiff)
  {
    this.ptyFile = ptyFile;
    this.tiffPath = tiffPath;
    this.directTiff = directTiff;
  }
}