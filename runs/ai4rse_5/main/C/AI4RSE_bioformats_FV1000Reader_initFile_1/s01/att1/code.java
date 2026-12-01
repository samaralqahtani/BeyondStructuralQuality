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
    String oifPath = getOifPath(oifName, mappedOIF);
    String path = isOIB ? "" :
      oifPath.substring(0, oifPath.lastIndexOf(File.separator) + 1);
    oifName = resolveOifCase(oifName);

    initializeDimensionMetadata();

    IniList oif = getIniFile(oifName);
    parseSaveInfo(oif, path);

    if (filenames.isEmpty()) {
      addPtyFiles();
    }

    parseCommonAxisParameters(oif);
    parseReferenceImageParameters(oif);
    parseLaserParameters(oif);

    if (isExtendedMetadataEnabled()) {
      parseChannelParameters(oif);
      metadata.putAll(oif.flattenIntoHashMap());
    }

    LOGGER.info("Initializing helper readers");

    initializePreviewMetadata();
    CoreMetadata primary = core.get(0);
    primary.imageCount = filenames.size();

    tiffs = new ArrayList<String>(getImageCount());
    thumbReader = new BMPReader();
    initializeThumbnailPath(path);

    LOGGER.info("Reading additional metadata");

    PtyScanResult scanResult =
      scanPtyFiles(path, mappedOIF, primary);
    addPtyGlobalMetadata(scanResult.values, scanResult.baseKeys);

    if (tiffs.size() != getImageCount()) {
      primary.imageCount = tiffs.size();
    }

    initializeUsedFiles(id, oifName, scanResult.tiffPath, mappedOIF);

    LOGGER.info("Populating metadata");

    populatePrimaryCoreMetadata(primary);
    initializeThumbnail();
    initializeLookupTable();
    initializeTiffMetadata();

    MetadataStore store = makeFilterMetadata();
    MetadataTools.populatePixels(store, this, true);

    normalizeCreationDate();
    populateBasicImageMetadata(store);

    if (isExtendedMetadataEnabled()) {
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

  private String getOifPath(String oifName, boolean mappedOIF) {
    if (mappedOIF) {
      return oifName.substring(0, oifName.lastIndexOf(File.separator) + 1);
    }
    return new Location(oifName).getAbsoluteFile().getAbsolutePath();
  }

  private String resolveOifCase(String oifName)
    throws FormatException, IOException
  {
    try (RandomAccessInputStream stream = getFile(oifName)) {
      return oifName;
    }
    catch (IOException e) {
      return oifName.replaceAll(".oif", ".OIF");
    }
  }

  private void initializeDimensionMetadata() {
    code = new String[NUM_DIMENSIONS];
    size = new String[NUM_DIMENSIONS];
    pixelSize = new Double[NUM_DIMENSIONS];
  }

  private void parseSaveInfo(IniList oif, String path) {
    IniTable saveInfo = oif.getTable("ProfileSaveInfo");
    SortedMap<Integer, String> sortedPreviews =
      new TreeMap<Integer, String>();

    for (String key : saveInfo.keySet().toArray(
      new String[saveInfo.size()]))
    {
      String value = sanitizeValue(saveInfo.get(key).toString()).trim();

      if (isDataFileEntry(key, value)) {
        filenames.put(Integer.parseInt(key.substring(11)), value);
      }
      else if (isRoiFileEntry(key, value)) {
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

  private boolean isDataFileEntry(String key, String value) {
    return key.startsWith("IniFileName") &&
      key.indexOf("Thumb") < 0 && !isPreviewName(value);
  }

  private boolean isRoiFileEntry(String key, String value) {
    return key.startsWith("RoiFileName") &&
      key.indexOf("Thumb") < 0 && !isPreviewName(value);
  }

  private void addRoiFilename(String key, String value) {
    try {
      roiFilenames.put(Integer.parseInt(key.substring(11)), value);
    }
    catch (NumberFormatException e) {
      // Ignore malformed ROI indices.
    }
  }

  private void addPreviewFile(
    String key, String filename, SortedMap<Integer, String> sortedPreviews)
  {
    try (RandomAccessInputStream stream = getFile(filename)) {
      if (stream == null) {
        return;
      }

      Integer previewIndex = getPreviewNameIndex(key);
      if (previewIndex == null) {
        previewNames.add(filename);
      }
      else {
        sortedPreviews.put(previewIndex, filename);
      }
    }
    catch (FormatException | IOException e) {
      LOGGER.debug("Preview file not found", e);
    }
  }

  private void parseCommonAxisParameters(IniList oif) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
      IniTable parameters =
        oif.getTable("Axis " + i + " Parameters Common");

      code[i] = parameters.get("AxisCode");
      size[i] = parameters.get("MaxSize");

      double end = DataTools.parseDouble(parameters.get("EndPosition"));
      double start = DataTools.parseDouble(parameters.get("StartPosition"));
      pixelSize[i] = end - start;
    }
  }

  private void parseReferenceImageParameters(IniList oif) {
    IniTable parameters = oif.getTable("Reference Image Parameter");
    imageDepth = Integer.parseInt(parameters.get("ImageDepth"));
    pixelSizeX = parameters.get("WidthConvertValue");
    pixelSizeY = parameters.get("HeightConvertValue");

    String bitCounts = parameters.get("ValidBitCounts");
    if (bitCounts != null) {
      validBits = Integer.parseInt(bitCounts);
    }
  }

  private void parseLaserParameters(IniList oif) {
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

  private boolean isExtendedMetadataEnabled() {
    return getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM;
  }

  private void parseChannelParameters(IniList oif) {
    parseGuiChannels(oif);
    parseIlluminations(oif);
  }

  private void parseGuiChannels(IniList oif) {
    int index = 1;
    IniTable parameters =
      oif.getTable("GUI Channel " + index + " Parameters");

    while (parameters != null) {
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

      parameters =
        oif.getTable("GUI Channel " + (++index) + " Parameters");
    }
  }

  private void parseIlluminations(IniList oif) {
    int index = 1;
    IniTable parameters =
      oif.getTable("Channel " + index + " Parameters");

    while (parameters != null) {
      illuminations.add(normalizeIllumination(parameters.get("LightType")));
      parameters =
        oif.getTable("Channel " + (++index) + " Parameters");
    }
  }

  private String normalizeIllumination(String illumination) {
    if (illumination == null) {
      return null;
    }

    String normalized = illumination.toLowerCase();
    if (normalized.indexOf("fluorescence") >= 0) {
      return "Epifluorescence";
    }
    if (normalized.indexOf("transmitted") >= 0) {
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

    List<String> filteredNames = new ArrayList<String>();
    for (String previewName : previewNames) {
      String filename = replaceExtension(previewName, "pty", "tif");
      if (filename.endsWith(".tif")) {
        filteredNames.add(filename);
      }
    }
    previewNames = filteredNames;

    if (previewNames.isEmpty()) {
      return;
    }

    core.clear();
    core.add(new CoreMetadata());
    core.add(new CoreMetadata());

    CoreMetadata previewCore = core.get(1);
    IFDList lastIfds = null;

    for (String previewName : previewNames) {
      try (RandomAccessInputStream preview = getFile(previewName)) {
        lastIfds = new TiffParser(preview).getMainIFDs();
      }
      previewCore.imageCount += lastIfds.size();
    }

    IFD firstIfd = lastIfds.get(0);
    previewCore.sizeX = (int) firstIfd.getImageWidth();
    previewCore.sizeY = (int) firstIfd.getImageLength();
    previewCore.sizeZ = 1;
    previewCore.sizeT = 1;
    previewCore.sizeC = previewCore.imageCount;
    previewCore.rgb = false;

    int bits = firstIfd.getBitsPerSample()[0];
    while (bits % 8 != 0) {
      bits++;
    }
    previewCore.pixelType =
      FormatTools.pixelTypeFromBytes(bits / 8, false, false);
    previewCore.dimensionOrder = "XYCZT";
    previewCore.indexed = false;
  }

  private void initializeThumbnailPath(String path) {
    if (thumbId != null) {
      thumbId = replaceExtension(thumbId, "pty", "bmp");
      thumbId = sanitizeFile(thumbId, path);
    }
  }

  private PtyScanResult scanPtyFiles(
    String path, boolean mappedOIF, CoreMetadata primary)
    throws FormatException, IOException
  {
    PtyScanResult result = new PtyScanResult();
    primary.dimensionOrder = "XY";

    for (int sourceIndex = 0, imageIndex = 0;
      imageIndex < getImageCount(); sourceIndex++, imageIndex++)
    {
      String file = filenames.get(sourceIndex);
      while (file == null) {
        file = filenames.get(++sourceIndex);
      }

      file = sanitizeFile(file, path);
      result.tiffPath = getParentOrSelf(file);

      Location ptyFile = new Location(file);
      if (!isOIB && !ptyFile.exists()) {
        String guessedTiff = replaceExtension(file, "pty", "tif");
        LOGGER.warn("Could not find .pty file ({}); guessing at the " +
          "corresponding TIFF file.", file);

        Location tiffFile = new Location(guessedTiff);
        if (tiffFile.exists()) {
          tiffs.add(imageIndex, tiffFile.getAbsolutePath());
          continue;
        }

        PtyLocation resolved = resolveMissingPty(
          ptyFile, tiffFile, mappedOIF, result.tiffPath);
        ptyFile = resolved.file;
        file = resolved.file.getAbsolutePath();
        result.tiffPath = resolved.tiffPath;
      }
      else if (!isOIB) {
        file = ptyFile.getAbsolutePath();
      }

      IniList pty = getIniFile(file);
      addTiffFromPty(pty, result.tiffPath, imageIndex);

      PlaneData plane = parsePlaneData(pty, primary);
      primary.bitsPerPixel = validBits;
      planes.add(plane);

      parseAcquisitionParameters(pty, primary);

      if (isExtendedMetadataEnabled()) {
        collectPtyMetadata(
          pty, imageIndex, result.values, result.baseKeys);
      }
    }

    return result;
  }

  private String getParentOrSelf(String filename) {
    int separator = filename.lastIndexOf(File.separator);
    return separator < 0 ? filename : filename.substring(0, separator);
  }

  private PtyLocation resolveMissingPty(
    Location ptyFile, Location tiffFile, boolean mappedOIF, String tiffPath)
  {
    if (tiffFile.getParentFile().exists()) {
      return new PtyLocation(ptyFile, tiffPath);
    }

    String realOifName = new Location(currentId).getName();
    String basePath = tiffFile.getParentFile().getParent();

    if (mappedOIF) {
      String mappedPath =
        basePath + File.separator + realOifName + ".files";
      return new PtyLocation(
        new Location(mappedPath, ptyFile.getName()), mappedPath);
    }

    Location directory =
      new Location(basePath, realOifName + ".files");
    return new PtyLocation(
      new Location(directory, ptyFile.getName()),
      directory.getAbsolutePath());
  }

  private void addTiffFromPty(
    IniList pty, String tiffPath, int imageIndex)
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

    tiffs.add(imageIndex, replaceExtension(filename, "pty", "tif"));
  }

  private PlaneData parsePlaneData(
    IniList pty, CoreMetadata primary)
  {
    PlaneData plane = new PlaneData();

    for (int dimension = 0; dimension < NUM_DIMENSIONS; dimension++) {
      IniTable axis =
        pty.getTable("Axis " + dimension + " Parameters");
      if (axis == null) {
        break;
      }

      boolean addAxis = Integer.parseInt(axis.get("Number")) > 1;
      parsePlaneAxis(dimension, axis, addAxis, primary, plane);
    }

    return plane;
  }

  private void parsePlaneAxis(
    int dimension, IniTable axis, boolean addAxis,
    CoreMetadata primary, PlaneData plane)
  {
    switch (dimension) {
      case 2:
        appendDimension(primary, 'C', addAxis);
        break;
      case 3:
        appendDimension(primary, 'Z', addAxis);
        plane.positionZ = new Length(
          Double.valueOf(axis.get("AbsPositionValue")),
          UNITS.REFERENCEFRAME);
        break;
      case 4:
        appendDimension(primary, 'T', addAxis);
        plane.deltaT =
          Double.parseDouble(axis.get("AbsPositionValue")) / 1000;
        break;
      case 7:
        plane.positionX =
          parseReferenceFrameLength(axis.get("AbsPositionValueX"));
        plane.positionY =
          parseReferenceFrameLength(axis.get("AbsPositionValueY"));
        break;
      default:
        break;
    }
  }

  private void appendDimension(
    CoreMetadata primary, char dimension, boolean enabled)
  {
    if (enabled && primary.dimensionOrder.indexOf(dimension) < 0) {
      primary.dimensionOrder += dimension;
    }
  }

  private Length parseReferenceFrameLength(String value) {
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
    IniList pty, CoreMetadata primary)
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

    String bitCounts = acquisition.get("ValidBitCounts");
    if (bitCounts != null) {
      primary.bitsPerPixel = Integer.parseInt(bitCounts);
    }
  }

  private void collectPtyMetadata(
    IniList pty, int imageIndex, Map<String, String> values,
    List<String> baseKeys)
  {
    for (IniTable table : pty) {
      for (String key : table.keySet().toArray(
        new String[table.size()]))
      {
        values.put(
          "Image " + imageIndex + " : " + key, table.get(key));
        if (!baseKeys.contains(key)) {
          baseKeys.add(key);
        }
      }
    }
  }

  private void addPtyGlobalMetadata(
    Map<String, String> values, List<String> baseKeys)
  {
    for (String key : baseKeys) {
      if ("DataName".equals(key) || key.indexOf("FileName") >= 0) {
        break;
      }

      String first = values.get("Image 0 : " + key);
      if (allImagesHaveValue(key, first, values)) {
        addGlobalMeta(key, first);
      }
      else {
        for (int image = 0; image < getImageCount(); image++) {
          String imageKey = "Image " + image + " : " + key;
          addGlobalMeta(imageKey, values.get(imageKey));
        }
      }
    }
  }

  private boolean allImagesHaveValue(
    String key, String expected, Map<String, String> values)
  {
    for (int image = 1; image < getImageCount(); image++) {
      if (!expected.equals(values.get("Image " + image + " : " + key))) {
        return false;
      }
    }
    return true;
  }

  private void initializeUsedFiles(
    String id, String oifName, String tiffPath, boolean mappedOIF)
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

    for (String file : files) {
      if (mappedOIF) {
        usedFiles.add(file);
      }
      else {
        addSupportedAssociatedFile(tiffPath, file);
      }
    }
  }

  private void addSupportedAssociatedFile(
    String directory, String filename)
  {
    String path =
      new Location(directory, filename).getAbsolutePath();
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

  private void populatePrimaryCoreMetadata(CoreMetadata primary) {
    for (int i = 0; i < NUM_DIMENSIONS; i++) {
      int axisSize = Integer.parseInt(size[i]);
      if (pixelSize[i] == null) {
        pixelSize[i] = 1.0;
      }
      applyAxisMetadata(primary, code[i], axisSize, pixelSize[i]);
    }

    defaultMissingDimensions(primary);
    reconcileImageCount(primary);
    completeDimensionOrder(primary);

    primary.pixelType =
      FormatTools.pixelTypeFromBytes(imageDepth, false, false);
  }

  private void applyAxisMetadata(
    CoreMetadata primary, String axisCode, int axisSize,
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
    CoreMetadata primary, int axisSize, double axisLength)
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
    CoreMetadata primary, int axisSize, double axisLength)
  {
    if (getSizeY() == 0) {
      primary.sizeY = axisSize;
      return;
    }

    primary.sizeT = axisSize;
    pixelSizeT =
      Math.abs((axisLength / (getSizeT() - 1)) / 1000);
  }

  private void defaultMissingDimensions(CoreMetadata primary) {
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

  private void reconcileImageCount(CoreMetadata primary) {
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
    CoreMetadata metadata, char dimension)
  {
    if (metadata.dimensionOrder.indexOf(dimension) < 0) {
      metadata.dimensionOrder += dimension;
    }
  }

  private void initializeThumbnail() {
    try (RandomAccessInputStream thumbnail = getFile(thumbId)) {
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
      LOGGER.debug("Could not read thumbnail", e);
    }
  }

  private void initializeLookupTable() {
    lut = new short[getSizeC()][3][65536];
    int channelCount = (int) Math.min(getSizeC(), lutNames.size());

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
        addIfds(file);
      }
    }
  }

  private void addIfds(String filename)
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

  private void populateBasicImageMetadata(MetadataStore store) {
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

  private static final class PtyLocation {
    private final Location file;
    private final String tiffPath;

    private PtyLocation(Location file, String tiffPath) {
      this.file = file;
      this.tiffPath = tiffPath;
    }
  }