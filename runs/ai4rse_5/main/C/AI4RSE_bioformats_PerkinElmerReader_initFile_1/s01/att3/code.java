protected void initFile(String id) throws FormatException, IOException {
  if (currentId != null && (id.equals(currentId) || isUsedFile(id))) {
    return;
  }

  LOGGER.info("Finding HTML companion file");
  id = findHtmlCompanion(id);
  super.initFile(id);

  allFiles = new ArrayList<String>();

  WorkingDirectory workingDirectory = getWorkingDirectory(id);
  DatasetFiles dataset = findDatasetFiles(id, workingDirectory);

  files = dataset.pixelFiles.toArray(new PixelsFile[dataset.pixelFiles.size()]);
  extCount = countExtensions(files);

  CoreMetadata metadata = core.get(0);
  initializeImageCount(metadata);

  tiff = new MinimalTiffReader();

  LOGGER.info("Parsing metadata values");
  registerCompanionFiles(workingDirectory.path, dataset);
  parseCompanionMetadata(dataset);

  HtmlMetadata htmlMetadata = parseHtmlMetadata(dataset.htmFile);
  parseDimensions(metadata);

  LOGGER.info("Populating metadata");
  initializeCoreMetadata(metadata);
  populateMetadata(htmlMetadata);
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
    if (!entry.startsWith(".") && checkSuffix(entry, HTM_SUFFIX)) {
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

private DatasetFiles findDatasetFiles(
  String id, WorkingDirectory workingDirectory)
{
  LOGGER.info("Searching for all metadata companion files");

  DatasetFiles dataset = new DatasetFiles();
  String expectedStem = getFileStem(id);
  String prefix = null;

  Arrays.sort(workingDirectory.entries);

  for (int index = 0; index < workingDirectory.entries.length; index++) {
    String entry = workingDirectory.entries[index];
    int dot = entry.lastIndexOf('.');

    if (dot < 0) {
      continue;
    }

    String stem = entry.substring(0, dot);
    if (!belongsToDataset(stem, expectedStem, prefix)) {
      continue;
    }

    prefix = stem;
    captureCompanionFile(dataset, entry);

    PixelsFile pixelFile =
      createPixelsFile(entry, workingDirectory.path, dot, index);
    if (pixelFile != null) {
      dataset.pixelFiles.add(pixelFile);
    }
  }

  return dataset;
}

private String getFileStem(String id) {
  int dot = id.lastIndexOf('.');
  String stem = dot < 0 ? id : id.substring(0, dot);
  int separator = stem.lastIndexOf(File.separator);
  return stem.substring(separator + 1);
}

private boolean belongsToDataset(
  String stem, String expectedStem, String prefix)
{
  return stem.startsWith(expectedStem) ||
    expectedStem.startsWith(stem) ||
    (prefix != null && stem.startsWith(prefix));
}

private void captureCompanionFile(DatasetFiles dataset, String entry) {
  if (dataset.cfgFile == null && checkSuffix(entry, CFG_SUFFIX)) {
    dataset.cfgFile = entry;
  }
  if (dataset.anoFile == null && checkSuffix(entry, ANO_SUFFIX)) {
    dataset.anoFile = entry;
  }
  if (dataset.recFile == null && checkSuffix(entry, REC_SUFFIX)) {
    dataset.recFile = entry;
  }
  if (dataset.timFile == null && checkSuffix(entry, TIM_SUFFIX)) {
    dataset.timFile = entry;
  }
  if (dataset.csvFile == null && checkSuffix(entry, CSV_SUFFIX)) {
    dataset.csvFile = entry;
  }
  if (dataset.zpoFile == null && checkSuffix(entry, ZPO_SUFFIX)) {
    dataset.zpoFile = entry;
  }
  if (dataset.htmFile == null && checkSuffix(entry, HTM_SUFFIX)) {
    dataset.htmFile = entry;
  }
}

private PixelsFile createPixelsFile(
  String entry, String directory, int dot, int entryIndex)
{
  PixelsFile file = new PixelsFile();
  file.path = directory + entry;
  file.firstIndex = parseFirstIndex(entry, dot);

  if (checkSuffix(entry, TiffReader.TIFF_SUFFIXES)) {
    initializeTiffFileIndices(file, entry, dot, entryIndex);
    return file;
  }

  try {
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

private void initializeTiffFileIndices(
  PixelsFile file, String entry, int dot, int entryIndex)
{
  if (hasUnderscoreAt(entry, dot - 9)) {
    file.extIndex = Integer.parseInt(entry.substring(dot - 8, dot - 4));
  }
  else {
    file.firstIndex = entryIndex;
    file.extIndex = 0;
  }
}

private int parseFirstIndex(String entry, int dot) {
  if (hasUnderscoreAt(entry, dot - 4)) {
    return Integer.parseInt(entry.substring(dot - 3, dot));
  }
  return -1;
}

private boolean hasUnderscoreAt(String value, int index) {
  return index >= 0 &&
    index < value.length() &&
    value.charAt(index) == '_';
}

private int countExtensions(PixelsFile[] pixelFiles) {
  LOGGER.info("Finding image files");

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
      metadata.imageCount +=
        ((files.length - 1) / (extCount - 1)) - 1;
    }
  }
}

private void registerCompanionFiles(
  String workingDirectory, DatasetFiles dataset)
{
  addUsedFile(workingDirectory, dataset.cfgFile);
  addUsedFile(workingDirectory, dataset.anoFile);
  addUsedFile(workingDirectory, dataset.recFile);

  dataset.timFile = registerUsedFile(workingDirectory, dataset.timFile);
  dataset.csvFile = registerUsedFile(workingDirectory, dataset.csvFile);
  dataset.zpoFile = registerUsedFile(workingDirectory, dataset.zpoFile);
  dataset.htmFile = registerUsedFile(workingDirectory, dataset.htmFile);
}

private String registerUsedFile(String workingDirectory, String file) {
  addUsedFile(workingDirectory, file);
  return file == null ? null : allFiles.get(allFiles.size() - 1);
}

private void parseCompanionMetadata(DatasetFiles dataset)
  throws IOException
{
  if (dataset.timFile != null) {
    parseTimFile(dataset.timFile);
  }
  if (dataset.csvFile != null) {
    parseCSVFile(dataset.csvFile);
  }
  if (dataset.zpoFile != null && dataset.csvFile == null) {
    parseZpoFile(dataset.zpoFile);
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
  removeMarkupTokens(tokens);

  int index = 0;
  while (index < tokens.length - 1) {
    String token = tokens[index];

    if (token.indexOf("Exposure") >= 0) {
      parseExposure(token, metadata);
      index++;
    }
    else if ("Slice Z positions".equals(tokens[index + 1].trim())) {
      parseZPositions(tokens, index + 2, metadata.zPositions);
      index += 2;
    }
    else {
      parseHtmlKeyValue(token, tokens[index + 1]);
      index += 2;
    }
  }

  return metadata;
}

private void removeMarkupTokens(String[] tokens) {
  for (int index = 0; index < tokens.length; index++) {
    if (tokens[index].indexOf('<') >= 0) {
      tokens[index] = "";
    }
  }
}

private void parseHtmlKeyValue(String key, String value) {
  key = key.trim();
  if (!key.isEmpty()) {
    parseKeyValue(key, value.trim());
  }
}

private void parseExposure(String token, HtmlMetadata metadata) {
  if (token.length() > 13) {
    addGlobalMeta("Camera Data " + token.charAt(13), token);
  }
  else {
    addGlobalMeta("Camera Data", token);
  }

  int exposureStart = token.indexOf("Exposure") + 9;
  int exposureEnd = token.indexOf(' ', exposureStart);
  if (exposureEnd < 0) {
    exposureEnd = token.length();
  }

  String exposure = token.substring(exposureStart, exposureEnd).trim();
  if (exposure.endsWith(",")) {
    exposure = exposure.substring(0, exposure.length() - 1);
  }

  metadata.exposureTimes.add(Double.parseDouble(exposure) / 1000);
  parseWavelengths(token, metadata);
}

private void parseWavelengths(String token, HtmlMetadata metadata) {
  int emissionNm = token.indexOf("nm");
  if (emissionNm < 0) {
    return;
  }

  int parenthesis = token.lastIndexOf('(', emissionNm);
  int slash = token.lastIndexOf('/', emissionNm);
  if (slash < 0) {
    slash = emissionNm;
  }

  metadata.emissionWavelengths.add(
    DataTools.parseDouble(
      token.substring(parenthesis + 1, slash).trim()));

  int excitationNm = token.indexOf("nm", emissionNm + 3);
  if (excitationNm < 0) {
    return;
  }

  int space = token.lastIndexOf(' ', excitationNm);
  slash = token.lastIndexOf('/', excitationNm);
  if (slash < 0) {
    slash = excitationNm + 2;
  }

  metadata.excitationWavelengths.add(
    DataTools.parseDouble(
      token.substring(space + 1, slash).trim()));
}

private void parseZPositions(
  String[] tokens, int start, List<Double> zPositions)
{
  for (int index = start; index < tokens.length; index++) {
    String token = tokens[index].trim();
    if (token.isEmpty()) {
      continue;
    }

    try {
      zPositions.add(DataTools.parseDouble(token));
    }
    catch (NumberFormatException e) {
      // Ignore non-numeric HTML content.
    }
  }
}

private void parseDimensions(CoreMetadata metadata) {
  if (details == null) {
    return;
  }

  int previousNumber = 0;
  for (String token : details.split("\\s")) {
    applyDimension(metadata, token, previousNumber);

    try {
      previousNumber = Integer.parseInt(token);
    }
    catch (NumberFormatException e) {
      previousNumber = 0;
    }
  }
}

private void applyDimension(
  CoreMetadata metadata, String token, int value)
{
  if ("Wavelengths".equals(token)) {
    metadata.sizeC = value;
  }
  else if ("Frames".equals(token)) {
    metadata.sizeT = value;
  }
  else if ("Slices".equals(token)) {
    metadata.sizeZ = value;
  }
}

private void initializeCoreMetadata(CoreMetadata metadata)
  throws FormatException, IOException
{
  if (files.length == 0) {
    throw new FormatException("TIFF files not found.");
  }

  initializePixelType(metadata);
  normalizeDimensions(metadata);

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

private void initializePixelType(CoreMetadata metadata)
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

private void populateMetadata(HtmlMetadata htmlMetadata) {
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);
  populateAcquisitionDate(store);

  if (getMetadataOptions().getMetadataLevel() ==
    MetadataLevel.MINIMUM)
  {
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
  MetadataStore store, HtmlMetadata metadata)
{
  for (int channel = 0; channel < getEffectiveSizeC(); channel++) {
    populateEmissionWavelength(
      store, metadata.emissionWavelengths, channel);
    populateExcitationWavelength(
      store, metadata.excitationWavelengths, channel);
  }
}

private void populateEmissionWavelength(
  MetadataStore store, List<Double> wavelengths, int channel)
{
  if (channel >= wavelengths.size()) {
    return;
  }

  Length wavelength =
    FormatTools.getEmissionWavelength(wavelengths.get(channel));
  if (wavelength != null) {
    store.setChannelEmissionWavelength(wavelength, 0, channel);
  }
}

private void populateExcitationWavelength(
  MetadataStore store, List<Double> wavelengths, int channel)
{
  if (channel >= wavelengths.size()) {
    return;
  }

  Length wavelength =
    FormatTools.getExcitationWavelength(wavelengths.get(channel));
  if (wavelength != null) {
    store.setChannelExcitationWavelength(wavelength, 0, channel);
  }
}

private void populatePlanes(
  MetadataStore store, HtmlMetadata metadata)
{
  double secondsPerPlane = calculateSecondsPerPlane();

  for (int plane = 0; plane < getImageCount(); plane++) {
    int[] zct = getZCTCoords(plane);

    store.setPlaneDeltaT(
      new Time(plane * secondsPerPlane, UNITS.SECOND), 0, plane);

    populatePlaneExposure(
      store, metadata.exposureTimes, zct[1], plane);
    populatePlanePosition(
      store, metadata.zPositions, zct[0], plane);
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
  MetadataStore store, List<Double> exposureTimes,
  int channel, int plane)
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

private void populatePlanePosition(
  MetadataStore store, List<Double> zPositions,
  int zIndex, int plane)
{
  if (zIndex >= zPositions.size()) {
    return;
  }

  Double zPosition = zPositions.get(zIndex);
  Length x = new Length(0d, UNITS.REFERENCEFRAME);
  Length y = new Length(0d, UNITS.REFERENCEFRAME);
  Length z = zPosition == null
    ? null
    : new Length(zPosition, UNITS.REFERENCEFRAME);

  store.setPlanePositionX(x, 0, plane);
  store.setPlanePositionY(y, 0, plane);
  store.setPlanePositionZ(z, 0, plane);
}

private static final class WorkingDirectory {
  private final String path;
  private final String[] entries;

  private WorkingDirectory(String path, String[] entries) {
    this.path = path;
    this.entries = entries;
  }
}

private final class DatasetFiles {
  private String cfgFile;
  private String anoFile;
  private String recFile;
  private String timFile;
  private String csvFile;
  private String zpoFile;
  private String htmFile;
  private final List<PixelsFile> pixelFiles =
    new ArrayList<PixelsFile>();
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