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
  FileDiscovery discovery = discoverFiles(
    id, workingDirectory.path, workingDirectory.entries);

  files = discovery.pixelFiles.toArray(
    new PixelsFile[discovery.pixelFiles.size()]);
  extCount = countExtensions(files);

  LOGGER.info("Finding image files");
  initializeImageCount();

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");
  String timFile = registerUsedFile(workingDirectory.path, discovery.timFile);
  String csvFile = registerUsedFile(workingDirectory.path, discovery.csvFile);
  String zpoFile = registerUsedFile(workingDirectory.path, discovery.zpoFile);
  String htmFile = registerUsedFile(workingDirectory.path, discovery.htmFile);

  registerUsedFile(workingDirectory.path, discovery.cfgFile);
  registerUsedFile(workingDirectory.path, discovery.anoFile);
  registerUsedFile(workingDirectory.path, discovery.recFile);

  parseCompanionMetadata(timFile, csvFile, zpoFile);

  HtmlMetadata htmlMetadata = parseHtmlMetadata(htmFile);
  CoreMetadata ms0 = core.get(0);
  parseDimensions(ms0);

  LOGGER.info("Populating metadata");
  validateImageFiles();
  initializePixelMetadata(ms0);
  normalizeDimensions(ms0);
  populateMetadataStore(htmlMetadata);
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
  Arrays.sort(entries);
  return new WorkingDirectory(path, entries);
}

private FileDiscovery discoverFiles(
  String id, String workingDirectory, String[] entries)
{
  FileDiscovery result = new FileDiscovery();
  String check = getBaseName(id);
  String prefix = null;

  for (int i = 0; i < entries.length; i++) {
    String entry = entries[i];
    int dot = entry.lastIndexOf('.');
    if (dot < 0) {
      continue;
    }

    String stem = entry.substring(0, dot);
    if (!matchesDataset(stem, check, prefix)) {
      continue;
    }

    prefix = stem;
    recordCompanionFile(result, entry);

    PixelsFile pixelFile = createPixelsFile(
      entry, workingDirectory, dot, i);
    if (pixelFile != null) {
      result.pixelFiles.add(pixelFile);
    }
  }

  return result;
}

private String getBaseName(String id) {
  int dot = id.lastIndexOf('.');
  String base = dot < 0 ? id : id.substring(0, dot);
  int separator = Math.max(
    base.lastIndexOf(File.separatorChar),
    base.lastIndexOf('/'));
  return base.substring(separator + 1);
}

private boolean matchesDataset(String stem, String check, String prefix) {
  return stem.startsWith(check) ||
    check.startsWith(stem) ||
    prefix != null && stem.startsWith(prefix);
}

private void recordCompanionFile(FileDiscovery result, String entry) {
  if (result.cfgFile == null && checkSuffix(entry, CFG_SUFFIX)) {
    result.cfgFile = entry;
  }
  if (result.anoFile == null && checkSuffix(entry, ANO_SUFFIX)) {
    result.anoFile = entry;
  }
  if (result.recFile == null && checkSuffix(entry, REC_SUFFIX)) {
    result.recFile = entry;
  }
  if (result.timFile == null && checkSuffix(entry, TIM_SUFFIX)) {
    result.timFile = entry;
  }
  if (result.csvFile == null && checkSuffix(entry, CSV_SUFFIX)) {
    result.csvFile = entry;
  }
  if (result.zpoFile == null && checkSuffix(entry, ZPO_SUFFIX)) {
    result.zpoFile = entry;
  }
  if (result.htmFile == null && checkSuffix(entry, HTM_SUFFIX)) {
    result.htmFile = entry;
  }
}

private PixelsFile createPixelsFile(
  String entry, String workingDirectory, int dot, int fileIndex)
{
  PixelsFile file = new PixelsFile();
  file.path = workingDirectory + entry;

  if (checkSuffix(entry, TiffReader.TIFF_SUFFIXES)) {
    configureTiffFile(file, entry, dot, fileIndex);
    return file;
  }

  try {
    file.firstIndex = parseFirstIndex(entry, dot);
    String extension = dot + 1 < entry.length()
      ? entry.substring(dot + 1) : "";
    file.extIndex = Integer.parseInt(extension, 16);
    isTiff = false;
    return file;
  }
  catch (NumberFormatException e) {
    LOGGER.debug("Failed to parse file extension", e);
    return null;
  }
}

