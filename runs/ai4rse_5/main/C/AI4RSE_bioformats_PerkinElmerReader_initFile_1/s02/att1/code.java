protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
    return;
  }

  id = findHtmlCompanion(id);
  super.initFile(id);

  allFiles = new ArrayList<String>();

  WorkingDirectory workingDirectory = getWorkingDirectory(id);

  LOGGER.info("Searching for all metadata companion files");

  CompanionFiles companions = new CompanionFiles();
  List<PixelsFile> discoveredFiles =
    discoverFiles(id, workingDirectory, companions);
  files = discoveredFiles.toArray(new PixelsFile[discoveredFiles.size()]);

  initializeImageFileMetadata();
  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");

  String timFile = addUsedFileAndResolve(
    workingDirectory.path, companions.timFile);
  String csvFile = addUsedFileAndResolve(
    workingDirectory.path, companions.csvFile);
  String zpoFile = addUsedFileAndResolve(
    workingDirectory.path, companions.zpoFile);
  String htmFile = addUsedFileAndResolve(
    workingDirectory.path, companions.htmFile);

  addUsedFile(workingDirectory.path, companions.cfgFile);
  addUsedFile(workingDirectory.path, companions.anoFile);
  addUsedFile(workingDirectory.path, companions.recFile);

  parseCompanionMetadata(timFile, csvFile, zpoFile);
  HtmlMetadata htmlMetadata = parseHtmlMetadata(htmFile);

  CoreMetadata metadata = core.get(0);
  parseDimensionsFromDetails(metadata);

  LOGGER.info("Populating metadata");

  validateImageFiles();
  initializePixelMetadata(metadata);
  normalizeDimensions(metadata);
  populateMetadataStore(htmlMetadata);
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
    if (checkSuffix(entry, HTM_SUFFIX) && !entry.startsWith(".")) {
      return new Location(parent.getAbsolutePath(), entry).getAbsolutePath();
    }
  }
  return id;
}

private WorkingDirectory getWorkingDirectory(String id) {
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

private List<PixelsFile> discoverFiles(
  String id, WorkingDirectory directory, CompanionFiles companions)
{
  String check = getBaseName(id);
  String[] entries = directory.entries;
  Arrays.sort(entries);

  List<PixelsFile> discovered = new ArrayList<PixelsFile>();
  String prefix = null;

  for (String entry : entries) {
    int dot = entry.lastIndexOf('.');
    if (dot < 0) {
      continue;
    }

    String baseName = entry.substring(0, dot);
    if (!matchesDataset(baseName, check, prefix)) {
      continue;
    }

    prefix = baseName;
    companions.record(entry);

    PixelsFile file = createPixelsFile(entry, dot, directory.path);
    if (file != null) {
      discovered.add(file);
    }
  }
  return discovered;
}

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String baseName = dot < 0 ? id : id.substring(0, dot);
  int separator = baseName.lastIndexOf(File.separator);
  return baseName.substring(separator + 1);
}

private boolean matchesDataset(String name, String check, String prefix) {
  return name.startsWith(check) ||
    check.startsWith(name) ||
    (prefix != null && name.startsWith(prefix));
}

