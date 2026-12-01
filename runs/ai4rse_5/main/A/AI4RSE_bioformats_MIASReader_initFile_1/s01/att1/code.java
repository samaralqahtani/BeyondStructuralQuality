protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFile(findCompanionTiff(id));
    return;
  }

  if (!isGroupFiles()) {
    initSingleFile(id);
    return;
  }

  LOGGER.info("Building list of TIFF files");

  analysisFiles = new ArrayList<AnalysisFile>();

  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = findPlateDirectory(baseFile);
  String plateName = plate.getName();
  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  Location experiment = plate.getParentFile();

  collectExperimentAnalysisFiles(experiment, plateNumber);

  List<String> wellDirectories = collectPlateFiles(plate);
  WellLayout layout = initializeWells(wellDirectories);

  populateCoreMetadata(layout);
  populateAnalysisMetadata();

  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  int nWells = wellDirectories.size();
  determineWellColumns(nWells);
  populatePlateMetadata(store, nWells);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(
      store, experiment, plateName, nWells, level);
  }
}

private String findCompanionTiff(String id)
  throws FormatException, IOException
{
  Location base = new Location(id).getAbsoluteFile();
  Location plate = findPlateForAnalysisFile(base);

  String[] plateEntries = sortedList(plate);
  for (String entry : plateEntries) {
    if (!entry.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, entry);
    for (String file : sortedList(well)) {
      String path = new Location(well, file).getAbsolutePath();
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        return path;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location findPlateForAnalysisFile(Location base)
  throws FormatException
{
  Location parent = base.getParentFile();
  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedList(experiment);
    if (plates.length == 0) {
      throw new FormatException("Could not locate a plate directory.");
    }
    return new Location(experiment, plates[0]);
  }

  Location plate = parent;
  if ("results".equals(plate.getName())) {
    plate = plate.getParentFile();
  }
  return plate;
}

private void initSingleFile(String id) throws FormatException, IOException {
  tiffs = new String[][] {{id}};
  readers = new MinimalTiffReader[][] {{new MinimalTiffReader()}};

  TiffReader reader = new TiffReader();
  try {
    reader.setMetadataStore(getMetadataStore());
    reader.setId(id);

    core = new ArrayList<CoreMetadata>(reader.getCoreMetadataList());
    metadataStore = reader.getMetadataStore();

    for (Map.Entry<String, Object> entry :
      reader.getGlobalMetadata().entrySet())
    {
      addGlobalMeta(entry.getKey(), entry.getValue());
    }
  }
  finally {
    reader.close();
  }

  tileRows = 1;
  tileCols = 1;
}

private Location findPlateDirectory(Location baseFile) {
  Location plate = baseFile.getParentFile().getParentFile();
  String name = plate.getName();

  if (!isPlateDirectoryName(name)) {
    plate = plate.getParentFile();
  }
  return plate;
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    name.length() > 3 && name.replaceAll("\\d", "").startsWith("-");
}

private void collectExperimentAnalysisFiles(
  Location experiment, int plateNumber)
{
  for (String directory : sortedList(experiment)) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    for (String result : sortedList(batchResults)) {
      Location file = new Location(batchResults, result);

      if (result.startsWith("NEO_Results")) {
        resultFile = file.getAbsolutePath();
        addAnalysisFile(resultFile, null, null);
      }
      else if (result.startsWith("NEO_PlateOutput_")) {
        int resultPlate = Integer.parseInt(result.substring(16, 19));
        if (resultPlate == plateNumber) {
          addAnalysisFile(file.getAbsolutePath(), 0, null);
        }
      }
    }
  }
}

private List<String> collectPlateFiles(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();

  for (String entry : sortedList(plate)) {
    Location file = new Location(plate, entry);
    String name = file.getName();

    if (isWellDirectoryName(name) && isValidWellDirectory(file)) {
      wellDirectories.add(file.getAbsolutePath());
    }
    else if ("results".equals(name)) {
      collectPlateAnalysisFiles(file);
    }
    else if ("Nugenesistemplate.txt".equals(name)) {
      templateFile = file.getAbsolutePath();
    }
  }

  return wellDirectories;
}

private boolean isWellDirectoryName(String name) {
  return name.startsWith("Well") || name.length() == 4;
}

private boolean isValidWellDirectory(Location well) {
  String[] entries = well.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    if (entry.toLowerCase().endsWith(".tif") ||
      new Location(well, entry).isDirectory())
    {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String result : sortedList(resultsDirectory)) {
    if (isProprietaryStateFile(result)) {
      continue;
    }

    Integer well = null;
    if (result.toLowerCase().startsWith("well")) {
      well = Integer.parseInt(result.substring(4, 8)) - 1;
    }

    addAnalysisFile(
      new Location(resultsDirectory, result).getAbsolutePath(), 0, well);
  }
}

private boolean isProprietaryStateFile(String name) {
  return name.endsWith(".sav") ||
    name.endsWith(".dsv") ||
    name.endsWith(".dat");
}

private void addAnalysisFile(
  String filename, Integer plateIndex, Integer wellIndex)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;

  if (plateIndex != null) {
    analysisFile.plate = plateIndex;
  }
  if (wellIndex != null) {
    analysisFile.well = wellIndex;
  }

  analysisFiles.add(analysisFile);
}

