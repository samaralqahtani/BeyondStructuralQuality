protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
    return;
  }

  id = findHtmlCompanion(id);
  super.initFile(id);

  allFiles = new ArrayList<String>();

  WorkingDirectory workingDirectory = createWorkingDirectory(id);
  CompanionFiles companions = new CompanionFiles();

  LOGGER.info("Searching for all metadata companion files");
  files = discoverPixelFiles(id, workingDirectory, companions);

  initializeImageCount();
  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");
  ResolvedCompanionFiles resolved =
    registerCompanionFiles(workingDirectory.path, companions);

  parseCompanionFiles(resolved);
  HtmlMetadata htmlMetadata = parseHtmlFile(resolved.htmFile);

  CoreMetadata metadata = core.get(0);
  parseDimensions(metadata);

  LOGGER.info("Populating metadata");
  validatePixelFiles();
  initializePixelType(metadata);
  normalizeCoreMetadata(metadata);
  populateMetadata(htmlMetadata);
}

private String findHtmlCompanion(String id) {
  LOGGER.info("Finding HTML companion file");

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
    if (!entry.startsWith(".") && checkSuffix(entry, HTM_SUFFIX)) {
      return new Location(parent.getAbsolutePath(), entry).getAbsolutePath();
    }
  }

  return id;
}

private WorkingDirectory createWorkingDirectory(String id) {
  Location input = new Location(id).getAbsoluteFile();
  Location directory = input.getParentFile();

  if (directory == null) {
    directory = new Location(".");
  }

  String path = directory.getPath();
  if (!path.isEmpty()) {
    path += File.separator;
  }

  String[] entries = directory.list(true);
  if (!new Location(id).exists()) {
    entries = Location.getIdMap().keySet().toArray(new String[0]);
    path = "";
  }

  if (entries == null) {
    entries = new String[0];
  }

  return new WorkingDirectory(path, entries);
}

private PixelsFile[] discoverPixelFiles(
  String id,
  WorkingDirectory workingDirectory,
  CompanionFiles companions)
{
  String datasetName = getDatasetName(id);
  String[] entries = workingDirectory.entries;
  Arrays.sort(entries);

  List<PixelsFile> pixelFiles = new ArrayList<PixelsFile>();
  String prefix = null;

  for (int entryIndex = 0; entryIndex < entries.length; entryIndex++) {
    String entry = entries[entryIndex];
    int dot = entry.lastIndexOf('.');

    if (dot < 0) {
      continue;
    }

    String baseName = entry.substring(0, dot);
    if (!belongsToDataset(baseName, datasetName, prefix)) {
      continue;
    }

    prefix = baseName;
    companions.record(entry);

    PixelsFile pixelFile = createPixelFile(
      entry, dot, entryIndex, workingDirectory.path);

    if (pixelFile != null) {
      pixelFiles.add(pixelFile);
    }
  }

  return pixelFiles.toArray(new PixelsFile[pixelFiles.size()]);
}

private String getDatasetName(String id) {
  int dot = id.lastIndexOf('.');
  String name = dot < 0 ? id : id.substring(0, dot);
  int separator = name.lastIndexOf(File.separator);
  return name.substring(separator + 1);
}

private boolean belongsToDataset(
  String baseName,
  String datasetName,
  String prefix)
{
  return baseName.startsWith(datasetName) ||
    datasetName.startsWith(baseName) ||
    (prefix != null && baseName.startsWith(prefix));
}

private PixelsFile createPixelFile(
  String entry,
  int dot,
  int entryIndex,
  String workingDirectoryPath)
{
  if (checkSuffix(entry, TiffReader.TIFF_SUFFIXES)) {
    return createTiffPixelFile(
      entry, dot, entryIndex, workingDirectoryPath);
  }

  return createRawPixelFile(entry, dot, workingDirectoryPath);
}

private PixelsFile createTiffPixelFile(
  String entry,
  int dot,
  int entryIndex,
  String workingDirectoryPath)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectoryPath + entry;
  file.firstIndex = parseFirstIndex(entry, dot);

  if (hasExtensionIndex(entry, dot)) {
    file.extIndex = Integer.parseInt(entry.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = entryIndex;
    file.extIndex = 0;
  }

  return file;
}

