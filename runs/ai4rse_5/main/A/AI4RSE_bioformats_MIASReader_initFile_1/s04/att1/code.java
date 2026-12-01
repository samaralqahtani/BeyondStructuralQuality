protected void initFile(String id) throws FormatException, IOException {
  super.initFile(id);

  if (checkSuffix(id, "txt")) {
    initFromRelatedTiff(id);
    return;
  }

  if (!isGroupFiles()) {
    initSingleFile(id);
    return;
  }

  initGroupedFiles(id);
}

private void initFromRelatedTiff(String id) throws FormatException, IOException {
  Location plate = findPlateForAnalysisFile(id);
  String[] plateEntries = sortedList(plate, true);

  for (String entry : plateEntries) {
    if (!entry.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, entry);
    for (String file : sortedList(well, true)) {
      String path = new Location(well, file).getAbsolutePath();
      if (isThisType(path) &&
        checkSuffix(path, new String[] {"tif", "tiff"}))
      {
        initFile(path);
        return;
      }
    }
  }

  throw new FormatException("Could not locate an appropriate TIFF file.");
}

private Location findPlateForAnalysisFile(String id) throws FormatException {
  Location base = new Location(id).getAbsoluteFile();
  Location parent = base.getParentFile();

  if ("Batchresults".equals(parent.getName())) {
    Location experiment = parent.getParentFile();
    String[] plates = sortedList(experiment, true);
    if (plates.length == 0) {
      throw new FormatException("Could not locate a plate directory.");
    }
    return new Location(experiment, plates[0]);
  }

  if ("results".equals(parent.getName())) {
    return parent.getParentFile();
  }
  return parent;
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

private void initGroupedFiles(String id) throws FormatException, IOException {
  analysisFiles = new ArrayList<AnalysisFile>();

  LOGGER.info("Building list of TIFF files");

  DatasetLocations locations = findDatasetLocations(id);
  collectExperimentAnalysisFiles(
    locations.experiment, locations.plateNumber);
  List<String> wellDirectories = collectPlateEntries(locations.plate);

  LOGGER.debug("Found {} wells.", wellDirectories.size());

  WellMetadata wellMetadata = buildWellMetadata(wellDirectories);
  populateCoreMetadata(wellMetadata);
  populateAnalysisMetadata();

  LOGGER.info("Populating MetadataStore");

  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  int numberOfWells = wellDirectories.size();
  determinePlateColumns(numberOfWells);
  populatePlateAndWellMetadata(store, numberOfWells);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(
      store, locations.experiment, locations.plateName, numberOfWells, level);
  }
}

private DatasetLocations findDatasetLocations(String id)
  throws FormatException
{
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();

  if (!isPlateDirectoryName(plateName)) {
    plate = plate.getParentFile();
    plateName = plate.getName();
  }

  if (plateName.length() < 3) {
    throw new FormatException("Invalid plate directory name: " + plateName);
  }

  final int plateNumber;
  try {
    plateNumber = Integer.parseInt(plateName.substring(0, 3));
  }
  catch (NumberFormatException e) {
    throw new FormatException("Invalid plate directory name: " + plateName);
  }

  return new DatasetLocations(
    plate, plate.getParentFile(), plateName, plateNumber);
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 && name.replaceAll("\\d", "").startsWith("-"));
}

private void collectExperimentAnalysisFiles(Location experiment, int plateNumber) {
  for (String directory : sortedList(experiment, true)) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    for (String result : sortedList(batchResults, true)) {
      Location file = new Location(batchResults, result);

      if (result.startsWith("NEO_Results")) {
        resultFile = file.getAbsolutePath();
        addAnalysisFile(resultFile, null, null);
      }
      else if (result.startsWith("NEO_PlateOutput_") &&
        result.length() >= 19)
      {
        int resultPlate = Integer.parseInt(result.substring(16, 19));
        if (resultPlate == plateNumber) {
          addAnalysisFile(file.getAbsolutePath(), 0, null);
        }
      }
    }
  }
}