private void configureTiffFile(
  PixelsFile file, String entry, int dot, int fileIndex)
{
  file.firstIndex = parseFirstIndex(entry, dot);

  if (hasIndexSeparator(entry, dot - 9)) {
    file.extIndex = Integer.parseInt(entry.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = fileIndex;
    file.extIndex = 0;
  }
}

private int parseFirstIndex(String entry, int dot) {
  if (hasIndexSeparator(entry, dot - 4)) {
    return Integer.parseInt(entry.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasIndexSeparator(String entry, int index) {
  return index >= 0 && index < entry.length() && entry.charAt(index) == '_';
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

private void initializeImageCount() {
  CoreMetadata ms0 = core.get(0);
  ms0.imageCount = 0;

  for (PixelsFile file : files) {
    allFiles.add(file.path);
    ms0.imageCount++;

    if (file.firstIndex < 0 && files.length > extCount) {
      ms0.imageCount += ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private String registerUsedFile(String workingDirectory, String file) {
  if (file == null) {
    return null;
  }

  addUsedFile(workingDirectory, file);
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
  else if (zpoFile != null) {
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
    else {
      parseHtmlKeyValue(tokens[i], tokens[i + 1]);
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

private void parseExposure(String token, HtmlMetadata metadata) {
  addGlobalMeta("Camera Data " + token.charAt(13), token);

  int exposureIndex = token.indexOf("Exposure") + 9;
  int valueEnd = token.indexOf(' ', exposureIndex);
  String exposure = token.substring(exposureIndex, valueEnd).trim();
  if (exposure.endsWith(",")) {
    exposure = exposure.substring(0, exposure.length() - 1);
  }

  metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
  parseWavelengths(token, metadata);
}

private void parseWavelengths(String token, HtmlMetadata metadata) {
  int emissionIndex = token.indexOf("nm");
  if (emissionIndex < 0) {
    return;
  }

  int parenthesis = token.lastIndexOf('(', emissionIndex);
  int slash = token.lastIndexOf('/', emissionIndex);
  if (slash < 0) {
    slash = emissionIndex;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(token.substring(parenthesis + 1, slash).trim()));

  int excitationIndex = token.indexOf("nm", emissionIndex + 3);
  if (excitationIndex < 0) {
    return;
  }

  int space = token.lastIndexOf(' ', excitationIndex);
  slash = token.lastIndexOf('/', excitationIndex);
  if (slash < 0) {
    slash = excitationIndex + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(token.substring(space + 1, slash).trim()));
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
      // Ignore non-numeric HTML content.
    }
  }
}

private void parseHtmlKeyValue(String key, String value) {
  key = key.trim();
  if (!key.isEmpty()) {
    parseKeyValue(key, value.trim());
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
    metadata.pixelType = determineRawPixelType();
  }
}

private int determineRawPixelType() throws IOException {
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
  Length sizeX = FormatTools.getPhysicalSizeX(pixelSizeX);
  Length sizeY = FormatTools.getPhysicalSizeY(pixelSizeY);

  if (sizeX != null) {
    store.setPixelsPhysicalSizeX(sizeX, 0);
  }
  if (sizeY != null) {
    store.setPixelsPhysicalSizeY(sizeY, 0);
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
    setEmissionWavelength(store, htmlMetadata, channel);
    setExcitationWavelength(store, htmlMetadata, channel);
  }
}

private void setEmissionWavelength(
  MetadataStore store, HtmlMetadata metadata, int channel)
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

private void setExcitationWavelength(
  MetadataStore store, HtmlMetadata metadata, int channel)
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
  MetadataStore store, HtmlMetadata htmlMetadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);
    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    setPlaneExposure(store, htmlMetadata, plane, zct[1]);
    setPlanePosition(store, htmlMetadata, plane, zct[0]);
  }
}

private double calculateSecondsPerPlane() {
  long start = startTime == null
    ? 0 : DateTools.getTime(startTime, DATE_FORMAT);
  long end = finishTime == null
    ? 0 : DateTools.getTime(finishTime, DateTools.ISO8601_FORMAT);

  return (double) (end - start) / getImageCount() / 1000;
}

private void setPlaneExposure(
  MetadataStore store, HtmlMetadata metadata, int plane, int channel)
{
  if (channel >= metadata.exposureTimes.size()) {
    return;
  }

  Double exposure = metadata.exposureTimes.get(channel);
  if (exposure != null) {
    store.setPlaneExposureTime(
      new Time(exposure, UNITS.SECOND), 0, plane);
  }
}

private void setPlanePosition(
  MetadataStore store, HtmlMetadata metadata, int plane, int z)
{
  if (z >= metadata.zPositions.size()) {
    return;
  }

  Double zPosition = metadata.zPositions.get(z);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length zLength = zPosition == null
    ? null : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(zLength, 0, plane);
}

private static final class WorkingDirectory {
  private final String path;
  private final String[] entries;

  private WorkingDirectory(String path, String[] entries) {
    this.path = path;
    this.entries = entries;
  }
}

private static final class FileDiscovery {
  private final List<PixelsFile> pixelFiles =
    new ArrayList<PixelsFile>();

  private String cfgFile;
  private String anoFile;
  private String recFile;
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;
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