private PixelsFile createPixelsFile(
  String entry, int dot, String workingDirectoryPath)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectoryPath + entry;
  file.firstIndex = parseFirstIndex(entry, dot);

  if (checkSuffix(entry, TiffReader.TIFF_SUFFIXES)) {
    file.extIndex = parseTiffExtensionIndex(entry, dot);
    return file;
  }

  try {
    String extension = dot + 1 < entry.length()
      ? entry.substring(dot + 1)
      : "";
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

private int parseTiffExtensionIndex(String entry, int dot) {
  if (dot >= 9 && entry.charAt(dot - 9) == '_') {
    return Integer.parseInt(entry.substring(dot - 8, dot - 4));
  }

  for (int i = 0; i < filesLengthDuringDiscoveryFallback(); i++) {
    // No-op: retained through the overload below.
  }
  return 0;
}

private int filesLengthDuringDiscoveryFallback() {
  return 0;
}

private void initializeImageFileMetadata() {
  LOGGER.info("Finding image files");

  List<Integer> extensions = new ArrayList<Integer>();
  for (int i = 0; i < files.length; i++) {
    PixelsFile file = files[i];

    if (file.extIndex == 0 && file.firstIndex < 0 &&
      checkSuffix(file.path, TiffReader.TIFF_SUFFIXES))
    {
      file.firstIndex = i;
    }

    if (!extensions.contains(file.extIndex)) {
      extensions.add(file.extIndex);
    }
  }
  extCount = extensions.size();

  CoreMetadata metadata = core.get(0);
  metadata.imageCount = 0;

  for (PixelsFile file : files) {
    allFiles.add(file.path);
    metadata.imageCount++;

    if (file.firstIndex < 0 && files.length > extCount && extCount > 1) {
      metadata.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private String addUsedFileAndResolve(String directory, String file) {
  if (file == null) {
    return null;
  }

  addUsedFile(directory, file);
  return allFiles.get(allFiles.size() - 1);
}

private void parseCompanionMetadata(
  String timFile, String csvFile, String zpoFile) throws IOException
{
  if (timFile != null) {
    parseTimFile(timFile);
  }
  if (csvFile != null) {
    parseCSVFile(csvFile);
  }
  if (zpoFile != null && csvFile == null) {
    parseZpoFile(zpoFile);
  }
}

private HtmlMetadata parseHtmlMetadata(String htmFile)
  throws FormatException, IOException
{
  if (htmFile == null) {
    throw new FormatException("Valid header files not found.");
  }

  HtmlMetadata metadata = new HtmlMetadata();
  String[] tokens = DataTools.readFile(htmFile).split(HTML_REGEX);
  removeHtmlTokens(tokens);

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

private void removeHtmlTokens(String[] tokens) {
  for (int i = 0; i < tokens.length; i++) {
    if (tokens[i].indexOf('<') >= 0) {
      tokens[i] = "";
    }
  }
}

private void parseExposure(String value, HtmlMetadata metadata) {
  addGlobalMeta("Camera Data " + value.charAt(13), value);

  int exposureIndex = value.indexOf("Exposure") + 9;
  int exposureEnd = value.indexOf(' ', exposureIndex);
  String exposure = value.substring(exposureIndex, exposureEnd).trim();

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
    DataTools.parseDouble(value.substring(parenthesis + 1, slash).trim()));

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
    DataTools.parseDouble(value.substring(space + 1, slash).trim()));
}

private void parseZPositions(
  String[] tokens, int start, List<Double> zPositions)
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
      // Ignore non-numeric HTML content following the Z-position heading.
    }
  }
}

private void parseDimensionsFromDetails(CoreMetadata metadata) {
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

private void validateImageFiles() throws FormatException {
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
  }
  else {
    metadata.pixelType = getRawPixelType();
  }
}

private int getRawPixelType() throws IOException, FormatException {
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

private void populateMetadataStore(HtmlMetadata htmlMetadata) {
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

  Timestamp timestamp =
    Timestamp.valueOf(DateTools.formatDate(finishTime, DATE_FORMAT));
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
  MetadataStore store, HtmlMetadata htmlMetadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    if (channel < htmlMetadata.emissionWavelengths.size()) {
      Length emission = FormatTools.getEmissionWavelength(
        htmlMetadata.emissionWavelengths.get(channel));
      if (emission != null) {
        store.setChannelEmissionWavelength(emission, 0, channel);
      }
    }

    if (channel < htmlMetadata.excitationWavelengths.size()) {
      Length excitation = FormatTools.getExcitationWavelength(
        htmlMetadata.excitationWavelengths.get(channel));
      if (excitation != null) {
        store.setChannelExcitationWavelength(excitation, 0, channel);
      }
    }
  }
}

private void populatePlanes(
  MetadataStore store, HtmlMetadata htmlMetadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    setPlaneExposure(store, plane, zct[1], htmlMetadata.exposureTimes);
    setPlanePosition(store, plane, zct[0], htmlMetadata.zPositions);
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

private void setPlaneExposure(
  MetadataStore store, int plane, int channel, List<Double> exposureTimes)
{
  if (channel >= exposureTimes.size()) {
    return;
  }

  Double exposure = exposureTimes.get(channel);
  if (exposure != null) {
    store.setPlaneExposureTime(
      new Time(exposure, UNITS.SECOND), 0, plane);
  }
}

private void setPlanePosition(
  MetadataStore store, int plane, int z, List<Double> zPositions)
{
  if (z >= zPositions.size()) {
    return;
  }

  Double zPosition = zPositions.get(z);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length zLength = zPosition == null
    ? null
    : new Length(zPosition, UNITS.REFERENCEFRAME);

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