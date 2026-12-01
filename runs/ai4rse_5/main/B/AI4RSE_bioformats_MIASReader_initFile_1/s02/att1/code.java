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

  analysisFiles = new ArrayList<AnalysisFile>();

  LOGGER.info("Building list of TIFF files");

  DatasetLocations locations = locateDataset(id);
  collectExperimentAnalysisFiles(
    locations.experiment, locations.plateNumber);
  List<String> wellDirectories = collectPlateFiles(locations.plate);

  WellLayout layout = initializeWells(wellDirectories);

  LOGGER.info("Populating core metadata");
  populateCoreMetadata(layout);

  LOGGER.info("Populating metadata hashtable");
  parseResultFileMetadata();

  LOGGER.info("Populating MetadataStore");
  MetadataStore store = makeFilterMetadata();
  MetadataTools.populatePixels(store, this, true);

  int wellCount = tiffs.length;
  determineWellColumns(wellCount);
  populatePlateAndWellMetadata(store, wellCount);

  MetadataLevel level = getMetadataOptions().getMetadataLevel();
  if (level != MetadataLevel.MINIMUM) {
    populateExtendedMetadata(
      store, locations.experiment, locations.plateName, wellCount, level);
  }
}

private void initFromRelatedTiff(String id)
  throws FormatException, IOException
{
  Location base = new Location(id).getAbsoluteFile();
  Location plate;

  if ("Batchresults".equals(base.getParentFile().getName())) {
    Location experiment = base.getParentFile().getParentFile();
    String[] plates = sortedList(experiment, true);
    if (plates.length == 0) {
      throw new FormatException(
        "Could not locate an appropriate TIFF file.");
    }
    plate = new Location(experiment, plates[0]);
  }
  else {
    plate = base.getParentFile();
    if ("results".equals(plate.getName())) {
      plate = plate.getParentFile();
    }
  }

  for (String name : sortedList(plate, true)) {
    if (!name.startsWith("Well")) {
      continue;
    }

    Location well = new Location(plate, name);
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

private void initSingleFile(String id)
  throws FormatException, IOException
{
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

private DatasetLocations locateDataset(String id) {
  Location baseFile = new Location(id).getAbsoluteFile();
  Location plate = baseFile.getParentFile().getParentFile();
  String plateName = plate.getName();

  if (!isPlateDirectoryName(plateName)) {
    plate = plate.getParentFile();
    plateName = plate.getName();
  }

  int plateNumber = Integer.parseInt(plateName.substring(0, 3));
  Location experiment = plate.getParentFile();

  return new DatasetLocations(
    experiment, plate, plateName, plateNumber);
}

private boolean isPlateDirectoryName(String name) {
  return name.length() == 3 ||
    (name.length() > 3 &&
      name.replaceAll("\\d", "").startsWith("-"));
}

private void collectExperimentAnalysisFiles(
  Location experiment, int plateNumber)
{
  for (String directory : sortedList(experiment, true)) {
    if (!"Batchresults".equals(directory)) {
      continue;
    }

    Location batchResults = new Location(experiment, directory);
    for (String result : sortedList(batchResults, true)) {
      Location file = new Location(batchResults, result);

      if (result.startsWith("NEO_Results")) {
        resultFile = file.getAbsolutePath();
        addAnalysisFile(resultFile, -1, -1);
      }
      else if (result.startsWith("NEO_PlateOutput_")) {
        int resultPlate = Integer.parseInt(result.substring(16, 19));
        if (resultPlate == plateNumber) {
          addAnalysisFile(file.getAbsolutePath(), 0, -1);
        }
      }
    }
  }
}

private List<String> collectPlateFiles(Location plate) {
  List<String> wellDirectories = new ArrayList<String>();

  for (String name : sortedList(plate, true)) {
    Location file = new Location(plate, name);

    if (isWellDirectory(file) && containsTiffOrDirectory(file)) {
      wellDirectories.add(file.getAbsolutePath());
    }
    else if ("results".equals(file.getName())) {
      collectPlateAnalysisFiles(file);
    }
    else if ("Nugenesistemplate.txt".equals(file.getName())) {
      templateFile = file.getAbsolutePath();
    }
  }

  return wellDirectories;
}

private boolean isWellDirectory(Location directory) {
  String name = directory.getName();
  return name.startsWith("Well") || name.length() == 4;
}

private boolean containsTiffOrDirectory(Location directory) {
  String[] contents = directory.list(true);
  if (contents == null) {
    return false;
  }

  Arrays.sort(contents);
  for (String name : contents) {
    Location child = new Location(directory, name);
    if (name.toLowerCase().endsWith(".tif") || child.isDirectory()) {
      return true;
    }
  }
  return false;
}

private void collectPlateAnalysisFiles(Location resultsDirectory) {
  for (String result : sortedList(resultsDirectory, true)) {
    if (hasProprietaryStateSuffix(result)) {
      continue;
    }

    Location file = new Location(resultsDirectory, result);
    int well = -1;
    if (result.toLowerCase().startsWith("well")) {
      well = Integer.parseInt(result.substring(4, 8)) - 1;
    }
    addAnalysisFile(file.getAbsolutePath(), 0, well);
  }
}

private boolean hasProprietaryStateSuffix(String name) {
  return name.endsWith(".sav") ||
    name.endsWith(".dsv") ||
    name.endsWith(".dat");
}

private void addAnalysisFile(String filename, int plate, int well) {
  AnalysisFile analysisFile = new AnalysisFile();
  analysisFile.filename = filename;
  if (plate >= 0) {
    analysisFile.plate = plate;
  }
  if (well >= 0) {
    analysisFile.well = well;
  }
  analysisFiles.add(analysisFile);
}

private WellLayout initializeWells(List<String> wellDirectories)
  throws FormatException
{
  int wellCount = wellDirectories.size();
  LOGGER.debug("Found {} wells.", wellCount);

  readers = new MinimalTiffReader[wellCount][];
  tiffs = new String[wellCount][];
  wellNumber = new int[wellCount];

  WellLayout layout = new WellLayout(wellCount);
  String[] wells =
    wellDirectories.toArray(new String[wellDirectories.size()]);
  Arrays.sort(wells);

  for (int wellIndex = 0; wellIndex < wellCount; wellIndex++) {
    initializeWell(wells[wellIndex], wellIndex, layout);
  }

  return layout;
}

private void initializeWell(
  String wellPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location well = new Location(wellPath);
  String wellName = well.getName().replaceAll("Well", "");
  wellNumber[wellIndex] = Integer.parseInt(wellName) - 1;

  String[] contents = sortedList(well, true);
  List<String> tiffFiles = collectTiffs(well, contents);

  if (tiffFiles.isEmpty()) {
    LOGGER.debug("No TIFFs in well directory {}", wellPath);
    collectChannelTiffs(
      well, contents, tiffFiles, layout, wellIndex);
  }

  if (tiffFiles.isEmpty()) {
    throw new FormatException(
      "Empty dataset - No tiff files were found.");
  }

  String[] files = tiffFiles.toArray(new String[tiffFiles.size()]);
  analyzeFilePattern(files[0], wellIndex, layout);

  Arrays.sort(files);
  tiffs[wellIndex] = files;
  LOGGER.debug("Well {} has {} files.", wellIndex, files.length);

  readers[wellIndex] = new MinimalTiffReader[files.length];
  for (int fileIndex = 0; fileIndex < files.length; fileIndex++) {
    readers[wellIndex][fileIndex] = new MinimalTiffReader();
  }
}

private List<String> collectTiffs(
  Location directory, String[] contents)
{
  List<String> files = new ArrayList<String>();
  for (String name : contents) {
    if (isTiff(name)) {
      files.add(new Location(directory, name).getAbsolutePath());
    }
  }
  return files;
}

private void collectChannelTiffs(
  Location well, String[] contents, List<String> files,
  WellLayout layout, int wellIndex)
{
  for (String name : contents) {
    Location channelDirectory = new Location(well, name);
    if (name.length() != 1 || !channelDirectory.isDirectory()) {
      continue;
    }

    layout.channelCount[wellIndex]++;
    files.addAll(collectTiffs(
      channelDirectory, sortedList(channelDirectory, true)));
  }
}

private boolean isTiff(String name) {
  String lowerCaseName = name.toLowerCase();
  return lowerCaseName.endsWith(".tif") ||
    lowerCaseName.endsWith(".tiff");
}

private void analyzeFilePattern(
  String firstTiffPath, int wellIndex, WellLayout layout)
  throws FormatException
{
  Location firstTiff = new Location(firstTiffPath);
  Location parent = firstTiff.getParentFile();

  String[] allFiles = sortedList(parent, false);
  List<String> names = new ArrayList<String>();
  for (String file : allFiles) {
    names.add(new Location(parent, file).getName());
  }

  String pattern = FilePattern.findPattern(
    firstTiff.getName(), null,
    names.toArray(new String[names.size()]));
  FilePattern filePattern = new FilePattern(pattern);

  String[] blocks = filePattern.getPrefixes();
  int[] counts = filePattern.getCount();
  layout.order[wellIndex] = "XY";

  for (int block = blocks.length - 1; block >= 0; block--) {
    String normalized = normalizePatternBlock(blocks[block]);
    applyPatternBlock(
      normalized, block, counts[block], wellIndex, layout);
  }
}

private String normalizePatternBlock(String block) {
  String normalized = block.toLowerCase();
  return normalized.substring(normalized.lastIndexOf('_') + 1);
}

private void applyPatternBlock(
  String blockName, int blockIndex, int count,
  int wellIndex, WellLayout layout)
  throws FormatException
{
  if ("z".equals(blockName)) {
    layout.zCount[wellIndex] = count;
    layout.order[wellIndex] += 'Z';
  }
  else if ("t".equals(blockName)) {
    layout.timeCount[wellIndex] = count;
    layout.order[wellIndex] += 'T';
  }
  else if ("mode".equals(blockName)) {
    layout.channelCount[wellIndex] = count;
    layout.order[wellIndex] += 'C';
  }
  else if ("im".equals(blockName)) {
    tileRows = count;
  }
  else if (blockName.length() == 0) {
    tileCols = count;
  }
  else if (containsOnlyDigits(blockName)) {
    applyNumericPatternBlock(
      blockIndex, count, wellIndex, layout);
  }
  else {
    throw new FormatException(
      "Unsupported block '" + blockName);
  }
}

private boolean containsOnlyDigits(String value) {
  return value.replaceAll("\\d", "").length() == 0;
}

private void applyNumericPatternBlock(
  int blockIndex, int count, int wellIndex, WellLayout layout)
{
  switch (blockIndex) {
    case 3:
      tileRows = count;
      break;
    case 2:
      tileCols = count;
      break;
    case 0:
      layout.zCount[wellIndex] = count;
      layout.order[wellIndex] += 'Z';
      break;
    case 1:
      layout.timeCount[wellIndex] = count;
      layout.order[wellIndex] += 'T';
      break;
    default:
      break;
  }
}

private void populateCoreMetadata(WellLayout layout)
  throws FormatException, IOException
{
  int seriesCount = tiffs.length;
  bpp = new int[seriesCount];

  if (readers.length == 0) {
    throw new FormatException("No wells were found.");
  }

  MinimalTiffReader referenceReader = readers[0][0];
  referenceReader.setId(tiffs[0][0]);

  tileWidth = referenceReader.getSizeX();
  tileHeight = referenceReader.getSizeY();
  tileCols = tileCols == 0 ? 1 : tileCols;
  tileRows = tileRows == 0 ? 1 : tileRows;

  core.clear();
  for (int series = 0; series < seriesCount; series++) {
    CoreMetadata metadata =
      createCoreMetadata(series, layout, referenceReader);
    core.add(metadata);
    bpp[series] =
      FormatTools.getBytesPerPixel(metadata.pixelType);
  }
}

private CoreMetadata createCoreMetadata(
  int series, WellLayout layout, MinimalTiffReader referenceReader)
{
  CoreMetadata metadata = new CoreMetadata();

  metadata.sizeZ = atLeastOne(layout.zCount[series]);
  metadata.sizeC = atLeastOne(layout.channelCount[series]);
  metadata.sizeT = atLeastOne(layout.timeCount[series]);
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
    completeDimensionOrder(layout.order[series]);

  metadata.imageCount =
    metadata.sizeZ * metadata.sizeT * layout.channelCount[series];
  metadata.imageCount = atLeastOne(metadata.imageCount);

  return metadata;
}

private int atLeastOne(int value) {
  return value == 0 ? 1 : value;
}

private String completeDimensionOrder(String order) {
  String completedOrder = order;
  if (completedOrder.indexOf('Z') < 0) {
    completedOrder += 'Z';
  }
  if (completedOrder.indexOf('C') < 0) {
    completedOrder += 'C';
  }
  if (completedOrder.indexOf('T') < 0) {
    completedOrder += 'T';
  }
  return completedOrder;
}

private void parseResultFileMetadata() throws IOException {
  if (resultFile == null ||
    getMetadataOptions().getMetadataLevel() == MetadataLevel.MINIMUM)
  {
    return;
  }

  String[] columns = null;
  List<String> rows = new ArrayList<String>();
  boolean keyValueSection = true;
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

    if (keyValueSection) {
      addKeyValueMetadata(line);
    }
    else if (columns == null) {
      columns = line.split("\t");
    }
    else {
      rows.add(line);
    }

    if (separatorCount == 2) {
      keyValueSection = false;
    }
  }

  if (columns != null) {
    addResultRows(columns, rows);
  }
}

private void addKeyValueMetadata(String line) {
  String[] values = line.split("\t");
  if (values[0].endsWith(":")) {
    values[0] =
      values[0].substring(0, values[0].length() - 1);
  }
  if (values.length >= 2) {
    addGlobalMeta(values[0], values[1]);
  }
}

private void addResultRows(String[] columns, List<String> rows) {
  for (String row : rows) {
    String[] values = row.split("\t");
    for (int column = 3; column < columns.length; column++) {
      addGlobalMeta(
        "Plate " + values[0] + ", Well " + values[2] +
          " " + columns[column],
        values[column]);

      if ("AreaCode".equals(columns[column])) {
        String wellId = values[column].replaceAll("\\D", "");
        wellColumns = Integer.parseInt(wellId);
      }
    }
  }
}

private void determineWellColumns(int wellCount) {
  if (wellColumns != 0) {
    return;
  }

  if (wellCount == 96) {
    wellColumns = 12;
  }
  else if (wellCount == 384) {
    wellColumns = 24;
  }
  else {
    LOGGER.warn("Could not determine the plate dimensions.");
    wellColumns = 24;
  }
}

private void populatePlateAndWellMetadata(
  MetadataStore store, int wellCount)
{
  store.setPlateID(MetadataTools.createLSID("Plate", 0), 0);

  String acquisitionId =
    MetadataTools.createLSID("PlateAcquisition", 0, 0);
  store.setPlateAcquisitionID(acquisitionId, 0, 0);
  store.setPlateAcquisitionMaximumFieldCount(
    new PositiveInteger(1), 0, 0);

  int rowCount =
    wellCount >= wellColumns ? wellCount / wellColumns : 1;
  store.setPlateRows(new PositiveInteger(rowCount), 0);
  store.setPlateColumns(new PositiveInteger(wellColumns), 0);

  for (int well = 0; well < wellCount; well++) {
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
  MetadataStore store, Location experiment, String originalPlateName,
  int wellCount, MetadataLevel level)
  throws FormatException, IOException
{
  String experimentId =
    MetadataTools.createLSID("Experiment", 0);
  store.setExperimentID(experimentId, 0);
  store.setExperimentType(
    MetadataTools.getExperimentType("Other"), 0);
  store.setExperimentDescription(experiment.getName(), 0);

  store.setPlateColumnNamingConvention(
    MetadataTools.getNamingConvention("Number"), 0);
  store.setPlateRowNamingConvention(
    MetadataTools.getNamingConvention("Letter"), 0);

  parseTemplateFile(store);

  String plateName =
    originalPlateName.substring(originalPlateName.indexOf('-') + 1);
  store.setPlateName(plateName, 0);
  store.setPlateExternalIdentifier(plateName, 0);

  String instrumentId =
    MetadataTools.createLSID("Instrument", 0);
  for (int well = 0; well < wellCount; well++) {
    store.setImageExperimentRef(experimentId, well);
    store.setInstrumentID(instrumentId, 0);
    store.setImageInstrumentRef(instrumentId, well);
  }

  collectRoiFiles();

  if (level != MetadataLevel.NO_OVERLAYS) {
    populateOverlays(store);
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

private void populateOverlays(MetadataStore store)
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
        file, position, nextRoi, store);
    }
    else if (name.endsWith("AllModesOverlay.tif")) {
      nextRoi = populateAllModesOverlay(
        file, position, colors, nextRoi, store);
    }
    else if (name.endsWith("overlay.tif")) {
      nextRoi += parseMasks(
        store, position[0], nextRoi, file);
    }
  }
}

private int populateDetailRois(
  String file, int[] position, int nextRoi, MetadataStore store)
  throws IOException
{
  String[] lines = DataTools.readFile(file).split("\n");
  int header = findDetailHeader(lines);
  if (header >= lines.length) {
    return nextRoi;
  }

  List<String> columnNames =
    Arrays.asList(lines[header].split("\t"));
  for (int line = header + 1; line < lines.length; line++) {
    populateROI(
      columnNames, lines[line].split("\t"), position[0],
      nextRoi++, position[1], position[2], store);
  }
  return nextRoi;
}

private int findDetailHeader(String[] lines) {
  int header = 0;
  while (header < lines.length &&
    !lines[header].startsWith("Label"))
  {
    header++;
  }
  return header;
}

private int populateAllModesOverlay(
  String file, int[] position, Color[] colors,
  int nextRoi, MetadataStore store)
  throws FormatException, IOException
{
  int channel = position[3];
  if (colors[channel] != null) {
    return nextRoi;
  }

  try {
    colors[channel] = getChannelColorFromFile(file);
  }
  catch (IOException e) {
    // Color metadata is optional.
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

private String[] sortedList(Location directory, boolean includeHidden) {
  String[] entries = directory.list(includeHidden);
  if (entries == null) {
    return new String[0];
  }
  Arrays.sort(entries);
  return entries;
}

private static final class DatasetLocations {
  private final Location experiment;
  private final Location plate;
  private final String plateName;
  private final int plateNumber;

  private DatasetLocations(
    Location experiment, Location plate,
    String plateName, int plateNumber)
  {
    this.experiment = experiment;
    this.plate = plate;
    this.plateName = plateName;
    this.plateNumber = plateNumber;
  }
}

private static final class WellLayout {
  private final int[] zCount;
  private final int[] channelCount;
  private final int[] timeCount;
  private final String[] order;

  private WellLayout(int wellCount) {
    zCount = new int[wellCount];
    channelCount = new int[wellCount];
    timeCount = new int[wellCount];
    order = new String[wellCount];
  }
}