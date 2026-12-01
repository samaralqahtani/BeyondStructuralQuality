protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  parser.setCommentDelimiter(null);
  isOIB = checkSuffix(id, OIB_SUFFIX);
  if (isOIB) {
    initPOIService();
  }

  boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
  initializeMetadataCollections();

  String oifName = resolveOifName(id);
  if (oifName == null) {
    return;
  }

  String path = getDatasetPath(oifName, mappedOIF);
  oifName = normalizeOifName(oifName);

  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];

  IniList oif = getIniFile(oifName);
  parseProfileSaveInfo(oif, path);

  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseCommonAxisParameters(oif);
  parseReferenceImageParameters(oif);
  parseLaserParameters(oif);

  if (hasExtendedMetadata()) {
    parseChannelParameters(oif);
    metadata.putAll(oif.flattenIntoHashMap());
  }

  LOGGER.info("Initializing helper readers");

  initializePreviewMetadata();

  CoreMetadata primary = core.get(0);
  primary.imageCount = filenames.size();
  tiffs = new ArrayList<String>(getImageCount());

  thumbReader = new BMPReader();
  prepareThumbnailPath(path);

  LOGGER.info("Reading additional metadata");

  PtyScanResult scan = scanPtyFiles(path, mappedOIF, primary);
  addPtyMetadata(scan);

  if (tiffs.size() != getImageCount()) {
    primary.imageCount = tiffs.size();
  }

  initializeUsedFiles(id, oifName, scan.tiffPath, mappedOIF);

  LOGGER.info("Populating metadata");

  populateCoreMetadata(primary);
  initializeThumbnail();
  initializeLookupTable();
  initializeTiffIfds();

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  normalizeCreationDate();
  populateImageMetadata(store);

  if (hasExtendedMetadata()) {
    populateMetadataStore(store, path);
  }
}

private void initializeMetadataCollections() {
  wavelengths = new ArrayList<Double>();
  illuminations = new ArrayList<String>();
  channels = new ArrayList<ChannelData>();
  planes = new ArrayList<PlaneData>();
  previewNames = new ArrayList<String>();
}

private String resolveOifName(String id)
  throws FormatException, IOException
{
  if (isOIB) {
    return mapOIBFiles();
  }

  if (!checkSuffix(id, OIF_SUFFIX)) {
    currentId = findOIFFile(id);
    initFile(currentId);
    return null;
  }

  return currentId;
}

private String getDatasetPath(String oifName, boolean mappedOIF) {
  String oifPath =
    new Location(oifName).getAbsoluteFile().getAbsolutePath();

  if (mappedOIF) {
    int separator = oifName.lastIndexOf(File.separator);
    oifPath = separator < 0 ? "" :
      oifName.substring(0, separator + 1);
  }

  if (isOIB) {
    return "";
  }

  int separator = oifPath.lastIndexOf(File.separator);
  return separator < 0 ? "" : oifPath.substring(0, separator + 1);
}