private WellLayout initializeWells(List<String> wellDirectories)
  throws FormatException
{
  int nWells = wellDirectories.size();

  LOGGER.debug("Found {} wells.", nWells);

  readers = new MinimalTiffReader[nWells][];
  tiffs = new String[nWells][];
  wellNumber = new int[nWells];

  WellLayout layout = new WellLayout(nWells);
  String[] wells = wellDirectories.toArray(new String[nWells]);
  Arrays.sort(wells);

  for (int wellIndex = 0; wellIndex < nWells; wellIndex++) {
    initializeWell(wells[wellIndex], wellIndex, layout);
  }

  return layout;
}

private void initializeWell(
  String wellPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location well = new Location(wellPath);
  wellNumber[wellIndex] = parseWellNumber(well.getName());

  String[] wellEntries = sortedList(well);
  List<String> tiffFiles = collectTiffFiles(well, wellEntries);

  if (tiffFiles.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectTiffsFromChannelDirectories(
      well, wellEntries, tiffFiles, layout, wellIndex);
  }

  if (tiffFiles.isEmpty()) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  String[] files = tiffFiles.toArray(new String[0]);
  analyzeFilePattern(files[0], wellIndex, layout);

  Arrays.sort(files);
  tiffs[wellIndex] = files;
  readers[wellIndex] = createReaders(files.length);

  LOGGER.debug("Well {} has {} files.", wellIndex, files.length);
}

private int parseWellNumber(String wellName) {
  return Integer.parseInt(wellName.replaceAll("Well", "")) - 1;
}

private List<String> collectTiffFiles(
  Location directory, String[] entries)
{
  List<String> files = new ArrayList<String>();
  for (String entry : entries) {
    if (isTiff(entry)) {
      files.add(new Location(directory, entry).getAbsolutePath());
    }
  }
  return files;
}