private List<String> collectPlateEntries(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();

  for (String entry : sortedList(plate, true)) {
    Location file = new Location(plate, entry);
    String name = file.getName();

    if (isWellDirectoryName(name)) {
      if (containsTiffOrDirectory(file)) {
        wellDirectories.add(file.getAbsolutePath());
      }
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

private boolean containsTiffOrDirectory(Location directory) {
  String[] entries = directory.list(true);
  if (entries == null) {
    return false;
  }

  Arrays.sort(entries);
  for (String entry : entries) {
    if (entry.toLowerCase().endsWith(".tif") ||
      new Location(directory, entry).isDirectory())
    {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String result : sortedList(resultsDirectory, true)) {
    if (isProgramStateFile(result)) {
      continue;
    }

    AnalysisFile analysisFile = addAnalysisFile(
      new Location(resultsDirectory, result).getAbsolutePath(), 0, null);

    if (result.toLowerCase().startsWith("well")) {
      analysisFile.well = Integer.parseInt(result.substring(4, 8)) - 1;
    }
  }
}

private boolean isProgramStateFile(String filename) {
  return filename.endsWith(".sav") ||
    filename.endsWith(".dsv") ||
    filename.endsWith(".dat");
}

private AnalysisFile addAnalysisFile(
  String filename, Integer plateIndex, Integer wellIndex)
{
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;

  if (plateIndex != null) {
    analysisFile.plate = plateIndex.intValue();
  }
  if (wellIndex != null) {
    analysisFile.well = wellIndex.intValue();
  }

  analysisFiles.add(analysisFile);
  return analysisFile;
}

private WellMetadata buildWellMetadata(List<String> wellDirectories)
  throws FormatException
{
  int wellCount = wellDirectories.size();

  readers = new MinimalTiffReader[wellCount][];
  tiffs = new String[wellCount][];
  wellNumber = new int[wellCount];

  WellMetadata metadata = new WellMetadata(wellCount);
  String[] wells = wellDirectories.toArray(new String[wellCount]);
  Arrays.sort(wells);

  for (int wellIndex = 0; wellIndex < wells.length; wellIndex++) {
    Location well = new Location(wells[wellIndex]);
    wellNumber[wellIndex] = parseWellNumber(well);

    List<String> wellTiffs = findWellTiffs(
      well, metadata.channelCount, wellIndex);

    if (wellTiffs.isEmpty()) {
      throw new FormatException(
        "Empty dataset - No tiff files were found.");
    }

    String[] files = wellTiffs.toArray(new String[wellTiffs.size()]);
    analyzeFilePattern(files, wellIndex, metadata);

    Arrays.sort(files);
    tiffs[wellIndex] = files;
    readers[wellIndex] = createReaders(files.length);

    LOGGER.debug("Well {} has {} files.", wellIndex, files.length);
  }

  return metadata;
}

private int parseWellNumber(Location well) throws FormatException {
  String wellName = well.getName().replaceAll("Well", "");
  try {
    return Integer.parseInt(wellName) - 1;
  }
  catch (NumberFormatException e) {
    throw new FormatException("Invalid well directory name: " + well.getName());
  }
}

private List<String> findWellTiffs(
  Location well, int[] channelCount, int wellIndex)
{
  String[] wellEntries = sortedList(well, true);
  List<String> files = collectTiffs(well, wellEntries);

  if (!files.isEmpty()) {
    return files;
  }

  LOGGER.debug("No TIFFs in well directory {}", well.getAbsolutePath());

  for (String entry : wellEntries) {
    Location channelDirectory = new Location(well, entry);
    if (entry.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    channelCount[wellIndex]++;
    files.addAll(
      collectTiffs(channelDirectory, sortedList(channelDirectory, true)));
  }

  return files;
}

private List<String> collectTiffs(Location directory, String[] entries) {
  List<String> files = new ArrayList<String>();
  for (String entry : entries) {
    if (isTiffName(entry)) {
      files.add(new Location(directory, entry).getAbsolutePath());
    }
  }
  return files;
}

private boolean isTiffName(String filename) {
  String lowerCaseName = filename.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private MinimalTiffReader[] createReaders(int count) {
  MinimalTiffReader[] result = new MinimalTiffReader[count];
  for (int i = 0; i < count; i++) {
    result[i] = new MinimalTiffReader();
  }
  return result;
}

private void analyzeFilePattern(
  String[] files, int wellIndex, WellMetadata metadata)
  throws FormatException
{
  Location firstTiff = new Location(files[0]);
  Location parent = firstTiff.getParentFile();
  String[] allFiles = sortedList(parent, false);

  List<String> names = new ArrayList<String>();
  for (String file : allFiles) {
    names.add(new Location(parent, file).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null, names.toArray(new String[names.size()]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();
  metadata.order[wellIndex] = "XY";

  for (int block = blocks.length - 1; block >= 0; block--) {
    String normalized = normalizePatternBlock(blocks[block]);
    processPatternBlock(
      normalized, block, counts[block], wellIndex, metadata);
  }
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf('_') + 1);
}

private void processPatternBlock(
  String block, int blockIndex, int count, int wellIndex,
  WellMetadata metadata) throws FormatException
{
  if ("z".equals(block)) {
    metadata.zCount[wellIndex] = count;
    metadata.order[wellIndex] += 'Z';
  }
  else if ("t".equals(block)) {
    metadata.tCount[wellIndex] = count;
    metadata.order[wellIndex] += 'T';
  }
  else if ("mode".equals(block)) {
    metadata.channelCount[wellIndex] = count;
    metadata.order[wellIndex] += 'C';
  }
  else if ("im".equals(block)) {
    tileRows = count;
  }
  else if (block.length() == 0) {
    tileCols = count;
  }
  else if (isNumericBlock(block)) {
    processNumericPatternBlock(
      blockIndex, count, wellIndex, metadata);
  }
  else {
    throw new FormatException("Unsupported block '" + block);
  }
}

private boolean isNumericBlock(String block) {
  return block.replaceAll("\\d", "").length() == 0;
}

private void processNumericPatternBlock(
  int blockIndex, int count, int wellIndex, WellMetadata metadata)
{
  switch (blockIndex) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 0:
      metadata.zCount[wellIndex] = count;
      metadata.order[wellIndex] += 'Z';
      break;
    case 1:
      metadata.tCount[wellIndex] = count;
      metadata.order[wellIndex] += 'T';
      break;
    default:
      break;
  }
}

private void populateCoreMetadata(WellMetadata metadata)
  throws FormatException, IOException
{
  LOGGER.info("Populating core metadata");

  int seriesCount = tiffs.length;
  bpp = new int[seriesCount];

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  readers[0][0].setId(tiffs[0][0]);
  tileWidth = readers[0][0].getSizeX();
  tileHeight = readers[0][0].getSizeY();

  tileCols = defaultToOne(tileCols);
  tileRows = defaultToOne(tileRows);

  core.clear();
  for (int series = 0; series < seriesCount; series++) {
    CoreMetadata seriesMetadata =
      createCoreMetadata(series, metadata);
    core.add(seriesMetadata);
    bpp[series] = FormatTools.getBytesPerPixel(
      seriesMetadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  int series, WellMetadata metadata)
{
  CoreMetadata result = new CoreMetadata();

  result.sizeZ = defaultToOne(metadata.zCount[series]);
  result.sizeC = defaultToOne(metadata.channelCount[series]);
  result.sizeT = defaultToOne(metadata.tCount[series]);
  result.sizeX = tileWidth * tileCols;
  result.sizeY = tileHeight * tileRows;
  result.pixelType = readers[0][0].getPixelType();
  result.sizeC *= readers[0][0].getSizeC();
  result.rgb = readers[0][0].isRGB();
  result.littleEndian = readers[0][0].isLittleEndian();
  result.interleaved = readers[0][0].isInterleaved();
  result.indexed = readers[0][0].isIndexed();
  result.falseColor = readers[0][0].isFalseColor();
  result.dimensionOrder =
    completeDimensionOrder(metadata.order[series]);

  result.imageCount =
    result.sizeZ * result.sizeT * metadata.channelCount[series];
  result.imageCount = defaultToOne(result.imageCount);

  return result;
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

private void appendMissingDimension(StringBuilder order, char dimension) {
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
    addAnalysisTableMetadata(columns, rows);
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

private void addAnalysisTableMetadata(
  String[] columns, List<String> rows)
{
  for (String row : rows) {
    String[] values = row.split("\t");
    int columnCount = Math.min(columns.length, values.length);

    for (int column = 3; column < columnCount; column++) {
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

private void determinePlateColumns(int numberOfWells) {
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

private void populatePlateAndWellMetadata(
  MetadataStore store, int numberOfWells)
{
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionId =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionId, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount =
    numberOfWells >= wellColumns ? numberOfWells / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(rowCount), 0);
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
  MetadataStore store, Location experiment, String rawPlateName,
  int numberOfWells, MetadataLevel level)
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

  String displayPlateName = getDisplayPlateName(rawPlateName);
  store.setPlateName(displayPlateName, 0);
  store.setPlateExternalIdentifier(displayPlateName, 0);

  populateInstrumentReferences(
    store, experimentId, numberOfWells);
  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateRoisAndChannelColors(store);
  }
}

private String getDisplayPlateName(String plateName) {
  int separator = plateName.indexOf('-');
  return plateName.substring(separator + 1);
}

private void populateInstrumentReferences(
  MetadataStore store, String experimentId, int numberOfWells)
{
  String instrumentId = MetadataTools.createLSID("Instrument", 0);
  store.setInstrumentID(instrumentId, 0);

  for (int well = 0; well < numberOfWells; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setImageInstrumentRef(instrumentId, well);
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

private void populateRoisAndChannelColors(MetadataStore store)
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
    int well = position[0];

    if (name.endsWith("detail.txt")) {
      nextRoi = populateDetailRois(
        store, file, position, well, nextRoi);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextRoi = populateAllModesOverlay(
        store, file, position, well, colors, nextRoi);
    }
    else if (name.endsWith("overlay.tif")) {
      nextRoi += parseMasks(store, well, nextRoi, file);
    }
  }
}

private int populateDetailRois(
  MetadataStore store, String file, int[] position, int well,
  int nextRoi) throws FormatException, IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);

  if (header < 0) {
    return nextRoi;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));

  for (int row = header + 1; row < lines.length; row++) {
    populateROI(
      columnNames, lines[row].split("\t"), well, nextRoi++,
      position[1], position[2], store);
  }

  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  for (int index = 0; index < lines.length; index++) {
    if (lines[index].startsWith("Label")) {
      return index;
    }
  }
  return -1;
}

private int populateAllModesOverlay(
  MetadataStore store, String file, int[] position, int well,
  Color[] colors, int nextRoi) throws FormatException, IOException
{
  int channel = position[3];
  if (channel < 0 || channel >= colors.length || colors[channel] != null) {
    return nextRoi;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    // Channel color is optional; mask parsing can continue without it.
  }

  if (colors[channel] == null) {
    return nextRoi;
  }

  for (int series = 0; series < getSeriesCount(); series++) {
    store.setChannelColor(colors[channel], series, channel);
  }

  if (channel == 0) {
    nextRoi += parseMasks(store, well, nextRoi, file);
  }
  return nextRoi;
}

private String[] sortedList(Location location, boolean noHidden) {
  String[] entries = location.list(noHidden);
  if (entries == null) {
    return new String[0];
  }
  Arrays.sort(entries);
  return entries;
}

private static final class DatasetLocations {
  private final Location plate;
  private final Location experiment;
  private final String plateName;
  private final int plateNumber;

  private DatasetLocations(
    Location plate, Location experiment, String plateName,
    int plateNumber)
  {
    this.plate = plate;
    this.experiment = experiment;
    this.plateName = plateName;
    this.plateNumber = plateNumber;
  }
}

private static final class WellMetadata {
  private final int[] zCount;
  private final int[] channelCount;
  private final int[] tCount;
  private final String[] order;

  private WellMetadata(int wellCount) {
    zCount = new int[wellCount];
    channelCount = new int[wellCount];
    tCount = new int[wellCount];
    order = new String[wellCount];
  }
}