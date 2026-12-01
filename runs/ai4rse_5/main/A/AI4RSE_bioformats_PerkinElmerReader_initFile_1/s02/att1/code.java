protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
    return;
  }

  LOGGER.info("Finding HTML companion file");
  id = findHtmlCompanion(id);
  super.initFile(id);

  allFiles = new ArrayList<String>();

  WorkingDirectory workingDirectory = getWorkingDirectory(id);

  LOGGER.info("Searching for all metadata companion files");

  CompanionFiles companions = new CompanionFiles();
  files = findPixelFiles(
    id,
    workingDirectory.entries,
    workingDirectory.path,
    companions
  );

  LOGGER.info("Finding image files");

  extCount = countExtensions(files);

  CoreMetadata ms0 = core.get(0);
  initializeImageCount(ms0);

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");

  registerCompanionFiles(workingDirectory.path, companions);
  parseCompanionMetadata(companions);

  HtmlMetadata htmlMetadata = parseHtmlMetadata(companions.htmFile);

  parseDimensionsFromDetails(ms0);

  LOGGER.info("Populating metadata");

  validatePixelFiles();
  initializePixelMetadata(ms0);
  normalizeDimensions(ms0);
  configureCoreMetadata(ms0);

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateAcquisitionDate(store);

  if (getMetadataOptions().getMetadataLevel() != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(store, htmlMetadata);
  }
}

private String findHtmlCompanion(String id) {
  if (checkSuffix(id, HTM_SUFFIX)) {
    return id;
  }

  Location parent = new Location(id).getAbsoluteFile().getParentFile();
  if (parent == null) {
    return id;
  }

  String[] entries = parent.list();
  if (entries == null) {
    return id;
  }

  for (String entry : entries) {
    if (checkSuffix(entry, HTM_SUFFIX) && !entry.startsWith(".")) {
      return new Location(parent.getAbsolutePath(), entry).getAbsolutePath();
    }
  }

  return id;
}

private WorkingDirectory getWorkingDirectory(String id) {
  Location source = new Location(id).getAbsoluteFile();
  Location directory = source.getParentFile();

  if (directory == null) {
    directory = new Location(".");
  }

  String directoryPath = directory.getPath();
  if (!directoryPath.isEmpty()) {
    directoryPath += File.separator;
  }

  String[] entries = directory.list(true);
  if (!new Location(id).exists()) {
    entries = Location.getIdMap().keySet().toArray(new String[0]);
    directoryPath = "";
  }

  if (entries == null) {
    entries = new String[0];
  }

  return new WorkingDirectory(directoryPath, entries);
}

private PixelsFile[] findPixelFiles(
  String id,
  String[] entries,
  String workingDirectoryPath,
  CompanionFiles companions)
{
  List<PixelsFile> pixelFiles = new ArrayList<PixelsFile>();
  String check = getBaseName(id);
  String prefix = null;

  Arrays.sort(entries);

  for (int i = 0; i < entries.length; i++) {
    String entry = entries[i];
    int dot = entry.lastIndexOf('.');

    while (dot == -1 && i < entries.length - 1) {
      entry = entries[++i];
      dot = entry.lastIndexOf('.');
    }

    String baseName = dot < 0 ? entry : entry.substring(0, dot);
    if (!matchesDataset(baseName, check, prefix)) {
      continue;
    }

    if (dot >= 0) {
      prefix = entry.substring(0, dot);
    }

    companions.capture(entry);

    PixelsFile pixelFile = createPixelFile(
      entry,
      dot,
      i,
      workingDirectoryPath
    );

    if (pixelFile != null) {
      pixelFiles.add(pixelFile);
    }
  }

  return pixelFiles.toArray(new PixelsFile[pixelFiles.size()]);
}

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String baseName = dot < 0 ? id : id.substring(0, dot);
  return baseName.substring(baseName.lastIndexOf(File.separator) + 1);
}

private boolean matchesDataset(String baseName, String check, String prefix) {
  return baseName.startsWith(check) ||
    check.startsWith(baseName) ||
    prefix != null && baseName.startsWith(prefix);
}

private PixelsFile createPixelFile(
  String fileName,
  int dot,
  int fileIndex,
  String workingDirectoryPath)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectoryPath + fileName;

  if (checkSuffix(fileName, TiffReader.TIFF_SUFFIXES)) {
    initializeTiffIndexes(file, fileName, dot, fileIndex);
    return file;
  }

  return initializeRawIndexes(file, fileName, dot);
}