private void collectTiffsFromChannelDirectories(
  Location well,
  String[] wellEntries,
  List<String> files,
  WellLayout layout,
  int wellIndex)
{
  for (String entry : wellEntries) {
    Location channelDirectory = new Location(well, entry);
    if (entry.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    layout.channelCounts[wellIndex]++;
    files.addAll(
      collectTiffFiles(channelDirectory, sortedList(channelDirectory)));
  }
}

private boolean isTiff(String filename) {
  String lowerCaseName = filename.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private void analyzeFilePattern(
  String firstTiffPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();

  List<String> names = new ArrayList<String>();
  for (String name : sortedList(parent, false)) {
    names.add(new Location(parent, name).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null, names.toArray(new String[names.size()]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();

  layout.orders[wellIndex] = "XY";
  for (int block = blocks.length - 1; block >= 0; block--) {
    processPatternBlock(
      normalizePatternBlock(blocks[block]),
      block,
      counts[block],
      wellIndex,
      layout);
  }
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf("_") + 1);
}

private void processPatternBlock(
  String block,
  int blockIndex,
  int count,
  int wellIndex,
  WellLayout layout)
  throws FormatException
{
  if ("z".equals(block)) {
    layout.zCounts[wellIndex] = count;
    layout.orders[wellIndex] += 'Z';
  }
  else if ("t".equals(block)) {
    layout.timeCounts[wellIndex] = count;
    layout.orders[wellIndex] += 'T';
  }
  else if ("mode".equals(block)) {
    layout.channelCounts[wellIndex] = count;
    layout.orders[wellIndex] += 'C';
  }
  else if ("im".equals(block)) {
    tileRows = count;
  }
  else if (block.length() == 0) {
    tileCols = count;
  }
  else if (isNumericBlock(block)) {
    processNumericPatternBlock(
      blockIndex, count, wellIndex, layout);
  }
  else {
    throw new FormatException("Unsupported block '" + block);
  }
}

private boolean isNumericBlock(String block) {
  return block.replaceAll("\\d", "").length() == 0;
}

private void processNumericPatternBlock(
  int blockIndex,
  int count,
  int wellIndex,
  WellLayout layout)
{
  switch (blockIndex) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 0:
      layout.zCounts[wellIndex] = count;
      layout.orders[wellIndex] += 'Z';
      break;
    case 1:
      layout.timeCounts[wellIndex] = count;
      layout.orders[wellIndex] += 'T';
      break;
    default:
      break;
  }
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] result = new MinimalTiffReader[count];
  for (int i = 0; i < count; i++) {
    result[i] = new MinimalTiffReader();
  }
  return result;
}

private void populateCoreMetadata(WellLayout layout)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  int seriesCount = tiffs.length;
  bpp = new int[seriesCount];

  readers[0][0].setId(tiffs[0][0]);
  tileWidth = readers[0][0].getSizeX();
  tileHeight = readers[0][0].getSizeY();

  tileCols = defaultToOne(tileCols);
  tileRows = defaultToOne(tileRows);

  core.clear();
  for (int series = 0; series < seriesCount; series++) {
    CoreMetadata metadata = createCoreMetadata(series, layout);
    core.add(metadata);
    bpp[series] = FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  int series, WellLayout layout)
{
  MinimalTiffReader referenceReader = readers[0][0];
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = defaultToOne(layout.zCounts[series]);
  metadata.sizeC = defaultToOne(layout.channelCounts[series]);
  metadata.sizeT = defaultToOne(layout.timeCounts[series]);

  metadata.sizeX = tileWidth * tileCols;
  metadata.sizeY = tileHeight * tileRows;
  metadata.pixelType = referenceReader.getPixelType();
  metadata.sizeC *= referenceReader.getSizeC();
  metadata.rgb = referenceReader.isRGB();
  metadata.littleEndian = referenceReader.isLittleEndian();
  metadata.interleaved = referenceReader.isInterleaved();
  metadata.indexed = referenceReader.isIndexed();
  metadata.falseColor = referenceReader.isFalseColor();
  metadata.dimensionOrder =
    completeDimensionOrder(layout.orders[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * layout.channelCounts[series];
  metadata.imageCount = defaultToOne(metadata.imageCount);

  return metadata;
}

private int defaultToOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  StringBuilder result = new StringBuilder(order);
  appendMissingDimension(result, 'Z');
  appendMissingDimension(result, 'C');
  appendMissingDimension(result, 'T');
  return result.toString();
}

private void appendMissingDimension(
  StringBuilder order, char dimension)
{
  if (order.indexOf(String.valueOf(dimension)) < 0) {
    order.append(dimension);
  }
}

private void populateAnalysisMetadata() throws IOException {
  LOGGER.info("Populating metadata hashtable");

  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] columns = null;
  List<String> rows = new ArrayList<String>();
  boolean readingKeyValues = true;
  int separatorCount = 0;

  String[] lines = DataTools.readFile(resultFile).split("\n");
  for (String rawLine : lines) {
    String line = rawLine.trim();
    if (line.length() == 0) {
      continue;
    }

    if (line.startsWith("******") && line.endsWith("******")) {
      separatorCount++;
    }

    if (readingKeyValues) {
      addKeyValueMetadata(line);
    }
    else if (columns == null) {
      columns = line.split("\t");
    }
    else {
      rows.add(line);
    }

    if (separatorCount == 2) {
      readingKeyValues = false;
    }
  }

  if (columns != null) {
    addAnalysisRows(columns, rows);
  }
}

private void addKeyValueMetadata(String line) {
  String[] values = line.split("\t");
  if (values[0].endsWith(":")) {
    values[0] = values[0].substring(0, values[0].length() - 1);
  }
  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void addAnalysisRows(String[] columns, List<String> rows) {
  for (String row : rows) {
    String[] values = row.split("\t");
    for (int column = 3;
      column < columns.length && column < values.length;
      column++)
    {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] + " " +
          columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellId = values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellId);
      }
    }
  }
}

private void determineWellColumns(int numberOfWells) {
  if (wellColumns != 0) {
    return;
  }

  if (numberOfWells == 96) {
    wellColumns = 12;
  }
  else if (numberOfWells == 384) {
    wellColumns = 24;
  }
  else {
    LOGGER.warn("Could not determine the plate dimensions.");
    wellColumns = 24;
  }
}

private void populatePlateMetadata(
  MetadataStore store, int numberOfWells)
{
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionId =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionId, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int plateRows =
    numberOfWells >= wellColumns ? numberOfWells / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(plateRows), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);

  for (int well = 0; well < numberOfWells; well++) {
    populateWellMetadata(store, well);
  }
}