private String normalizeOifName(String oifName)
  throws FormatException, IOException
{
  try (RandomAccessInputStream stream = getFile(oifName)) {
    return oifName;
  }
  catch (IOException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
}

private void parseProfileSaveInfo(IniList oif, String path) {
  IniTable saveInfo = oif.getTable("ProfileSaveInfo");
  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  String[] keys =
    saveInfo.keySet().toArray(new String[saveInfo.size()]);

  for (String key : keys) {
    String value = sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isPrimaryFilename(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiFilename(key, value)) {
      addRoiFilename(key, value);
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

private boolean isPrimaryFilename(String key, String value) {
  return key.startsWith("IniFileName") &&
    key.indexOf("Thumb") < 0 && !isPreviewName(value);
}

private boolean isRoiFilename(String key, String value) {
  return key.startsWith("RoiFileName") &&
    key.indexOf("Thumb") < 0 && !isPreviewName(value);
}

private void addRoiFilename(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Ignoring malformed ROI filename index: {}", key);
  }
}

private void addPreviewFile(
  String key,
  String filename,
  SortedMap<Integer, String> sortedPreviews)
{
  try (RandomAccessInputStream stream = getFile(filename)) {
    if (stream == null) {
      return;
    }

    Integer index = getPreviewNameIndex(key);
    if (index == null) {
      previewNames.add(filename);
    }
    else {
      sortedPreviews.put(index, filename);
    }
  }
  catch (FormatException | IOException e) {
    LOGGER.debug("Preview file not found", e);
  }
}

private void parseCommonAxisParameters(IniList oif) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    IniTable axis =
      oif.getTable("Axis " + i + " Parameters Common");

    code[i] = axis.get("AxisCode");
    size[i] = axis.get("MaxSize");

    double end = DataTools.parseDouble(axis.get("EndPosition"));
    double start = DataTools.parseDouble(axis.get("StartPosition"));
    pixelSize[i] = end - start;
  }
}

private void parseReferenceImageParameters(IniList oif) {
  IniTable reference = oif.getTable("Reference Image Parameter");

  imageDepth = Integer.parseInt(reference.get("ImageDepth"));
  pixelSizeX = reference.get("WidthConvertValue");
  pixelSizeY = reference.get("HeightConvertValue");

  String bitCount = reference.get("ValidBitCounts");
  if (bitCount != null) {
    validBits = Integer.parseInt(bitCount);
  }
}

private void parseLaserParameters(IniList oif) {
  for (int index = 0; ; index++) {
    IniTable laser =
      oif.getTable("Laser " + index + " Parameters");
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

private boolean hasExtendedMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void parseChannelParameters(IniList oif) {
  parseGuiChannels(oif);
  parseIlluminations(oif);
}

private void parseGuiChannels(IniList oif) {
  for (int index = 1; ; index++) {
    IniTable parameters =
      oif.getTable("GUI Channel " + index + " Parameters");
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

private void parseIlluminations(IniList oif) {
  for (int index = 1; ; index++) {
    IniTable parameters =
      oif.getTable("Channel " + index + " Parameters");
    if (parameters == null) {
      return;
    }

    illuminations.add(
      normalizeIllumination(parameters.get("LightType")));
  }
}

private String normalizeIllumination(String value) {
  if (value == null) {
    return null;
  }

  String illumination = value.toLowerCase();
  if (illumination.indexOf("fluorescence") >= 0) {
    return "Epifluorescence";
  }
  if (illumination.indexOf("transmitted") >= 0) {
    return "Transmitted";
  }
  return null;
}

private void initializePreviewMetadata()
  throws FormatException, IOException
{
  if (previewNames.isEmpty()) {
    return;
  }

  List<String> filtered = new ArrayList<String>();
  for (String previewName : previewNames) {
    String filename = replaceExtension(previewName, "pty", "tif");
    if (filename.endsWith(".tif")) {
      filtered.add(filename);
    }
  }
  previewNames = filtered;

  if (previewNames.isEmpty()) {
    return;
  }

  core.clear();
  core.add(new CoreMetadata());
  core.add(new CoreMetadata());

  CoreMetadata previewMetadata = core.get(1);
  IFD firstIfd = null;

  for (String previewName : previewNames) {
    try (RandomAccessInputStream stream = getFile(previewName)) {
      IFDList previewIfds = new TiffParser(stream).getMainIFDs();
      previewMetadata.imageCount += previewIfds.size();

      if (firstIfd == null && !previewIfds.isEmpty()) {
        firstIfd = previewIfds.get(0);
      }
    }
  }

  if (firstIfd == null) {
    return;
  }

  previewMetadata.sizeX = (int) firstIfd.getImageWidth();
  previewMetadata.sizeY = (int) firstIfd.getImageLength();
  previewMetadata.sizeZ = 1;
  previewMetadata.sizeT = 1;
  previewMetadata.sizeC = previewMetadata.imageCount;
  previewMetadata.rgb = false;

  int bits = firstIfd.getBitsPerSample()[0];
  previewMetadata.pixelType =
    FormatTools.pixelTypeFromBytes((bits + 7) / 8, false, false);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private void prepareThumbnailPath(String path) {
  if (thumbId != null) {
    thumbId = replaceExtension(thumbId, "pty", "bmp");
    thumbId = sanitizeFile(thumbId, path);
  }
}

private PtyScanResult scanPtyFiles(
  String path,
  boolean mappedOIF,
  CoreMetadata primary)
  throws FormatException, IOException
{
  PtyScanResult result = new PtyScanResult();
  primary.dimensionOrder = "XY";

  for (int sourceIndex = 0, imageIndex = 0;
    imageIndex < getImageCount();
    sourceIndex++, imageIndex++)
  {
    String filename = filenames.get(sourceIndex);
    while (filename == null) {
      filename = filenames.get(++sourceIndex);
    }

    filename = sanitizeFile(filename, path);
    result.tiffPath = parentOrSelf(filename);

    Location ptyFile = new Location(filename);
    if (!isOIB && !ptyFile.exists()) {
      LOGGER.warn(
        "Could not find .pty file ({}); guessing at the " +
        "corresponding TIFF file.", filename);

      Location guessedTiff =
        new Location(replaceExtension(filename, "pty", "tif"));

      if (guessedTiff.exists()) {
        tiffs.add(imageIndex, guessedTiff.getAbsolutePath());
        continue;
      }

      if (!guessedTiff.getParentFile().exists()) {
        result.tiffPath =
          relocateMissingPty(ptyFile, guessedTiff, mappedOIF);
        ptyFile = new Location(result.tiffPath, ptyFile.getName());
        filename = ptyFile.getAbsolutePath();
      }
    }
    else if (!isOIB) {
      filename = ptyFile.getAbsolutePath();
    }

    IniList pty = getIniFile(filename);
    addTiffFile(pty, result.tiffPath, imageIndex);

    PlaneData plane = parsePlaneData(pty, primary);
    primary.bitsPerPixel = validBits;
    planes.add(plane);

    parseAcquisitionParameters(pty, primary);

    if (hasExtendedMetadata()) {
      collectPtyMetadata(pty, imageIndex, result);
    }
  }

  return result;
}

private String parentOrSelf(String filename) {
  int separator = filename.lastIndexOf(File.separator);
  return separator < 0 ? filename : filename.substring(0, separator);
}

private String relocateMissingPty(
  Location ptyFile,
  Location tiffFile,
  boolean mappedOIF)
{
  String realOifName = new Location(currentId).getName();
  String basePath = tiffFile.getParentFile().getParent();

  if (mappedOIF) {
    return basePath + File.separator + realOifName + ".files";
  }

  return new Location(basePath, realOifName + ".files")
    .getAbsolutePath();
}

private void addTiffFile(
  IniList pty,
  String tiffPath,
  int imageIndex)
{
  IniTable fileInfo = pty.getTable("File Info");
  String filename = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(filename)) {
    return;
  }

  while (filename.indexOf("GST") >= 0) {
    filename = removeGST(filename);
  }

  if (isOIB) {
    filename = tiffPath + File.separator + filename;
  }
  else {
    filename = new Location(tiffPath, filename).getAbsolutePath();
  }

  tiffs.add(
    imageIndex, replaceExtension(filename, "pty", "tif"));
}

private PlaneData parsePlaneData(
  IniList pty,
  CoreMetadata primary)
{
  PlaneData plane = new PlaneData();

  for (int dimension = 0;
    dimension < NUM_DIMENSIONS;
    dimension++)
  {
    IniTable axis =
      pty.getTable("Axis " + dimension + " Parameters");
    if (axis == null) {
      break;
    }

    boolean enabled = Integer.parseInt(axis.get("Number")) > 1;
    applyPlaneAxis(dimension, axis, enabled, primary, plane);
  }

  return plane;
}

private void applyPlaneAxis(
  int dimension,
  IniTable axis,
  boolean enabled,
  CoreMetadata primary,
  PlaneData plane)
{
  switch (dimension) {
    case 2:
      appendDimension(primary, 'C', enabled);
      break;
    case 3:
      appendDimension(primary, 'Z', enabled);
      plane.positionZ = new Length(
        Double.valueOf(axis.get("AbsPositionValue")),
        UNITS.REFERENCEFRAME);
      break;
    case 4:
      appendDimension(primary, 'T', enabled);
      plane.deltaT =
        Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
      break;
    case 7:
      plane.positionX =
        parseReferenceLength(axis.get("AbsPositionValueX"));
      plane.positionY =
        parseReferenceLength(axis.get("AbsPositionValueY"));
      break;
    default:
      break;
  }
}

private void appendDimension(
  CoreMetadata metadata,
  char dimension,
  boolean enabled)
{
  if (enabled && metadata.dimensionOrder.indexOf(dimension) < 0) {
    metadata.dimensionOrder += dimension;
  }
}

private Length parseReferenceLength(String value) {
  if (value == null) {
    return null;
  }

  try {
    return new Length(Double.valueOf(value), UNITS.REFERENCEFRAME);
  }
  catch (NumberFormatException e) {
    return null;
  }
}

private void parseAcquisitionParameters(
  IniList pty,
  CoreMetadata primary)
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
    primary.bitsPerPixel = Integer.parseInt(bitCount);
  }
}

private void collectPtyMetadata(
  IniList pty,
  int imageIndex,
  PtyScanResult result)
{
  for (IniTable table : pty) {
    String[] keys =
      table.keySet().toArray(new String[table.size()]);

    for (String key : keys) {
      result.values.put(metadataKey(imageIndex, key), table.get(key));
      if (!result.baseKeys.contains(key)) {
        result.baseKeys.add(key);
      }
    }
  }
}

private String metadataKey(int imageIndex, String key) {
  return "Image " + imageIndex + " : " + key;
}

private void addPtyMetadata(PtyScanResult result) {
  for (String key : result.baseKeys) {
    if ("DataName".equals(key) || key.indexOf("FileName") >= 0) {
      break;
    }

    String first = result.values.get(metadataKey(0, key));
    if (hasSameValueForEveryImage(key, first, result.values)) {
      addGlobalMeta(key, first);
    }
    else {
      for (int image = 0; image < getImageCount(); image++) {
        String imageKey = metadataKey(image, key);
        addGlobalMeta(imageKey, result.values.get(imageKey));
      }
    }
  }
}

private boolean hasSameValueForEveryImage(
  String key,
  String expected,
  Map<String, String> values)
{
  for (int image = 1; image < getImageCount(); image++) {
    String value = values.get(metadataKey(image, key));
    if (expected == null ? value != null : !expected.equals(value)) {
      return false;
    }
  }
  return true;
}

private void initializeUsedFiles(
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

  for (String filename : files) {
    if (mappedOIF) {
      usedFiles.add(filename);
    }
    else {
      addAssociatedFile(tiffPath, filename);
    }
  }
}

private void addAssociatedFile(String directory, String filename) {
  String path =
    new Location(directory, filename).getAbsolutePath();
  String lower = path.toLowerCase();

  if (lower.endsWith(".tif") ||
    lower.endsWith(".pty") ||
    lower.endsWith(".roi") ||
    lower.endsWith(".lut") ||
    lower.endsWith(".bmp"))
  {
    usedFiles.add(path);
  }
}

private void populateCoreMetadata(CoreMetadata primary) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    int axisSize = Integer.parseInt(size[i]);
    double axisLength = pixelSize[i] == null ? 1.0 : pixelSize[i];
    pixelSize[i] = axisLength;
    applyCoreAxis(primary, code[i], axisSize, axisLength);
  }

  setDefaultDimensions(primary);
  reconcileDimensions(primary);
  completeDimensionOrder(primary);

  primary.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void applyCoreAxis(
  CoreMetadata primary,
  String axisCode,
  int axisSize,
  double axisLength)
{
  if ("X".equals(axisCode)) {
    primary.sizeX = axisSize;
  }
  else if ("Y".equals(axisCode) && axisSize > 1) {
    primary.sizeY = axisSize;
  }
  else if ("Z".equals(axisCode)) {
    applyZAxis(primary, axisSize, axisLength);
  }
  else if ("T".equals(axisCode)) {
    applyTAxis(primary, axisSize, axisLength);
  }
  else if (axisSize > 0) {
    primary.sizeC =
      getSizeC() == 0 ? axisSize : getSizeC() * axisSize;
  }
}

private void applyZAxis(
  CoreMetadata primary,
  int axisSize,
  double axisLength)
{
  if (getSizeY() == 0) {
    primary.sizeY = axisSize;
    return;
  }

  primary.sizeZ = axisSize;
  pixelSizeZ =
    Math.abs((axisLength / (getSizeZ() - 1)) / 1000);
}

private void applyTAxis(
  CoreMetadata primary,
  int axisSize,
  double axisLength)
{
  if (getSizeY() == 0) {
    primary.sizeY = axisSize;
    return;
  }

  primary.sizeT = axisSize;
  pixelSizeT =
    Math.abs((axisLength / (getSizeT() - 1)) / 1000);
}

private void setDefaultDimensions(CoreMetadata primary) {
  if (getSizeZ() == 0) {
    primary.sizeZ = 1;
  }
  if (getSizeC() == 0) {
    primary.sizeC = 1;
  }
  if (getSizeT() == 0) {
    primary.sizeT = 1;
  }
}

private void reconcileDimensions(CoreMetadata primary) {
  if (getImageCount() == getSizeC() && getSizeY() == 1) {
    primary.imageCount *= getSizeZ() * getSizeT();
  }
  else if (getImageCount() == getSizeC()) {
    primary.sizeZ = 1;
    primary.sizeT = 1;
  }

  int expected = getSizeZ() * getSizeT() * getSizeC();
  if (expected == getImageCount()) {
    return;
  }

  int difference = expected - getImageCount();
  if (difference == previewNames.size() || difference < 0) {
    difference /= getSizeC();

    if (getSizeT() > 1 && getSizeZ() == 1) {
      primary.sizeT -= difference;
    }
    else if (getSizeZ() > 1 && getSizeT() == 1) {
      primary.sizeZ -= difference;
    }
  }
  else {
    primary.imageCount += difference;
  }
}

private void completeDimensionOrder(CoreMetadata primary) {
  if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
    appendMissingDimension(primary, 'C');
  }

  appendMissingDimension(primary, 'Z');
  appendMissingDimension(primary, 'C');
  appendMissingDimension(primary, 'T');
}

private void appendMissingDimension(
  CoreMetadata metadata,
  char dimension)
{
  if (metadata.dimensionOrder.indexOf(dimension) < 0) {
    metadata.dimensionOrder += dimension;
  }
}

private void initializeThumbnail() {
  if (thumbId == null) {
    return;
  }

  try (RandomAccessInputStream thumbnail = getFile(thumbId)) {
    if (thumbnail == null) {
      return;
    }

    byte[] bytes = new byte[(int) thumbnail.length()];
    thumbnail.read(bytes);
    Location.mapFile("thumbnail.bmp", new ByteArrayHandle(bytes));

    try {
      thumbReader.setId("thumbnail.bmp");
      for (int series = 0; series < getSeriesCount(); series++) {
        core.get(series).thumbSizeX = thumbReader.getSizeX();
        core.get(series).thumbSizeY = thumbReader.getSizeY();
      }
    }
    finally {
      thumbReader.close();
      Location.mapFile("thumbnail.bmp", null);
    }
  }
  catch (IOException | FormatException e) {
    Location.mapFile("thumbnail.bmp", null);
    LOGGER.debug("Could not read thumbnail", e);
  }
}

private void initializeLookupTable() {
  lut = new short[getSizeC()][3][65536];
  int channelCount = Math.min(getSizeC(), lutNames.size());

  for (int channel = 0; channel < channelCount; channel++) {
    try {
      readLookupTable(channel, lutNames.get(channel));
    }
    catch (IOException | FormatException e) {
      LOGGER.debug("Could not read LUT", e);
      lut = null;
      return;
    }
  }
}

private void readLookupTable(int channel, String filename)
  throws FormatException, IOException
{
  byte[] buffer = new byte[65536 * 4];

  try (RandomAccessInputStream stream = getFile(filename)) {
    stream.seek(stream.length() - buffer.length);
    stream.read(buffer);
  }

  for (int offset = 0; offset < buffer.length; offset += 4) {
    int index = offset / 4;
    lut[channel][0][index] =
      (short) ((buffer[offset + 2] & 0xff) * 257);
    lut[channel][1][index] =
      (short) ((buffer[offset + 1] & 0xff) * 257);
    lut[channel][2][index] =
      (short) ((buffer[offset] & 0xff) * 257);
  }
}

private void initializeTiffIfds()
  throws FormatException, IOException
{
  for (int series = 0; series < getSeriesCount(); series++) {
    CoreMetadata seriesMetadata = core.get(series);
    seriesMetadata.rgb = false;
    seriesMetadata.littleEndian = true;
    seriesMetadata.interleaved = false;
    seriesMetadata.metadataComplete = true;
    seriesMetadata.indexed = lut != null;
    seriesMetadata.falseColor = true;

    List<String> files = series == 0 ? tiffs : previewNames;
    for (String filename : files) {
      addTiffIfds(filename);
    }
  }
}

private void addTiffIfds(String filename)
  throws FormatException, IOException
{
  RandomAccessInputStream stream = getFile(filename);
  if (stream == null) {
    ifds.add(null);
    return;
  }

  try {
    ifds.add(new TiffParser(stream).getMainIFDs());
  }
  finally {
    stream.close();
  }
}

private void normalizeCreationDate() {
  if (creationDate != null) {
    creationDate = creationDate.replaceAll("'", "");
    creationDate = DateTools.formatDate(creationDate, DATE_FORMAT);
  }
}

private void populateImageMetadata(MetadataStore store) {
  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageName("Series " + (series + 1), series);
    if (creationDate != null) {
      store.setImageAcquisitionDate(
        new Timestamp(creationDate), series);
    }
  }
}

private static final class PtyScanResult {
  private final Map<String, String> values =
    new HashMap<String, String>();
  private final List<String> baseKeys =
    new ArrayList<String>();
  private String tiffPath;
}