private void initializeTiffIndexes(
  PixelsFile file,
  String fileName,
  int dot,
  int fileIndex)
{
  file.firstIndex = parseFirstIndex(fileName, dot);

  if (hasUnderscoreAt(fileName, dot - 9)) {
    file.extIndex = Integer.parseInt(fileName.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = fileIndex;
    file.extIndex = 0;
  }
}

private PixelsFile initializeRawIndexes(
  PixelsFile file,
  String fileName,
  int dot)
{
  try {
    file.firstIndex = parseFirstIndex(fileName, dot);

    String extension =
      dot + 1 < fileName.length() ? fileName.substring(dot + 1) : "";

    file.extIndex = Integer.parseInt(extension, 16);
    isTiff = false;
    return file;
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Failed to parse file extension", e);
    return null;
  }
}

private int parseFirstIndex(String fileName, int dot) {
  if (hasUnderscoreAt(fileName, dot - 4)) {
    return Integer.parseInt(fileName.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasUnderscoreAt(String value, int index) {
  return index >= 0 && index < value.length() && value.charAt(index) == '_';
}

private int countExtensions(PixelsFile[] pixelFiles) {
  List<Integer> extensions = new ArrayList<Integer>();

  for (PixelsFile file : pixelFiles) {
    if (!extensions.contains(file.extIndex)) {
      extensions.add(file.extIndex);
    }
  }

  return extensions.size();
}

private void initializeImageCount(CoreMetadata metadata) {
  metadata.imageCount = 0;

  for (PixelsFile file : files) {
    allFiles.add(file.path);
    metadata.imageCount++;

    if (file.firstIndex < 0 && files.length > extCount && extCount > 1) {
      metadata.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private void registerCompanionFiles(
  String workingDirectoryPath,
  CompanionFiles companions)
{
  registerCompanionFile(workingDirectoryPath, companions.cfgFile);
  registerCompanionFile(workingDirectoryPath, companions.anoFile);
  registerCompanionFile(workingDirectoryPath, companions.recFile);

  companions.timFile =
    registerCompanionFile(workingDirectoryPath, companions.timFile);
  companions.csvFile =
    registerCompanionFile(workingDirectoryPath, companions.csvFile);
  companions.zpoFile =
    registerCompanionFile(workingDirectoryPath, companions.zpoFile);
  companions.htmFile =
    registerCompanionFile(workingDirectoryPath, companions.htmFile);
}

private String registerCompanionFile(
  String workingDirectoryPath,
  String fileName)
{
  addUsedFile(workingDirectoryPath, fileName);

  if (fileName == null) {
    return null;
  }

  return allFiles.get(allFiles.size() - 1);
}

private void parseCompanionMetadata(CompanionFiles companions)
  throws FormatException, IOException
{
  if (companions.timFile != null) {
    parseTimFile(companions.timFile);
  }
  if (companions.csvFile != null) {
    parseCSVFile(companions.csvFile);
  }
  if (companions.zpoFile != null && companions.csvFile == null) {
    parseZpoFile(companions.zpoFile);
  }
}

private HtmlMetadata parseHtmlMetadata(String htmlFile)
  throws FormatException, IOException
{
  if (htmlFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  HtmlMetadata metadata = new HtmlMetadata();
  String[] tokens = DataTools.readFile(htmlFile).split(HTML_REGEX);

  removeHtmlTags(tokens);

  for (int i = 0; i < tokens.length - 1; i += 2) {
    if (tokens[i].contains("Exposure")) {
      parseExposure(tokens[i], metadata);
      i--;
    }
    else if ("Slice Z positions".equals(tokens[i + 1].trim())) {
      parseZPositions(tokens, i + 2, metadata.zPositions);
    }
    else if (!tokens[i].trim().isEmpty()) {
      parseKeyValue(tokens[i].trim(), tokens[i + 1].trim());
    }
  }

  return metadata;
}

private void removeHtmlTags(String[] tokens) {
  for (int i = 0; i < tokens.length; i++) {
    if (tokens[i].indexOf('<') != -1) {
      tokens[i] = "";
    }
  }
}

private void parseExposure(String token, HtmlMetadata metadata) {
  addGlobalMeta("Camera Data " + token.charAt(13), token);

  int exposureIndex = token.indexOf("Exposure") + 9;
  int exposureEnd = token.indexOf(' ', exposureIndex);
  String exposure = token.substring(exposureIndex, exposureEnd).trim();

  if (exposure.endsWith(",")) {
    exposure = exposure.substring(0, exposure.length() - 1);
  }

  metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);

  if (token.indexOf("nm") != -1) {
    parseWavelengths(token, metadata);
  }
}

private void parseWavelengths(String token, HtmlMetadata metadata) {
  int nmIndex = token.indexOf("nm");
  int parenthesis = token.lastIndexOf('(', nmIndex);
  int slash = token.lastIndexOf('/', nmIndex);

  if (slash == -1) {
    slash = nmIndex;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(
      token.substring(parenthesis + 1, slash).trim()
    )
  );

  int secondNmIndex = token.indexOf("nm", nmIndex + 3);
  if (secondNmIndex == -1) {
    return;
  }

  int space = token.lastIndexOf(' ', secondNmIndex);
  slash = token.lastIndexOf('/', secondNmIndex);

  if (slash == -1) {
    slash = secondNmIndex + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(
      token.substring(space + 1, slash).trim()
    )
  );
}

private void parseZPositions(
  String[] tokens,
  int start,
  List<Double> zPositions)
{
  for (int i = start; i < tokens.length; i++) {
    String value = tokens[i].trim();
    if (value.isEmpty()) {
      continue;
    }

    try {
      zPositions.add(DataTools.parseDouble(value));
    }
    catch (NumberFormatException e) {
      LOGGER.debug("Failed to parse Z position: " + value, e);
    }
  }
}

private void parseDimensionsFromDetails(CoreMetadata metadata) {
  if (details == null) {
    return;
  }

  int value = 0;

  for (String token : details.split("\\s")) {
    if ("Wavelengths".equals(token)) {
      metadata.sizeC = value;
    }
    else if ("Frames".equals(token)) {
      metadata.sizeT = value;
    }
    else if ("Slices".equals(token)) {
      metadata.sizeZ = value;
    }

    try {
      value = Integer.parseInt(token);
    }
    catch (NumberFormatException e) {
      value = 0;
    }
  }
}

private void validatePixelFiles() throws FormatException {
  if (files.length == 0) {
    throw new FormatException("TIFF files not found.");
  }
}

private void initializePixelMetadata(CoreMetadata metadata)
  throws FormatException, IOException
{
  if (isTiff) {
    tiff.setId(getFile(0));
    metadata.pixelType = tiff.getPixelType();
    return;
  }

  int bytesPerPixel;

  try (RandomAccessInputStream stream =
      new RandomAccessInputStream(getFile(0)))
  {
    bytesPerPixel =
      (int) (stream.length() - 6) / (getSizeX() * getSizeY());
  }

  if (bytesPerPixel % 3 == 0) {
    bytesPerPixel /= 3;
  }

  metadata.pixelType =
    FormatTools.pixelTypeFromBytes(bytesPerPixel, false, false);
}

private void normalizeDimensions(CoreMetadata metadata) {
  if (getSizeZ() <= 0) {
    metadata.sizeZ = 1;
  }
  if (getSizeC() <= 0) {
    metadata.sizeC = 1;
  }

  int planesPerTimepoint = getSizeZ() * getSizeC();

  if (getSizeT() <= 0 || getImageCount() % planesPerTimepoint == 0) {
    metadata.sizeT = getImageCount() / planesPerTimepoint;
  }
  else {
    metadata.imageCount = planesPerTimepoint * getSizeT();

    if (getImageCount() > files.length) {
      metadata.imageCount = files.length;
      metadata.sizeT = getImageCount() / planesPerTimepoint;
    }
  }
}

private void configureCoreMetadata(CoreMetadata metadata) {
  metadata.dimensionOrder = "XYCTZ";
  metadata.rgb = isTiff && tiff.isRGB();
  metadata.interleaved = false;
  metadata.littleEndian = !isTiff || tiff.isLittleEndian();
  metadata.metadataComplete = true;
  metadata.indexed = isTiff && tiff.isIndexed();
  metadata.falseColor = false;

  int expectedImageCount = getSizeZ() * getSizeC() * getSizeT();
  if (getImageCount() != expectedImageCount) {
    metadata.imageCount = expectedImageCount;
  }

  if (!isTiff && extCount > getSizeT()) {
    extCount = getSizeT() * getSizeC();
  }
}

private void populateAcquisitionDate(MetadataStore store) {
  if (finishTime == null) {
    return;
  }

  Timestamp timestamp =
    Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));

  if (timestamp != null) {
    store.setImageAcquisitionDate(timestamp, 0);
  }
}

private void populateExtendedMetadata(
  MetadataStore store,
  HtmlMetadata htmlMetadata)
{
  populatePhysicalDimensions(store);
  linkInstrument(store);
  populateChannelWavelengths(store, htmlMetadata);
  populatePlaneMetadata(store, htmlMetadata);
}

private void populatePhysicalDimensions(MetadataStore store) {
  Length physicalSizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length physicalSizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

  if (physicalSizeX != null) {
    store.setPixelsPhysicalSizeX(physicalSizeX, 0);
  }
  if (physicalSizeY != null) {
    store.setPixelsPhysicalSizeY(physicalSizeY, 0);
  }
}

private void linkInstrument(MetadataStore store) {
  String instrumentId = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentId, 0);
  store.setImageInstrumentRef(instrumentId, 0);
}

private void populateChannelWavelengths(
  MetadataStore store,
  HtmlMetadata metadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < metadata.emissionWavelengths.size()) {
      Length wavelength = FormatTools.getEmissionWavelength(
        metadata.emissionWavelengths.get(channel)
      );

      if (wavelength != null) {
        store.setChannelEmissionWavelength(wavelength, 0, channel);
      }
    }

    if (channel < metadata.excitationWavelengths.size()) {
      Length wavelength = FormatTools.getExcitationWavelength(
        metadata.excitationWavelengths.get(channel)
      );

      if (wavelength != null) {
        store.setChannelExcitationWavelength(wavelength, 0, channel);
      }
    }
  }
}

private void populatePlaneMetadata(
  MetadataStore store,
  HtmlMetadata metadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND),
      0,
      plane
    );

    populatePlaneExposure(store, metadata, plane, zct[1]);
    populatePlanePosition(store, metadata, plane, zct[0]);
  }
}

