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

  initializeMetadataCollections();

  boolean mappedOIF = !isOIB && !new File(id).getAbsoluteFile().exists();
  String oifName = isOIB ? mapOIBFiles() : currentId;
  String path = getDatasetPath(oifName, mappedOIF);

  oifName = normalizeOifName(oifName);

  code = new String[NUM_DIMENSIONS];
  size = new String[NUM_DIMENSIONS];
  pixelSize = new Double[NUM_DIMENSIONS];

  IniList oif = getIniFile(oifName);
  parseSaveInfo(oif, path);

  if (filenames.isEmpty()) {
    addPtyFiles();
  }

  parseCommonAxes(oif);
  parseReferenceImageParameters(oif);
  parseLasers(oif);
  parseExtendedOifMetadata(oif);

  LOGGER.info("Initializing helper readers");
  initializePreviewSeries();

  CoreMetadata primary = core.get(0);
  primary.imageCount = filenames.size();
  tiffs = new ArrayList<String>(getImageCount());

  initializeThumbnail(path);

  LOGGER.info("Reading additional metadata");
  PtyMetadata ptyMetadata =
    readPtyMetadata(path, mappedOIF, primary);

  addPtyGlobalMetadata(ptyMetadata.values, ptyMetadata.baseKeys);

  if (tiffs.size() != getImageCount()) {
    primary.imageCount = tiffs.size();
  }

  initializeUsedFiles(
    id, oifName, ptyMetadata.tiffPath, mappedOIF);

  LOGGER.info("Populating metadata");
  populateCoreDimensions(primary);
  initializeThumbnailDimensions();
  initializeLookupTable();
  initializeTiffIfds();

  populateMetadata(path);
}

private void initializeMetadataCollections() {
  wavelengths = new ArrayList<Double>();
  illuminations = new ArrayList<String>();
  channels = new ArrayList<ChannelData>();
  planes = new ArrayList<PlaneData>();
  previewNames = new ArrayList<String>();
}

private String getDatasetPath(String oifName, boolean mappedOIF) {
  String oifPath =
    new Location(oifName).getAbsoluteFile().getAbsolutePath();

  if (mappedOIF) {
    oifPath =
      oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
  }

  return isOIB ? "" :
    oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
}

private String normalizeOifName(String oifName)
  throws FormatException
{
  try (RandomAccessInputStream stream = getFile(oifName)) {
    return oifName;
  }
  catch (IOException e) {
    return oifName.replaceAll(".oif", ".OIF");
  }
}