private PixelsFile createRawPixelFile(
  String entry,
  int dot,
  String workingDirectoryPath)
{
  try {
    PixelsFile file = new PixelsFile();
    file.path = workingDirectoryPath + entry;
    file.firstIndex = parseFirstIndex(entry, dot);

    String extension =
      dot + 1 < entry.length() ? entry.substring(dot + 1) : "";
    file.extIndex = Integer.parseInt(extension, 16);

    isTiff = false;
    return file;
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Failed to parse file extension", e);
    return null;
  }
}

private int parseFirstIndex(String entry, int dot) {
  if (dot >= 4 && entry.charAt(dot - 4) == '_') {
    return Integer.parseInt(entry.substring(dot - 3, dot));
  }

  return -1;
}

private boolean hasExtensionIndex(String entry, int dot) {
  return dot >= 9 && entry.charAt(dot - 9) == '_';
}

private void initializeImageCount() {
  LOGGER.info("Finding image files");

  List<Integer> extensionIndexes = new ArrayList<Integer>();
  for (PixelsFile file : files) {
    if (!extensionIndexes.contains(file.extIndex)) {
      extensionIndexes.add(file.extIndex);
    }
  }

  extCount = extensionIndexes.size();

  CoreMetadata metadata = core.get(0);
  metadata.imageCount = 0;

  for (PixelsFile file : files) {
    allFiles.add(file.path);
    metadata.imageCount++;

    if (file.firstIndex < 0 && files.length > extCount && extCount > 1) {
      metadata.imageCount +=
        ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private ResolvedCompanionFiles registerCompanionFiles(
  String workingDirectoryPath,
  CompanionFiles companions)
{
  ResolvedCompanionFiles resolved = new ResolvedCompanionFiles();

  addUsedFile(workingDirectoryPath, companions.cfgFile);
  addUsedFile(workingDirectoryPath, companions.anoFile);
  addUsedFile(workingDirectoryPath, companions.recFile);

  resolved.timFile =
    registerCompanionFile(workingDirectoryPath, companions.timFile);
  resolved.csvFile =
    registerCompanionFile(workingDirectoryPath, companions.csvFile);
  resolved.zpoFile =
    registerCompanionFile(workingDirectoryPath, companions.zpoFile);
  resolved.htmFile =
    registerCompanionFile(workingDirectoryPath, companions.htmFile);

  return resolved;
}

private String registerCompanionFile(
  String workingDirectoryPath,
  String file)
{
  addUsedFile(workingDirectoryPath, file);

  if (file == null) {
    return null;
  }

  return allFiles.get(allFiles.size() - 1);
}

private void parseCompanionFiles(ResolvedCompanionFiles companions)
  throws IOException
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

private HtmlMetadata parseHtmlFile(String htmFile)
  throws FormatException, IOException
{
  if (htmFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  HtmlMetadata metadata = new HtmlMetadata();
  String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);

  removeMarkupTokens(tokens);

  int tokenIndex = 0;
  while (tokenIndex < tokens.length - 1) {
    String current = tokens[tokenIndex];

    if (current.indexOf("Exposure") != -1) {
      parseExposure(current, metadata);
      tokenIndex++;
      continue;
    }

    if ("Slice Z positions".equals(tokens[tokenIndex + 1].trim())) {
      parseZPositions(tokens, tokenIndex + 2, metadata.zPositions);
      tokenIndex += 2;
      continue;
    }

    String key = current.trim();
    if (!key.isEmpty()) {
      parseKeyValue(key, tokens[tokenIndex + 1].trim());
    }

    tokenIndex += 2;
  }

  return metadata;
}

private void removeMarkupTokens(String[] tokens) {
  for (int i = 0; i < tokens.length; i++) {
    if (tokens[i].indexOf('<') != -1) {
      tokens[i] = "";
    }
  }
}

private void parseExposure(String value, HtmlMetadata metadata) {
  addGlobalMeta("Camera Data " + value.charAt(13), value);

  int exposureStart = value.indexOf("Exposure") + 9;
  int exposureEnd = value.indexOf(' ', exposureStart);
  String exposure = value.substring(exposureStart, exposureEnd).trim();

  if (exposure.endsWith(",")) {
    exposure = exposure.substring(0, exposure.length() - 1);
  }

  metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
  parseWavelengths(value, metadata);
}

private void parseWavelengths(String value, HtmlMetadata metadata) {
  int emissionUnit = value.indexOf("nm");
  if (emissionUnit < 0) {
    return;
  }

  int parenthesis = value.lastIndexOf('(', emissionUnit);
  int slash = value.lastIndexOf('/', emissionUnit);

  if (slash < 0) {
    slash = emissionUnit;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(
      value.substring(parenthesis + 1, slash).trim()));

  int excitationUnit = value.indexOf("nm", emissionUnit + 3);
  if (excitationUnit < 0) {
    return;
  }

  int space = value.lastIndexOf(' ', excitationUnit);
  slash = value.lastIndexOf('/', excitationUnit);

  if (slash < 0) {
    slash = excitationUnit + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(
      value.substring(space + 1, slash).trim()));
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

private void parseDimensions(CoreMetadata metadata) {
  if (details == null) {
    return;
  }

  int previousNumber = 0;

  for (String token : details.split("\\s")) {
    if ("Wavelengths".equals(token)) {
      metadata.sizeC = previousNumber;
    }
    else if ("Frames".equals(token)) {
      metadata.sizeT = previousNumber;
    }
    else if ("Slices".equals(token)) {
      metadata.sizeZ = previousNumber;
    }

    try {
      previousNumber = Integer.parseInt(token);
    }
    catch (NumberFormatException e) {
      previousNumber = 0;
    }
  }
}

private void validatePixelFiles() throws FormatException {
  if (files.length == 0) {
    throw new FormatException("TIFF files not found.");
  }
}

private void initializePixelType(CoreMetadata metadata)
  throws FormatException, IOException
{
  if (isTiff) {
    tiff.setId(getFile(0));
    metadata.pixelType = tiff.getPixelType();
  }
  else {
    metadata.pixelType = determineRawPixelType();
  }
}

private int determineRawPixelType()
  throws FormatException, IOException
{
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

  return FormatTools.pixelTypeFromBytes(bytesPerPixel, false, false);
}

private void normalizeCoreMetadata(CoreMetadata metadata) {
  ensureMinimumDimensions(metadata);
  reconcileTimeDimension(metadata);
  setPixelProperties(metadata);
  reconcileImageCount(metadata);

  if (!isTiff && extCount > getSizeT()) {
    extCount = getSizeT() * getSizeC();
  }
}

private void ensureMinimumDimensions(CoreMetadata metadata) {
  if (getSizeZ() <= 0) {
    metadata.sizeZ = 1;
  }

  if (getSizeC() <= 0) {
    metadata.sizeC = 1;
  }
}

private void reconcileTimeDimension(CoreMetadata metadata) {
  int planesPerTimepoint = getSizeZ() * getSizeC();

  if (getSizeT() <= 0 ||
    getImageCount() % planesPerTimepoint == 0)
  {
    metadata.sizeT = getImageCount() / planesPerTimepoint;
    return;
  }

  metadata.imageCount = planesPerTimepoint * getSizeT();

  if (getImageCount() > files.length) {
    metadata.imageCount = files.length;
    metadata.sizeT = getImageCount() / planesPerTimepoint;
  }
}

private void setPixelProperties(CoreMetadata metadata) {
  metadata.dimensionOrder = "XYCTZ";
  metadata.rgb = isTiff && tiff.isRGB();
  metadata.interleaved = false;
  metadata.littleEndian = !isTiff || tiff.isLittleEndian();
  metadata.metadataComplete = true;
  metadata.indexed = isTiff && tiff.isIndexed();
  metadata.falseColor = false;
}

private void reconcileImageCount(CoreMetadata metadata) {
  int expectedImageCount =
    getSizeZ() * getSizeC() * getSizeT();

  if (getImageCount() != expectedImageCount) {
    metadata.imageCount = expectedImageCount;
  }
}

private void populateMetadata(HtmlMetadata htmlMetadata) {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  populateAcquisitionDate(store);

  if (getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM) {
    return;
  }

  populatePhysicalSizes(store);
  linkInstrument(store);
  populateChannels(store, htmlMetadata);
  populatePlanes(store, htmlMetadata);
}

private void populateAcquisitionDate(MetadataStore store) {
  if (finishTime == null) {
    return;
  }

  Timestamp timestamp = Timestamp.valueOf(
    DateTools.formatDate(finishTime, DATE_FORMAT));

  if (timestamp != null) {
    store.setImageAcquisitionDate(timestamp, 0);
  }
}

private void populatePhysicalSizes(MetadataStore store) {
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

private void populateChannels(
  MetadataStore store,
  HtmlMetadata metadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    populateEmissionWavelength(store, metadata, channel);
    populateExcitationWavelength(store, metadata, channel);
  }
}

private void populateEmissionWavelength(
  MetadataStore store,
  HtmlMetadata metadata,
  int channel)
{
  if (channel >= metadata.emissionWavelengths.size()) {
    return;
  }

  Length wavelength = FormatTools.getEmissionWavelength(
    metadata.emissionWavelengths.get(channel));

  if (wavelength != null) {
    store.setChannelEmissionWavelength(wavelength, 0, channel);
  }
}

private void populateExcitationWavelength(
  MetadataStore store,
  HtmlMetadata metadata,
  int channel)
{
  if (channel >= metadata.excitationWavelengths.size()) {
    return;
  }

  Length wavelength = FormatTools.getExcitationWavelength(
    metadata.excitationWavelengths.get(channel));

  if (wavelength != null) {
    store.setChannelExcitationWavelength(wavelength, 0, channel);
  }
}

private void populatePlanes(
  MetadataStore store,
  HtmlMetadata metadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    populatePlaneExposure(
      store, metadata.exposureTimes, plane, zct[1]);
    populatePlanePosition(
      store, metadata.zPositions, plane, zct[0]);
  }
}

private double calculateSecondsPerPlane() {
  long start = 0;
  long end = 0;

  if (startTime != null) {
    start = DateTools.getTime(startTime, DATE_FORMAT);
  }

  if (finishTime != null) {
    end = DateTools.getTime(
      finishTime, DateTools.ISO8601_FORMAT);
  }

  return (double) (end - start) / getImageCount() / 1000;
}

private void populatePlaneExposure(
  MetadataStore store,
  List<Double> exposureTimes,
  int plane,
  int channel)
{
  if (channel >= exposureTimes.size()) {
    return;
  }

  Double exposureTime = exposureTimes.get(channel);
  if (exposureTime != null) {
    store.setPlaneExposureTime(
      new Time(exposureTime, UNITS.SECOND), 0, plane);
  }
}

private void populatePlanePosition(
  MetadataStore store,
  List<Double> zPositions,
  int plane,
  int z)
{
  if (z >= zPositions.size()) {
    return;
  }

  Double zPosition = zPositions.get(z);
  Length xPosition = new Length(0d, UNITS.REFERENCEFRAME);
  Length yPosition = new Length(0d, UNITS.REFERENCEFRAME);
  Length zLength = zPosition == null
    ? null
    : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(xPosition, 0, plane);
  store.setPlanePositionY(yPosition, 0, plane);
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

  private void record(String file) {
    if (cfgFile == null && checkSuffix(file, CFG_SUFFIX)) {
      cfgFile = file;
    }

    if (anoFile == null && checkSuffix(file, ANO_SUFFIX)) {
      anoFile = file;
    }

    if (recFile == null && checkSuffix(file, REC_SUFFIX)) {
      recFile = file;
    }

    if (timFile == null && checkSuffix(file, TIM_SUFFIX)) {
      timFile = file;
    }

    if (csvFile == null && checkSuffix(file, CSV_SUFFIX)) {
      csvFile = file;
    }

    if (zpoFile == null && checkSuffix(file, ZPO_SUFFIX)) {
      zpoFile = file;
    }

    if (htmFile == null && checkSuffix(file, HTM_SUFFIX)) {
      htmFile = file;
    }
  }
}

private static final class ResolvedCompanionFiles {
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;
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
  private final List<Double> exposureTimes =
    new ArrayList<Double>();
  private final List<Double> zPositions =
    new ArrayList<Double>();
  private final List<Double> emissionWavelengths =
    new ArrayList<Double>();
  private final List<Double> excitationWavelengths =
    new ArrayList<Double>();
}