private double calculateSecondsPerPlane() {
  long start = 0;
  long end = 0;

  if (startTime != null) {
    start = DateTools.getTime(startTime, DATE_FORMAT);
  }
  if (finishTime != null) {
    end = DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);
  }

  return (double) (end - start) / getImageCount() / 1000;
}

private void populatePlaneExposure(
  MetadataStore store,
  HtmlMetadata metadata,
  int plane,
  int channel)
{
  if (channel >= metadata.exposureTimes.size()) {
    return;
  }

  Double exposure = metadata.exposureTimes.get(channel);
  if (exposure != null) {
    store.setPlaneExposureTime(
      new Time(exposure, UNITS.SECOND),
      0,
      plane
    );
  }
}

private void populatePlanePosition(
  MetadataStore store,
  HtmlMetadata metadata,
  int plane,
  int z)
{
  if (z >= metadata.zPositions.size()) {
    return;
  }

  Double zPosition = metadata.zPositions.get(z);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length zLength =
    zPosition == null ? null : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(zLength, 0, plane);
}

private final class CompanionFiles {
  private String cfgFile;
  private String anoFile;
  private String recFile;
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;

  private void capture(String fileName) {
    if (cfgFile == null && checkSuffix(fileName, CFG_SUFFIX)) {
      cfgFile = fileName;
    }
    if (anoFile == null && checkSuffix(fileName, ANO_SUFFIX)) {
      anoFile = fileName;
    }
    if (recFile == null && checkSuffix(fileName, REC_SUFFIX)) {
      recFile = fileName;
    }
    if (timFile == null && checkSuffix(fileName, TIM_SUFFIX)) {
      timFile = fileName;
    }
    if (csvFile == null && checkSuffix(fileName, CSV_SUFFIX)) {
      csvFile = fileName;
    }
    if (zpoFile == null && checkSuffix(fileName, ZPO_SUFFIX)) {
      zpoFile = fileName;
    }
    if (htmFile == null && checkSuffix(fileName, HTM_SUFFIX)) {
      htmFile = fileName;
    }
  }
}

private static final class WorkingDirectory {
  private final String path;
  private final String[] entries;

  private WorkingDirectory(String path, String[] entries) {
    this.path = path;
    this.entries = entries;
  }
}

private static final class HtmlMetadata {
  private final List<Double> exposureTimes = new ArrayList<Double>();
  private final List<Double> zPositions = new ArrayList<Double>();
  private final List<Double> emissionWavelengths = new ArrayList<Double>();
  private final List<Double> excitationWavelengths = new ArrayList<Double>();
}