private void parseSaveInfo(IniList ini, String path)
  throws FormatException
{
  IniTable saveInfo = ini.getTable("ProfileSaveInfo");
  SortedMap<Integer, String> sortedPreviews =
    new TreeMap<Integer, String>();

  String[] keys =
    saveInfo.keySet().toArray(new String[saveInfo.size()]);

  for (String key : keys) {
    String value = sanitizeValue(saveInfo.get(key).toString()).trim();

    if (isImageFileName(key, value)) {
      filenames.put(Integer.parseInt(key.substring(11)), value);
    }
    else if (isRoiFileName(key, value)) {
      addRoiFileName(key, value);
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
    else if (key.contains("Thumb")) {
      if (thumbId == null) {
        thumbId = value.trim();
      }
    }
    else if (key.startsWith("LutFileName")) {
      lutNames.add(path + value);
    }
    else if (isPreviewName(value)) {
      addPreviewFile(key, value, path, sortedPreviews);
    }
  }

  previewNames.addAll(sortedPreviews.values());
}

private boolean isImageFileName(String key, String value) {
  return key.startsWith("IniFileName") &&
    !key.contains("Thumb") && !isPreviewName(value);
}

private boolean isRoiFileName(String key, String value) {
  return key.startsWith("RoiFileName") &&
    !key.contains("Thumb") && !isPreviewName(value);
}

private void addRoiFileName(String key, String value) {
  try {
    roiFilenames.put(Integer.parseInt(key.substring(11)), value);
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Invalid ROI file index: {}", key, e);
  }
}

private void addPreviewFile(
  String key,
  String value,
  String path,
  SortedMap<Integer, String> sortedPreviews)
{
  String previewName = path + value.trim();

  try (RandomAccessInputStream stream = getFile(previewName)) {
    if (stream == null) {
      return;
    }

    Integer previewIndex = getPreviewNameIndex(key);
    if (previewIndex == null) {
      previewNames.add(previewName);
    }
    else {
      sortedPreviews.put(previewIndex, previewName);
    }
  }
  catch (FormatException | IOException e) {
    LOGGER.debug("Preview file not found", e);
  }
}

private void parseCommonAxes(IniList ini) {
  for (int i = 0; i < NUM_DIMENSIONS; i++) {
    IniTable parameters =
      ini.getTable("Axis " + i + " Parameters Common");

    code[i] = parameters.get("AxisCode");
    size[i] = parameters.get("MaxSize");

    double end =
      DataTools.parseDouble(parameters.get("EndPosition"));
    double start =
      DataTools.parseDouble(parameters.get("StartPosition"));
    pixelSize[i] = end - start;
  }
}

private void parseReferenceImageParameters(IniList ini) {
  IniTable parameters =
    ini.getTable("Reference Image Parameter");

  imageDepth = Integer.parseInt(parameters.get("ImageDepth"));
  pixelSizeX = parameters.get("WidthConvertValue");
  pixelSizeY = parameters.get("HeightConvertValue");

  String bitCount = parameters.get("ValidBitCounts");
  if (bitCount != null) {
    validBits = Integer.parseInt(bitCount);
  }
}

private void parseLasers(IniList ini) {
  for (int index = 0; ; index++) {
    IniTable laser =
      ini.getTable("Laser " + index + " Parameters");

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

private void parseExtendedOifMetadata(IniList ini) {
  if (getMetadataOptions().getMetadataLevel() ==
      MetadataLevel.MINIMUM)
  {
    return;
  }

  parseGuiChannels(ini);
  parseIlluminations(ini);
  metadata.putAll(ini.flattenIntoHashMap());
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

  String normalized = illumination.toLowerCase();
  if (normalized.contains("fluorescence")) {
    return "Epifluorescence";
  }
  if (normalized.contains("transmitted")) {
    return "Transmitted";
  }
  return null;
}

private void initializePreviewSeries()
  throws FormatException, IOException
{
  List<String> validPreviews = new ArrayList<String>();
  for (String previewName : previewNames) {
    String name = replaceExtension(previewName, "pty", "tif");
    if (name.endsWith(".tif")) {
      validPreviews.add(name);
    }
  }
  previewNames = validPreviews;

  if (previewNames.isEmpty()) {
    return;
  }

  core.clear();
  core.add(new CoreMetadata());
  core.add(new CoreMetadata());

  CoreMetadata previewMetadata = core.get(1);
  IFDList lastIfds = null;

  for (String previewName : previewNames) {
    try (RandomAccessInputStream preview = getFile(previewName)) {
      lastIfds = new TiffParser(preview).getMainIFDs();
      previewMetadata.imageCount += lastIfds.size();
    }
  }

  IFD firstIfd = lastIfds.get(0);
  previewMetadata.sizeX = (int) firstIfd.getImageWidth();
  previewMetadata.sizeY = (int) firstIfd.getImageLength();
  previewMetadata.sizeZ = 1;
  previewMetadata.sizeT = 1;
  previewMetadata.sizeC = previewMetadata.imageCount;
  previewMetadata.rgb = false;
  previewMetadata.pixelType = FormatTools.pixelTypeFromBytes(
    bytesPerPixel(firstIfd.getBitsPerSample()[0]), false, false);
  previewMetadata.dimensionOrder = "XYCZT";
  previewMetadata.indexed = false;
}

private int bytesPerPixel(int bits) {
  return (bits + 7) / 8;
}

private void initializeThumbnail(String path) {
  thumbReader = new BMPReader();

  if (thumbId != null) {
    thumbId = replaceExtension(thumbId, "pty", "bmp");
    thumbId = sanitizeFile(thumbId, path);
  }
}

private PtyMetadata readPtyMetadata(
  String path,
  boolean mappedOIF,
  CoreMetadata primary)
  throws FormatException, IOException
{
  PtyMetadata result = new PtyMetadata();
  primary.dimensionOrder = "XY";

  for (int fileIndex = 0, imageIndex = 0;
       imageIndex < getImageCount();
       fileIndex++, imageIndex++)
  {
    String file = getIndexedFileName(fileIndex);
    while (file == null) {
      file = getIndexedFileName(++fileIndex);
    }

    file = sanitizeFile(file, path);
    result.tiffPath = getParentOrSelf(file);

    PtyLocation location =
      resolvePtyLocation(file, result.tiffPath, mappedOIF);
    result.tiffPath = location.tiffPath;

    if (location.directTiff != null) {
      tiffs.add(imageIndex, location.directTiff);
      continue;
    }

    IniList pty = getIniFile(location.file);
    addTiffFromPty(
      pty, result.tiffPath, imageIndex);
    addPlaneMetadata(pty, primary);
    parseAcquisitionParameters(pty, primary);
    collectPtyMetadata(
      pty, imageIndex, result.values, result.baseKeys);
  }

  return result;
}

private String getIndexedFileName(int index) {
  return filenames.get(index);
}

private String getParentOrSelf(String file) {
  int separator = file.lastIndexOf(File.separator);
  return separator < 0 ? file : file.substring(0, separator);
}

private PtyLocation resolvePtyLocation(
  String file,
  String tiffPath,
  boolean mappedOIF)
{
  Location ptyFile = new Location(file);

  if (isOIB) {
    return new PtyLocation(file, tiffPath, null);
  }

  if (ptyFile.exists()) {
    return new PtyLocation(
      ptyFile.getAbsolutePath(), tiffPath, null);
  }

  LOGGER.warn(
    "Could not find .pty file ({}); guessing at the " +
    "corresponding TIFF file.", file);

  String tiff = replaceExtension(file, "pty", "tif");
  Location tiffFile = new Location(tiff);

  if (tiffFile.exists()) {
    return new PtyLocation(
      file, tiffPath, tiffFile.getAbsolutePath());
  }

  if (tiffFile.getParentFile().exists()) {
    return new PtyLocation(file, tiffPath, null);
  }

  String realOifName = new Location(currentId).getName();
  String basePath = tiffFile.getParentFile().getParent();
  Location dataDirectory;

  if (mappedOIF) {
    tiffPath =
      basePath + File.separator + realOifName + ".files";
    dataDirectory = new Location(tiffPath);
  }
  else {
    dataDirectory =
      new Location(basePath, realOifName + ".files");
    tiffPath = dataDirectory.getAbsolutePath();
  }

  ptyFile = new Location(dataDirectory, ptyFile.getName());
  return new PtyLocation(
    ptyFile.getAbsolutePath(), tiffPath, null);
}

private void addTiffFromPty(
  IniList pty,
  String tiffPath,
  int imageIndex)
{
  IniTable fileInfo = pty.getTable("File Info");
  String file = sanitizeValue(fileInfo.get("DataName"));

  if (isPreviewName(file)) {
    return;
  }

  while (file.contains("GST")) {
    file = removeGST(file);
  }

  if (isOIB) {
    file = tiffPath + File.separator + file;
  }
  else {
    file = new Location(tiffPath, file).getAbsolutePath();
  }

  tiffs.add(
    imageIndex, replaceExtension(file, "pty", "tif"));
}

private void addPlaneMetadata(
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

    boolean addAxis =
      Integer.parseInt(axis.get("Number")) > 1;

    if (dimension == 2) {
      appendDimension(primary, 'C', addAxis);
    }
    else if (dimension == 3) {
      appendDimension(primary, 'Z', addAxis);
      plane.positionZ = referenceLength(
        axis.get("AbsPositionValue"));
    }
    else if (dimension == 4) {
      appendDimension(primary, 'T', addAxis);
      plane.deltaT =
        Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
    }
    else if (dimension == 7) {
      plane.positionX =
        optionalReferenceLength(axis.get("AbsPositionValueX"));
      plane.positionY =
        optionalReferenceLength(axis.get("AbsPositionValueY"));
    }
  }

  primary.bitsPerPixel = validBits;
  planes.add(plane);
}

private void appendDimension(
  CoreMetadata metadata,
  char dimension,
  boolean add)
{
  if (add && getDimensionOrder().indexOf(dimension) < 0) {
    metadata.dimensionOrder += dimension;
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
  workingDistance =
    acquisition.get("ObjectiveLens WDValue");
  pinholeSize = acquisition.get("PinholeDiameter");

  String validBitCounts = acquisition.get("ValidBitCounts");
  if (validBitCounts != null) {
    primary.bitsPerPixel = Integer.parseInt(validBitCounts);
  }
}

private void collectPtyMetadata(
  IniList pty,
  int imageIndex,
  Map<String, String> values,
  List<String> baseKeys)
{
  if (getMetadataOptions().getMetadataLevel() ==
      MetadataLevel.MINIMUM)
  {
    return;
  }

  for (IniTable table : pty) {
    String[] keys =
      table.keySet().toArray(new String[table.size()]);

    for (String key : keys) {
      values.put(
        imageMetadataKey(imageIndex, key), table.get(key));

      if (!baseKeys.contains(key)) {
        baseKeys.add(key);
      }
    }
  }
}

private String imageMetadataKey(int image, String key) {
  return "Image " + image + " : " + key;
}

private void addPtyGlobalMetadata(
  Map<String, String> values,
  List<String> baseKeys)
{
  for (String key : baseKeys) {
    if ("DataName".equals(key) || key.contains("FileName")) {
      break;
    }

    String first = values.get(imageMetadataKey(0, key));
    if (hasEqualValues(key, first, values)) {
      addGlobalMeta(key, first);
    }
    else {
      for (int image = 0; image < getImageCount(); image++) {
        String metadataKey = imageMetadataKey(image, key);
        addGlobalMeta(metadataKey, values.get(metadataKey));
      }
    }
  }
}

private boolean hasEqualValues(
  String key,
  String first,
  Map<String, String> values)
{
  for (int image = 1; image < getImageCount(); image++) {
    if (!first.equals(values.get(imageMetadataKey(image, key)))) {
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

  String[] files = mappedOIF
    ? Location.getIdMap().keySet().toArray(new String[0])
    : directory.list(true);

  for (String file : files) {
    if (mappedOIF) {
      usedFiles.add(file);
      continue;
    }

    String path =
      new Location(tiffPath, file).getAbsolutePath();
    if (isAssociatedFile(path)) {
      usedFiles.add(path);
    }
  }
}

private boolean isAssociatedFile(String path) {
  String lowerCase = path.toLowerCase();
  return lowerCase.endsWith(".tif") ||
    lowerCase.endsWith(".pty") ||
    lowerCase.endsWith(".roi") ||
    lowerCase.endsWith(".lut") ||
    lowerCase.endsWith(".bmp");
}

private void populateCoreDimensions(CoreMetadata metadata) {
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
      assignZAxis(metadata, axisSize, pixelSize[i]);
    }
    else if ("T".equals(code[i])) {
      assignTAxis(metadata, axisSize, pixelSize[i]);
    }
    else if (axisSize > 0) {
      metadata.sizeC =
        getSizeC() == 0 ? axisSize : getSizeC() * axisSize;

      if ("C".equals(code[i])) {
        realChannels = axisSize;
      }
    }
  }

  normalizeDimensionSizes(metadata);
  reconcileImageCount(metadata);
  completeDimensionOrder(metadata);

  metadata.pixelType =
    FormatTools.pixelTypeFromBytes(imageDepth, false, false);
}

private void assignZAxis(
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

private void assignTAxis(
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

  if (getImageCount() == getSizeC() && getSizeY() == 1) {
    metadata.imageCount *= getSizeZ() * getSizeT();
  }
  else if (getImageCount() == getSizeC()) {
    metadata.sizeZ = 1;
    metadata.sizeT = 1;
  }
}

private void reconcileImageCount(CoreMetadata metadata) {
  int expected =
    getSizeZ() * getSizeT() * getSizeC();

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
    appendMissingDimension(metadata, 'C');
  }

  appendMissingDimension(metadata, 'Z');
  appendMissingDimension(metadata, 'C');
  appendMissingDimension(metadata, 'T');
}

private void appendMissingDimension(
  CoreMetadata metadata,
  char dimension)
{
  if (getDimensionOrder().indexOf(dimension) < 0) {
    metadata.dimensionOrder += dimension;
  }
}

private void initializeThumbnailDimensions() {
  try (RandomAccessInputStream thumbnail = getFile(thumbId)) {
    byte[] bytes = new byte[(int) thumbnail.length()];
    thumbnail.read(bytes);

    Location.mapFile(
      "thumbnail.bmp", new ByteArrayHandle(bytes));

    try {
      thumbReader.setId("thumbnail.bmp");
      for (int series = 0;
           series < getSeriesCount();
           series++)
      {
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
    LOGGER.debug("Could not read thumbnail", e);
  }
}

private void initializeLookupTable() {
  lut = new short[getSizeC()][3][65536];
  int count = Math.min(getSizeC(), lutNames.size());

  for (int channel = 0; channel < count; channel++) {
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

private void readLookupTable(int channel, String file)
  throws FormatException, IOException
{
  byte[] buffer = new byte[65536 * 4];

  try (RandomAccessInputStream stream = getFile(file)) {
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
    CoreMetadata metadata = core.get(series);
    initializeSeriesFlags(metadata);

    List<String> files =
      series == 0 ? tiffs : previewNames;

    for (String file : files) {
      addIfds(file);
    }
  }
}

private void initializeSeriesFlags(CoreMetadata metadata) {
  metadata.rgb = false;
  metadata.littleEndian = true;
  metadata.interleaved = false;
  metadata.metadataComplete = true;
  metadata.indexed = lut != null;
  metadata.falseColor = true;
}

private void addIfds(String file)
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

private void populateMetadata(String path)
  throws FormatException, IOException
{
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  normalizeCreationDate();

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setImageName("Series " + (series + 1), series);

    if (creationDate != null) {
      store.setImageAcquisitionDate(
        new Timestamp(creationDate), series);
    }
  }

  if (getMetadataOptions().getMetadataLevel() !=
      MetadataLevel.MINIMUM)
  {
    populateMetadataStore(store, path);
  }
}

private void normalizeCreationDate() {
  if (creationDate == null) {
    return;
  }

  creationDate = creationDate.replaceAll("'", "");
  creationDate =
    DateTools.formatDate(creationDate, DATE_FORMAT);
}

private static final class PtyMetadata {
  private final Map<String, String> values =
    new HashMap<String, String>();
  private final List<String> baseKeys =
    new ArrayList<String>();
  private String tiffPath;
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