protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);
  parser.setCommentDelimiter(null);

  InitContext context = initializeContext(id);
  IniList oif = getIniFile(context.oifName);

  parseOifMetadata(oif, context.path);
  initializePreviewMetadata();
  initializePrimaryMetadata();

  context.tiffPath = readPtyFiles(oif, context);
  promoteCommonPtyMetadata(context.values, context.baseKeys);
  updateImageCountFromTiffs();

  collectUsedFiles(id, context);
  populateCoreMetadata();
  initializeThumbnail(context.path);
  initializeLookupTable();
  initializeTiffIFDs();
  populateMetadata(context.path);
}

private InitContext initializeContext(String id)
  throws FormatException, IOException
{
  InitContext context = new InitContext();

  isOIB = checkSuffix(id, OIB_SUFFIX);
  if (isOIB) {
    initPOIService();
  }

  context.mappedOIF =
    !isOIB && !new File(id).getAbsoluteFile().exists();

  wavelengths = new ArrayList<Double>();
  illuminations = new ArrayList<String>();
  channels = new ArrayList<ChannelData>();
  planes = new ArrayList<PlaneData>();

  context.oifName = resolveOifName(id);

  String oifPath =
    new Location(context.oifName).getAbsoluteFile().getAbsolutePath();
  if (context.mappedOIF) {
    oifPath = parentPath(context.oifName);
  }

  context.path = isOIB ? "" : parentPath(oifPath);
  context.oifName = resolveOifCase(context.oifName);

  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];
  previewNames = new ArrayList<String>();

  return context;
}

private String resolveOifName(String id) throws FormatException, IOException {
  if (isOIB) {
    return mapOIBFiles();
  }

  if (!checkSuffix(id, OIF_SUFFIX)) {
    currentId = findOIFFile(id);
    initFile(currentId);
  }
  return currentId;
}