private void populateWellMetadata(MetadataStore store, int well) {
  int wellIndex = wellNumber[well];
  int row = wellIndex / wellColumns;
  int column = wellIndex % wellColumns;
  String rowName = FormatTools.getWellRowName(row);

  store.setWellID(
    MetadataTools.createLSID("Well", 0, well), 0, well);
  store.setWellRow(new NonNegativeInteger(row), 0, well);
  store.setWellColumn(new NonNegativeInteger(column), 0, well);

  String imageId = MetadataTools.createLSID("Image", well);
  String sampleId =
    MetadataTools.createLSID("WellSample", 0, well, 0);

  store.setWellSampleID(sampleId, 0, well, 0);
  store.setWellSampleIndex(
    new NonNegativeInteger(well), 0, well, 0);
  store.setImageID(imageId, well);
  store.setImageName(
    "Well " + rowName + (column + 1), well);
  store.setWellSampleImageRef(imageId, 0, well, 0);
  store.setPlateAcquisitionWellSampleRef(
    sampleId, 0, 0, well);
}

private void populateExtendedMetadata(
  MetadataStore store,
  Location experiment,
  String plateDirectoryName,
  int numberOfWells,
  MetadataLevel level)
  throws FormatException, IOException
{
  String experimentId = MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentId, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String displayPlateName = plateDirectoryName.substring(
    plateDirectoryName.indexOf('-') + 1);
  store.setPlateName(displayPlateName, 0);
  store.setPlateExternalIdentifier(displayPlateName, 0);

  String instrumentId = MetadataTools.createLSID("Instrument", 0);
  for (int well = 0; well < numberOfWells; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setInstrumentID(instrumentId, 0);
    store.setImageInstrumentRef(instrumentId, well);
  }

  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateRois(store);
  }
}

private void collectRoiFiles() {
  roiFiles = new ArrayList<AnalysisFile>();

  for (AnalysisFile analysisFile : analysisFiles) {
    String name = new Location(analysisFile.filename).getName();
    if (name.startsWith("Well") &&
      (name.endsWith("AllModesOverlay.tif") ||
        name.endsWith("overlay.tif")))
    {
      roiFiles.add(analysisFile);
    }
  }
}

private void populateRois(MetadataStore store)
  throws FormatException, IOException
{
  Color[] colors = new Color[getSizeC()];
  int nextRoi = 0;

  for (AnalysisFile analysisFile : analysisFiles) {
    String file = analysisFile.filename;
    String name = new Location(file).getName();

    if (!name.startsWith("Well")) {
      continue;
    }

    int[] position = getPositionFromFile(file);
    if (name.endsWith("detail.txt")) {
      nextRoi = populateDetailRois(
        store, file, position, nextRoi);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextRoi = populateAllModesOverlay(
        store, file, position, colors, nextRoi);
    }
    else if (name.endsWith("overlay.tif")) {
      nextRoi += parseMasks(
        store, position[0], nextRoi, file);
    }
  }
}

private int populateDetailRois(
  MetadataStore store,
  String file,
  int[] position,
  int nextRoi)
  throws FormatException, IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);
  if (header < 0) {
    return nextRoi;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));

  for (int line = header + 1; line < lines.length; line++) {
    populateROI(
      columnNames,
      lines[line].split("\t"),
      position[0],
      nextRoi++,
      position[1],
      position[2],
      store);
  }

  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  for (int i = 0; i < lines.length; i++) {
    if (lines[i].startsWith("Label")) {
      return i;
    }
  }
  return -1;
}

private int populateAllModesOverlay(
  MetadataStore store,
  String file,
  int[] position,
  Color[] colors,
  int nextRoi)
  throws FormatException, IOException
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextRoi;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException ignored) {
    // Channel color is optional.
  }

  if (colors[channel] == null) {
    return nextRoi;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextRoi += parseMasks(
      store, position[0], nextRoi, file);
  }

  return nextRoi;
}

private String[] sortedList(Location location) {
  return sortedList(location, true);
}

private String[] sortedList(Location location, boolean noHidden) {
  String[] entries = noHidden ? location.list(true) : location.list();
  if (entries == null) {
    return new String[0];
  }

  Arrays.sort(entries);
  return entries;
}

private static final class WellLayout {

  private final int[] zCounts;
  private final int[] channelCounts;
  private final int[] timeCounts;
  private final String[] orders;

  private WellLayout(int wellCount) {
    zCounts = new int[wellCount];
    channelCounts = new int[wellCount];
    timeCounts = new int[wellCount];
    orders = new String[wellCount];
  }
}