private String resolveOifCase(String oifName) throws FormatException {
  try {
    RandomAccessInputStream stream = getFile(oifName);
    stream.close();
    return oifName;
  }
  catch (IOException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
}

private String parentPath(String path) {
  int separator = path.lastIndexOf(File.separator);
  return separator < 0 ? "" : path.substring(0, separator + 1);
}

private void parseOifMetadata(IniList oif, String path)
  throws FormatException, IOException
{
  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  parseSaveInfo(oif.getTable("ProfileSaveInfo"), path, sortedPreviews);
  previewNames.addAll(sortedPreviews.values());

  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseCommonAxes(oif);
  parseReferenceImage(oif);
  parseLasers(oif);

  if (isFullMetadata()) {
    parseGuiChannels(oif);
    parseIlluminations(oif);
    metadata.putAll(oif.flattenIntoHashMap());
  }
}

private void parseSaveInfo(
  IniTable saveInfo,
  String path,
  SortedMap<Integer, String> sortedPreviews)
{
  String[] keys = saveInfo.keySet().toArray(new String[saveInfo.size()]);
  for (String key : keys) {
    String value = sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isImageIniKey(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiKey(key, value)) {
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
}

private boolean isImageIniKey(String key, String value) {
  return key.startsWith("IniFileName") &&
    key.indexOf("Thumb") < 0 && !isPreviewName(value);
}

private boolean isRoiKey(String key, String value) {
  return key.startsWith("RoiFileName") &&
    key.indexOf("Thumb") < 0 && !isPreviewName(value);
}

private void addRoiFilename(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Invalid ROI filename index: {}", key);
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

private void parseCommonAxes(IniList oif) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    IniTable axis = oif.getTable("Axis " + i + " Parameters Common");
    code[i] = axis.get("AxisCode");
    size[i] = axis.get("MaxSize");

    double end = DataTools.parseDouble(axis.get("EndPosition"));
    double start = DataTools.parseDouble(axis.get("StartPosition"));
    pixelSize[i] = end - start;
  }
}

private void parseReferenceImage(IniList oif) {
  IniTable reference = oif.getTable("Reference Image Parameter");
  imageDepth = Integer.parseInt(reference.get("ImageDepth"));
  pixelSizeX = reference.get("WidthConvertValue");
  pixelSizeY = reference.get("HeightConvertValue");

  String bitCount = reference.get("ValidBitCounts");
  if (bitCount != null) {
    validBits = Integer.parseInt(bitCount);
  }
}

private void parseLasers(IniList oif) {
  int index = 0;
  IniTable laser = oif.getTable("Laser " + index + " Parameters");

  while (laser != null) {
    if ("1".equals(laser.get("Laser Enable"))) {
      wavelengths.add(
        DataTools.parseDouble(laser.get("LaserWavelength")));
    }

    creationDate = laser.get("ImageCaputreDate");
    if (creationDate == null) {
      creationDate = laser.get("ImageCaptureDate");
    }

    laser = oif.getTable("Laser " + (++index) + " Parameters");
  }
}

private void parseGuiChannels(IniList oif) {
  int index = 1;
  IniTable table = oif.getTable("GUI Channel " + index + " Parameters");

  while (table != null) {
    channels.add(createChannelData(table));
    table = oif.getTable("GUI Channel " + (++index) + " Parameters");
  }
}

private ChannelData createChannelData(IniTable table) {
  ChannelData channel = new ChannelData();
  channel.gain = DataTools.parseDouble(table.get("AnalogPMTGain"));
  channel.voltage =
    DataTools.parseDouble(table.get("AnalogPMTVoltage"));
  channel.barrierFilter = channel.getFilter(table.get("BF Name"));
  channel.active = Integer.parseInt(table.get("CH Activate")) != 0;
  channel.name = table.get("CH Name");
  channel.dyeName = table.get("DyeName");
  channel.emissionFilter =
    channel.getFilter(table.get("EmissionDM Name"));
  channel.emWave =
    DataTools.parseDouble(table.get("EmissionWavelength"));
  channel.excitationFilter =
    channel.getFilter(table.get("ExcitationDM Name"));
  channel.exWave =
    DataTools.parseDouble(table.get("ExcitationWavelength"));
  return channel;
}

private void parseIlluminations(IniList oif) {
  int index = 1;
  IniTable table = oif.getTable("Channel " + index + " Parameters");

  while (table != null) {
    illuminations.add(normalizeIllumination(table.get("LightType")));
    table = oif.getTable("Channel " + (++index) + " Parameters");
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

private boolean isFullMetadata() {
  return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
}

private void initializePreviewMetadata()
  throws FormatException, IOException
{
  LOGGER.info("Initializing helper readers");

  previewNames = normalizePreviewNames(previewNames);
  if (previewNames.isEmpty()) {
    return;
  }

  core.clear();
  core.add(new CoreMetadata());
  core.add(new CoreMetadata());

  CoreMetadata previewMetadata = core.get(1);
  IFDList lastIfds = null;

  for (String previewName : previewNames) {
    try (RandomAccessInputStream stream = getFile(previewName)) {
      lastIfds = new TiffParser(stream).getMainIFDs();
      previewMetadata.imageCount += lastIfds.size();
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
  previewMetadata.pixelType = getPixelType(first);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private List<String> normalizePreviewNames(List<String> names) {
  List<String> normalized = new ArrayList<String>();
  for (String name : names) {
    String tiff = replaceExtension(name, "pty", "tif");
    if (tiff.endsWith(".tif")) {
      normalized.add(tiff);
    }
  }
  return normalized;
}

private int getPixelType(IFD ifd) throws FormatException {
  int bits = ifd.getBitsPerSample()[0];
  while (bits % 8 != 0) {
    bits++;
  }
  return FormatTools.pixelTypeFromBytes(bits / 8, false, false);
}

private void initializePrimaryMetadata() {
  CoreMetadata metadata = core.get(0);
  metadata.imageCount = filenames.size();
  metadata.dimensionOrder = "XY";

  tiffs = new ArrayList<String>(getImageCount());
  thumbReader = new BMPReader();
}

private String readPtyFiles(IniList oif, InitContext context)
  throws FormatException, IOException
{
  LOGGER.info("Reading additional metadata");

  if (thumbId != null) {
    thumbId = replaceExtension(thumbId, "pty", "bmp");
    thumbId = sanitizeFile(thumbId, context.path);
  }

  String tiffPath = null;
  int filenameIndex = 0;

  for (int imageIndex = 0;
       imageIndex < getImageCount();
       filenameIndex++, imageIndex++)
  {
    String file = filenames.get(filenameIndex);
    while (file == null) {
      file = filenames.get(++filenameIndex);
    }

    file = sanitizeFile(file, context.path);
    tiffPath = getTiffPath(file);

    PtyLocation location =
      resolvePtyLocation(file, tiffPath, context.mappedOIF);
    file = location.file;
    tiffPath = location.tiffPath;

    if (location.directTiff != null) {
      tiffs.add(imageIndex, location.directTiff);
      continue;
    }

    IniList pty = getIniFile(file);
    addTiffFile(pty, tiffPath, imageIndex);
    parsePlaneMetadata(pty, core.get(0));
    parseAcquisitionMetadata(pty, core.get(0));

    if (isFullMetadata()) {
      collectPtyMetadata(
        pty, imageIndex, context.values, context.baseKeys);
    }
  }

  return tiffPath;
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
    if (!isOIB) {
      file = ptyFile.getAbsolutePath();
    }
    return new PtyLocation(file, tiffPath, null);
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
  Location directory;

  if (mappedOIF) {
    tiffPath =
      basePath + File.separator + realOifName + ".files";
    directory = new Location(tiffPath);
  }
  else {
    directory = new Location(basePath, realOifName + ".files");
    tiffPath = directory.getAbsolutePath();
  }

  ptyFile = new Location(directory, ptyFile.getName());
  return new PtyLocation(
    ptyFile.getAbsolutePath(), tiffPath, null);
}

private void addTiffFile(
  IniList pty,
  String tiffPath,
  int imageIndex)
{
  IniTable fileInfo = pty.getTable("File Info");
  String dataName = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(dataName)) {
    return;
  }

  while (dataName.indexOf("GST") >= 0) {
    dataName = removeGST(dataName);
  }

  String file = isOIB ?
    tiffPath + File.separator + dataName :
    new Location(tiffPath, dataName).getAbsolutePath();

  tiffs.add(imageIndex, replaceExtension(file, "pty", "tif"));
}

private void parsePlaneMetadata(IniList pty, CoreMetadata metadata) {
  PlaneData plane = new PlaneData();

  for (int dimension = 0; dimension < NUM_DIMENSIONS; dimension++) {
    IniTable axis =
      pty.getTable("Axis " + dimension + " Parameters");
    if (axis == null) {
      break;
    }

    boolean active = Integer.parseInt(axis.get("Number")) > 1;
    addDimensionToOrder(metadata, dimension, active);
    populatePlanePosition(plane, axis, dimension);
  }

  metadata.bitsPerPixel = validBits;
  planes.add(plane);
}

private void addDimensionToOrder(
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

private void populatePlanePosition(
  PlaneData plane,
  IniTable axis,
  int dimension)
{
  if (dimension == 3) {
    plane.positionZ = referenceLength(axis.get("AbsPositionValue"));
  }
  else if (dimension == 4) {
    plane.deltaT =
      Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
  }
  else if (dimension == 7) {
    plane.positionX = optionalReferenceLength(
      axis.get("AbsPositionValueX"));
    plane.positionY = optionalReferenceLength(
      axis.get("AbsPositionValueY"));
  }
}

private Length referenceLength(String value) {
  return new Length(Double.valueOf(value), UNITS.REFERENCEFRAME);
}

private Length optionalReferenceLength(String value) {
  if (value == null) {
    return null;
  }

  try {
    return referenceLength(value);
  }
  catch (NumberFormatException e) {
    return null;
  }
}

private void parseAcquisitionMetadata(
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
  int imageIndex,
  Map<String, String> values,
  List<String> baseKeys)
{
  for (IniTable table : pty) {
    String[] keys = table.keySet().toArray(new String[table.size()]);
    for (String key : keys) {
      values.put(imageKey(imageIndex, key), table.get(key));
      if (!baseKeys.contains(key)) {
        baseKeys.add(key);
      }
    }
  }
}

private String imageKey(int imageIndex, String key) {
  return "Image " + imageIndex + " : " + key;
}

private void promoteCommonPtyMetadata(
  Map<String, String> values,
  List<String> baseKeys)
{
  for (String key : baseKeys) {
    if ("DataName".equals(key) || key.indexOf("FileName") >= 0) {
      break;
    }

    String first = values.get(imageKey(0, key));
    if (hasCommonValue(values, key, first)) {
      addGlobalMeta(key, first);
    }
    else {
      addPerImageMetadata(values, key);
    }
  }
}

private boolean hasCommonValue(
  Map<String, String> values,
  String key,
  String first)
{
  for (int image = 1; image < getImageCount(); image++) {
    if (!first.equals(values.get(imageKey(image, key)))) {
      return false;
    }
  }
  return true;
}

private void addPerImageMetadata(
  Map<String, String> values,
  String key)
{
  for (int image = 0; image < getImageCount(); image++) {
    String imageKey = imageKey(image, key);
    addGlobalMeta(imageKey, values.get(imageKey));
  }
}

private void updateImageCountFromTiffs() {
  if (tiffs.size() != getImageCount()) {
    core.get(0).imageCount = tiffs.size();
  }
}

private void collectUsedFiles(String id, InitContext context)
  throws FormatException
{
  usedFiles = new ArrayList<String>();
  if (context.tiffPath == null) {
    return;
  }

  usedFiles.add(isOIB ? id : context.oifName);
  if (isOIB) {
    return;
  }

  Location directory = new Location(context.tiffPath);
  if (!context.mappedOIF && !directory.exists()) {
    throw new FormatException(
      "Required directory " + context.tiffPath + " was not found.");
  }

  String[] files = context.mappedOIF ?
    Location.getIdMap().keySet().toArray(new String[0]) :
    directory.list(true);

  for (String file : files) {
    if (context.mappedOIF) {
      usedFiles.add(file);
    }
    else {
      addSupportedUsedFile(context.tiffPath, file);
    }
  }
}

private void addSupportedUsedFile(String directory, String file) {
  String path = new Location(directory, file).getAbsolutePath();
  String lowerCasePath = path.toLowerCase();

  if (lowerCasePath.endsWith(".tif") ||
      lowerCasePath.endsWith(".pty") ||
      lowerCasePath.endsWith(".roi") ||
      lowerCasePath.endsWith(".lut") ||
      lowerCasePath.endsWith(".bmp"))
  {
    usedFiles.add(path);
  }
}

private void populateCoreMetadata() throws FormatException {
  LOGGER.info("Populating metadata");

  CoreMetadata metadata = core.get(0);
  int realChannels = applyAxisSizes(metadata);
  normalizeDimensionSizes(metadata);
  reconcileImageCount(metadata);
  completeDimensionOrder(metadata);

  metadata.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private int applyAxisSizes(CoreMetadata metadata) {
  int realChannels = 0;

  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    int axisSize = Integer.parseInt(size[i]);
    if (pixelSize[i] == null) {
      pixelSize[i] = 1.0;
    }

    if ("X".equals(code[i])) {
      metadata.sizeX = axisSize;
    }
    else if ("Y".equals(code[i]) && axisSize > 1) {
      metadata.sizeY = axisSize;
    }
    else if ("Z".equals(code[i])) {
      applyZAxis(metadata, axisSize, pixelSize[i]);
    }
    else if ("T".equals(code[i])) {
      applyTAxis(metadata, axisSize, pixelSize[i]);
    }
    else if (axisSize > 0) {
      metadata.sizeC =
        getSizeC() == 0 ? axisSize : metadata.sizeC * axisSize;
      if ("C".equals(code[i])) {
        realChannels = axisSize;
      }
    }
  }

  return realChannels;
}

private void applyZAxis(
  CoreMetadata metadata,
  int axisSize,
  double extent)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeZ = axisSize;
  pixelSizeZ =
    Math.abs((extent / (getSizeZ() - 1)) / 1000);
}

private void applyTAxis(
  CoreMetadata metadata,
  int axisSize,
  double extent)
{
  if (getSizeY() == 0) {
    metadata.sizeY = axisSize;
    return;
  }

  metadata.sizeT = axisSize;
  pixelSizeT =
    Math.abs((extent / (getSizeT() - 1)) / 1000);
}

private void normalizeDimensionSizes(CoreMetadata metadata) {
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
  if (expected == getImageCount()) {
    return;
  }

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

private void completeDimensionOrder(CoreMetadata metadata) {
  if (getSizeC() > 1 && getSizeZ() == 1 && getSizeT() == 1) {
    appendDimension(metadata, 'C');
  }

  appendDimension(metadata, 'Z');
  appendDimension(metadata, 'C');
  appendDimension(metadata, 'T');
}

private void initializeThumbnail(String path) {
  try {
    RandomAccessInputStream stream = getFile(thumbId);
    byte[] bytes = new byte[(int) stream.length()];
    stream.read(bytes);
    stream.close();

    Location.mapFile("thumbnail.bmp", new ByteArrayHandle(bytes));
    thumbReader.setId("thumbnail.bmp");

    for (int series = 0; series < getSeriesCount(); series++) {
      core.get(series).thumbSizeX = thumbReader.getSizeX();
      core.get(series).thumbSizeY = thumbReader.getSizeY();
    }

    thumbReader.close();
    Location.mapFile("thumbnail.bmp", null);
  }
  catch (IOException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
  catch (FormatException e) {
    LOGGER.debug("Could not read thumbnail", e);
  }
}

private void initializeLookupTable() {
  lut = new short[getSizeC()][3][65536];
  int count = (int) Math.min(getSizeC(), lutNames.size());

  for (int channel = 0; channel < count; channel++) {
    try {
      readLookupTable(channel, lutNames.get(channel));
    }
    catch (IOException e) {
      LOGGER.debug("Could not read LUT", e);
      lut = null;
      return;
    }
    catch (FormatException e) {
      LOGGER.debug("Could not read LUT", e);
      lut = null;
      return;
    }
  }
}

private void readLookupTable(int channel, String file)
  throws FormatException, IOException
{
  byte[] buffer = new byte[65536 * 4];
  RandomAccessInputStream stream = getFile(file);

  try {
    stream.seek(stream.length() - buffer.length);
    stream.read(buffer);
  }
  finally {
    stream.close();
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

private void initializeTiffIFDs()
  throws FormatException, IOException
{
  for (int series = 0; series < getSeriesCount(); series++) {
    configureSeries(core.get(series));
    List<String> files = series == 0 ? tiffs : previewNames;

    for (String file : files) {
      addTiffIFDs(file);
    }
  }
}

private void configureSeries(CoreMetadata metadata) {
  metadata.rgb = false;
  metadata.littleEndian = true;
  metadata.interleaved = false;
  metadata.metadataComplete = true;
  metadata.indexed = lut != null;
  metadata.falseColor = true;
}

private void addTiffIFDs(String file)
  throws FormatException, IOException
{
  RandomAccessInputStream stream = getFile(file);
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

private void populateMetadata(String path) throws FormatException {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  creationDate = normalizeCreationDate(creationDate);

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageName("Series " + (series + 1), series);
    if (creationDate != null) {
      store.setImageAcquisitionDate(
        new Timestamp(creationDate), series);
    }
  }

  if (isFullMetadata()) {
    populateMetadataStore(store, path);
  }
}

private String normalizeCreationDate(String value) {
  if (value == null) {
    return null;
  }
  return DateTools.formatDate(
    value.replaceAll("'", ""), DATE_FORMAT);
}

private static final class InitContext {
  private boolean mappedOIF;
  private String oifName;
  private String path;
  private String tiffPath;
  private final Map<String, String> values =
    new HashMap<String, String>();
  private final List<String> baseKeys =
    new ArrayList<String>();
}

private static final class PtyLocation {
  private final String file;
  private final String tiffPath;
  private final String directTiff;

  private PtyLocation(
    String file,
    String tiffPath,
    String directTiff)
  {
    this.file = file;
    this.tiffPath = tiffPath;
    this.directTiff = directTiff;
  }
}